package com.qawmierp.apk

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.GateApiService
import com.qawmierp.apk.core.network.MessagingApiService
import com.qawmierp.apk.core.network.NetworkModule
import com.qawmierp.apk.core.network.P2ApiService
import com.qawmierp.apk.core.network.Phase2ApiService
import com.qawmierp.apk.core.network.Phase3ApiService
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.ChangePasswordRequest
import com.qawmierp.apk.core.network.dto.MarkNotificationRequest
import com.qawmierp.apk.core.network.dto.PushTokenRequest
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.push.PushManager
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HEAD
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import java.lang.reflect.Method
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import kotlin.coroutines.Continuation

/**
 * Regression guard for the production R8/Retrofit converter crash:
 * `IllegalArgumentException: Unable to create converter for ApiResponse<java.lang.Object>`.
 *
 * Verifies:
 * 1. Every Retrofit method across all 6 API service interfaces has resolvable
 *    request & response converters (and zero raw `Object`/`Any` generic args).
 * 2. Live MockWebServer round-trips for push-tokens registration, logout,
 *    change-password, notifications mark-read, holidays, and child-safety.
 * 3. `PushManager.isExplicitFailureBody` catches `{"success":false}` 200 bodies.
 */
class RetrofitConverterContractTest {

    private val json = NetworkModule.provideJson()

    private fun buildRetrofit(baseUrl: String = "https://example.invalid/api/mobile/"): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Test
    fun `every Retrofit API method across all 6 services resolves request and response converters without raw Object`() {
        val retrofit = buildRetrofit()
        val services = listOf(
            QawmiApiService::class.java,
            Phase2ApiService::class.java,
            Phase3ApiService::class.java,
            P2ApiService::class.java,
            GateApiService::class.java,
            MessagingApiService::class.java
        )

        var checkedMethods = 0
        for (service in services) {
            for (method in service.declaredMethods) {
                if (!isRetrofitEndpoint(method)) continue
                checkedMethods++

                // 1. Validate response converter (unwrap suspend Continuation<? super Response<X>>)
                val bodyType = extractResponseBodyType(method)
                assertNoRawObjectType("${service.simpleName}.${method.name} response", bodyType)
                retrofit.responseBodyConverter<Any>(bodyType, method.annotations)

                // 2. Validate @Body request converter if present
                val paramTypes = method.genericParameterTypes
                val paramAnnos = method.parameterAnnotations
                for (i in paramTypes.indices) {
                    if (paramAnnos[i].any { it is Body }) {
                        assertNoRawObjectType("${service.simpleName}.${method.name} @Body", paramTypes[i])
                        retrofit.requestBodyConverter<Any>(
                            paramTypes[i],
                            paramAnnos[i],
                            method.annotations
                        )
                    }
                }
            }
        }
        assertTrue("Expected at least 60 Retrofit endpoints, checked $checkedMethods", checkedMethods >= 60)
    }

    @Test
    fun `push token registration sends request and handles JSON, fallback, empty, and error responses`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val api = buildRetrofit(server.url("/api/mobile/").toString())
                .create(QawmiApiService::class.java)

            // 1. Standard 200 JSON response
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"success":true,"data":{"id":"dt_1","platform":"android","is_active":true},"message":"ok"}""")
            )
            val res1 = api.registerPushToken(
                PushTokenRequest(
                    token = "fcm_tok_1234567890",
                    platform = "android",
                    deviceId = "dev-1",
                    deviceName = "Pixel",
                    studentId = "00000004-0000-4000-8000-000000000001"
                )
            )
            val req1 = server.takeRequest()
            assertEquals("POST", req1.method)
            assertEquals("/api/mobile/push-tokens", req1.path)
            val sentBody = req1.body.readUtf8()
            assertTrue(sentBody.contains("fcm_tok_1234567890"))
            assertTrue(sentBody.contains("00000004-0000-4000-8000-000000000001"))
            assertTrue(res1.isSuccessful)
            val raw1 = res1.body()?.use { it.string() }
            assertFalse(PushManager.isExplicitFailureBody(raw1))

            // 2. Fallback / minimal empty 200 body must also succeed cleanly without converter failure
            server.enqueue(MockResponse().setResponseCode(200).setBody(""))
            val res2 = api.registerPushToken(PushTokenRequest(token = "fcm_tok_2"))
            assertTrue(res2.isSuccessful)
            assertFalse(PushManager.isExplicitFailureBody(res2.body()?.use { it.string() }))

            // 3. Explicit {"success":false} inside HTTP 200 is caught
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"success":false,"code":"INVALID_TOKEN","message":"bad token"}""")
            )
            val res3 = api.registerPushToken(PushTokenRequest(token = "fcm_tok_3"))
            assertTrue(res3.isSuccessful)
            val raw3 = res3.body()?.use { it.string() }
            assertTrue(PushManager.isExplicitFailureBody(raw3))
            assertEquals("INVALID_TOKEN: bad token", PushManager.serverErrorDetail(raw3))

            // 4. HTTP 400 error body
            server.enqueue(
                MockResponse()
                    .setResponseCode(400)
                    .setBody("""{"success":false,"code":"MISSING_PUSH_TOKEN","message":"token required"}""")
            )
            val res4 = api.registerPushToken(PushTokenRequest(token = ""))
            assertFalse(res4.isSuccessful)
            assertEquals(400, res4.code())
            assertEquals(
                "MISSING_PUSH_TOKEN: token required",
                PushManager.serverErrorDetail(res4.errorBody()?.use { it.string() })
            )
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `logout, changePassword, markNotifications, holidays, and childSafety round-trip cleanly`() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            val retrofit = buildRetrofit(server.url("/api/mobile/").toString())
            val qawmiApi = retrofit.create(QawmiApiService::class.java)
            val phase2Api = retrofit.create(Phase2ApiService::class.java)
            val phase3Api = retrofit.create(Phase3ApiService::class.java)

            // logout -> Response<ResponseBody>
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true,"data":{"logged_out":true}}"""))
            val logoutRes = qawmiApi.logout()
            assertTrue(logoutRes.isSuccessful)
            logoutRes.body()?.close()
            assertEquals("/api/mobile/auth/logout", server.takeRequest().path)

            // changePassword -> Response<ApiResponse<JsonElement>>
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true,"data":{"changed":true},"message":"ok"}"""))
            val pwRes = safeApiCall(json) { qawmiApi.changePassword(ChangePasswordRequest("old12345", "new12345")) }
            assertTrue("changePassword should succeed: $pwRes", pwRes is ApiResult.Success)
            assertEquals("/api/mobile/auth/change-password", server.takeRequest().path)

            // markNotifications -> Response<ApiResponse<dto.MarkReadResultDto>>
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true,"data":{"updated":true}}"""))
            val notifRes = safeApiCall(json) { qawmiApi.markNotifications(MarkNotificationRequest(mark_all = true)) }
            assertTrue("markNotifications should succeed: $notifRes", notifRes is ApiResult.Success)
            assertTrue((notifRes as ApiResult.Success).data.updated)
            assertEquals("/api/mobile/notifications", server.takeRequest().path)

            // getHolidays -> Response<ApiResponse<List<HolidayDto>>>
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"success":true,"data":[{"id":"h1","title":"ঈদের ছুটি","start_date":"2027-03-20"}]}""")
            )
            val holRes = safeApiCall(json) { phase2Api.getHolidays() }
            assertTrue("getHolidays should succeed: $holRes", holRes is ApiResult.Success)
            assertEquals(1, (holRes as ApiResult.Success).data.size)

            // getChildSafety -> Response<ApiResponse<List<ChildSafetyDto>>>
            server.enqueue(
                MockResponse().setResponseCode(200)
                    .setBody("""{"success":true,"data":[{"id":"cs1","student_name":"আবদুল্লাহ","status":"safe"}]}""")
            )
            val safetyRes = safeApiCall(json) { phase3Api.getChildSafety() }
            assertTrue("getChildSafety should succeed: $safetyRes", safetyRes is ApiResult.Success)
            assertEquals(1, (safetyRes as ApiResult.Success).data.size)
        } finally {
            server.shutdown()
        }
    }

    private fun isRetrofitEndpoint(method: Method): Boolean = method.annotations.any {
        it is GET || it is POST || it is PUT || it is PATCH || it is DELETE || it is HEAD || it is HTTP
    }

    private fun extractResponseBodyType(method: Method): Type {
        val params = method.genericParameterTypes
        val cont = params.lastOrNull() as? ParameterizedType
            ?: error("Expected suspend Continuation on ${method.name}")
        assertEquals(Continuation::class.java, cont.rawType)
        val responseType = unwrapWildcard(cont.actualTypeArguments[0])
        val responseParam = responseType as? ParameterizedType
            ?: error("Expected Response<T> on ${method.name}, found $responseType")
        assertEquals(Response::class.java, responseParam.rawType)
        return unwrapWildcard(responseParam.actualTypeArguments[0])
    }

    private fun unwrapWildcard(type: Type): Type = when (type) {
        is WildcardType -> type.lowerBounds.firstOrNull() ?: type.upperBounds.first()
        else -> type
    }

    private fun assertNoRawObjectType(label: String, type: Type) {
        val unwrapped = unwrapWildcard(type)
        assertFalse("$label has raw java.lang.Object type!", unwrapped == Any::class.java)
        if (unwrapped is ParameterizedType) {
            for (arg in unwrapped.actualTypeArguments) {
                assertNoRawObjectType(label, arg)
            }
        }
    }
}

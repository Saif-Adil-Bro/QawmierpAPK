package com.qawmierp.apk.core.network

import android.util.Log
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import kotlinx.coroutines.CancellationException

@Serializable
private data class ErrorEnvelope(
    val success: Boolean = false,
    val message: String? = null,
    val code: String? = null
)

suspend fun <T> safeApiCall(
    json: Json,
    call: suspend () -> Response<ApiResponse<T>>
): ApiResult<T> {
    return try {
        val response = call()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null && body.success && body.data != null) {
                ApiResult.Success(
                    data = body.data,
                    meta = body.meta,
                    message = body.message
                )
            } else {
                ApiResult.Error(
                    message = body?.message ?: friendly(R.string.core_error_server, "সার্ভারে এখন কাজটি করা যাচ্ছে না। কিছুক্ষণ পর আবার চেষ্টা করুন।"),
                    code = body?.code,
                    httpCode = response.code()
                )
            }
        } else {
            val errorRaw = response.errorBody()?.string()
            val parsedError = if (!errorRaw.isNullOrBlank()) {
                runCatching {
                    json.decodeFromString(ErrorEnvelope.serializer(), errorRaw)
                }.getOrNull()
            } else null

            if (parsedError?.message == null) {
                runCatching { Log.w("ApiCall", "HTTP ${response.code()} without server message") }
            }
            ApiResult.Error(
                message = parsedError?.message ?: friendly(R.string.core_error_server, "সার্ভারে এখন কাজটি করা যাচ্ছে না। কিছুক্ষণ পর আবার চেষ্টা করুন।"),
                code = parsedError?.code,
                httpCode = response.code()
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        // Technical detail goes to log only; the user sees a plain message.
        runCatching { Log.w("ApiCall", "Network failure", e) }
        ApiResult.Error(
            message = friendly(R.string.core_error_network, "ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। সংযোগ দেখে আবার চেষ্টা করুন।"),
            isNetworkError = true
        )
    } catch (e: Exception) {
        // Parse/shape errors must never reach the screen raw.
        runCatching { Log.w("ApiCall", "Response handling failure", e) }
        ApiResult.Error(
            message = friendly(R.string.core_error_data, "তথ্য আনতে সমস্যা হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।")
        )
    }
}

/** Localised friendly message; literal fallback keeps unit tests context-free. */
private fun friendly(resId: Int, fallback: String): String =
    runCatching { AppStrings.get(resId) }.getOrDefault(fallback)

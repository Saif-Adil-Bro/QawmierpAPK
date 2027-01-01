package com.qawmierp.apk.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.qawmierp.apk.BuildConfig
import com.qawmierp.apk.core.storage.SessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    @Named("BareClient")
    fun provideBareOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideTokenAuthenticator(
        sessionManager: SessionManager,
        json: Json,
        @Named("BareClient") bareClient: OkHttpClient
    ): TokenAuthenticator = TokenAuthenticator(sessionManager, json, bareClient)

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // BODY logs passwords/tokens — debuggable debug builds only.
            // internal/release are not debuggable, so BODY stays off there.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY
                    else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl("https://${AuthInterceptor.PLACEHOLDER_HOST}/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    @Provides
    @Singleton
    fun provideQawmiApiService(retrofit: Retrofit): QawmiApiService =
        retrofit.create(QawmiApiService::class.java)

    @Provides
    @Singleton
    fun providePhase2ApiService(retrofit: Retrofit): Phase2ApiService =
        retrofit.create(Phase2ApiService::class.java)

    @Provides
    @Singleton
    fun providePhase3ApiService(retrofit: Retrofit): Phase3ApiService =
        retrofit.create(Phase3ApiService::class.java)

    @Provides
    @Singleton
    fun provideP2ApiService(retrofit: Retrofit): P2ApiService =
        retrofit.create(P2ApiService::class.java)

    @Provides
    @Singleton
    fun provideGateApiService(retrofit: Retrofit): GateApiService =
        retrofit.create(GateApiService::class.java)

    @Provides
    @Singleton
    fun provideMessagingApiService(retrofit: Retrofit): MessagingApiService =
        retrofit.create(MessagingApiService::class.java)
}

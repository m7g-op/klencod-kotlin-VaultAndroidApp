package com.vault.app.network

import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Response as RetrofitResponse
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import java.util.concurrent.TimeUnit

interface VaultSyncApi {
    @GET("v1/vault")
    suspend fun pullVault(
        @Header("Authorization") bearer: String,
        @Header("If-None-Match") knownEtag: String? = null
    ): RetrofitResponse<EncryptedVaultBlob>

    @PUT("v1/vault")
    suspend fun pushVault(
        @Header("Authorization") bearer: String,
        @Header("If-Match") expectedEtag: String? = null,
        @Body payload: EncryptedVaultBlob
    ): RetrofitResponse<Unit>
}

class SwitchableBaseUrlInterceptor(
    @Volatile var currentBaseUrl: String
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val target = currentBaseUrl.trim().toHttpUrlOrNull() ?: return chain.proceed(original)

        val rebuilt = original.url.newBuilder()
            .scheme(target.scheme)
            .host(target.host)
            .port(target.port)
            .build()

        return chain.proceed(original.newBuilder().url(rebuilt).build())
    }
}

object SyncClientFactory {
    private val json = Json { ignoreUnknownKeys = true }

    fun create(initialBaseUrl: String): Pair<VaultSyncApi, SwitchableBaseUrlInterceptor> {
        val interceptor = SwitchableBaseUrlInterceptor(initialBaseUrl)
        val okHttp = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()

        val base = if (initialBaseUrl.endsWith("/")) initialBaseUrl else "$initialBaseUrl/"
        val safeBase = if (base.toHttpUrlOrNull() != null) base else "http://127.0.0.1:8000/"

        val api = Retrofit.Builder()
            .baseUrl(safeBase)
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(VaultSyncApi::class.java)

        return api to interceptor
    }
}

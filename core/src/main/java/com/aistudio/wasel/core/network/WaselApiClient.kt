package com.aistudio.wasel.core.network

import com.aistudio.wasel.core.model.ApiErrorResponse
import com.aistudio.wasel.core.storage.TokenStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiNotConfiguredException :
    IllegalStateException("لم يتم ضبط رابط السيرفر المركزي (API_BASE_URL) بعد.")

object WaselApiClient {
    val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) return null
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    fun isConfigured(rawBaseUrl: String): Boolean = normalizeBaseUrl(rawBaseUrl) != null

    fun create(rawBaseUrl: String, tokenStore: TokenStore): WaselApiService? {
        val baseUrl = normalizeBaseUrl(rawBaseUrl) ?: return null
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val token = tokenStore.peekToken()
                val reqBuilder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }
                chain.proceed(reqBuilder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WaselApiService::class.java)
    }

    fun extractErrorMessage(error: Throwable): String {
        return when (error) {
            is ApiNotConfiguredException -> error.message ?: "API غير مهيأ"
            is HttpException -> {
                val rawBody = error.response()?.errorBody()?.string().orEmpty()
                val parsed = try {
                    moshi.adapter(ApiErrorResponse::class.java).fromJson(rawBody)?.error
                } catch (_: Exception) {
                    null
                }
                if (!parsed.isNullOrBlank()) parsed else "خطأ من السيرفر (${error.code()})"
            }
            is IOException -> "تعذر الاتصال بالسيرفر، تأكد من اتصال الإنترنت."
            else -> error.message ?: "حدث خطأ غير متوقع"
        }
    }
}

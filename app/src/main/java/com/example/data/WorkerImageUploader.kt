package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Uploads user-selected images via the zero-permission Android Photo Picker directly
 * to the configurable Cloudflare Worker (which securely holds Telegram Bot credentials server-side).
 * Zero secrets or Bot Tokens exist inside the Android application.
 */
object WorkerImageUploader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(40, TimeUnit.SECONDS)
        .build()

    suspend fun uploadImage(
        context: Context,
        workerBaseUrl: String,
        imageUri: Uri,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = workerBaseUrl.trim().ifBlank { DEFAULT_WORKER_URL }.trimEnd('/')
            val endpoint = "$base/upload"
            val bytes = context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("تعذر قراءة الصورة المختارة"))
            if (bytes.size > 8 * 1024 * 1024) {
                return@withContext Result.failure(IllegalStateException("حجم الصورة يتجاوز الحد الأقصى (8 ميجابايت)"))
            }
            val mime = context.contentResolver.getType(imageUri) ?: "image/jpeg"
            val ext = if (mime.contains("png")) "png" else "jpg"
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    "upload_${System.currentTimeMillis()}.$ext",
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                .build()

            val request = Request.Builder()
                .url(endpoint)
                .post(body)
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل رفع الصورة (${response.code}). تأكد من إعداد مسار /upload في Cloudflare Worker.")
                    )
                }
                val parsedUrl = extractImageUrl(raw, base)
                if (parsedUrl.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("تم الرفع لكن استجابة Worker لا تحتوي على رابط صورة صالح.")
                    )
                }
                Result.success(parsedUrl)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("تعذر الاتصال بخادم رفع الصور: ${e.localizedMessage}"))
        }
    }

    private fun extractImageUrl(raw: String, base: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        return try {
            val json = JSONObject(trimmed)
            val direct = json.optString("url")
                .ifBlank { json.optString("imageUrl") }
                .ifBlank { json.optString("fileUrl") }
            if (direct.isNotBlank()) return direct
            val resultObj = json.optJSONObject("result")
            if (resultObj != null) {
                val nested = resultObj.optString("url").ifBlank { resultObj.optString("file_url") }
                if (nested.isNotBlank()) return nested
            }
            val fileId = json.optString("file_id").ifBlank { json.optString("fileId") }
            if (fileId.isNotBlank()) "$base/file/$fileId" else ""
        } catch (_: Exception) {
            ""
        }
    }
}

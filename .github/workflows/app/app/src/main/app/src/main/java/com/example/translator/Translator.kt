package com.example.translator

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

class Translator(private val apiKey: String) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val http = OkHttpClient()

    // Crop the bottom quarter of the frame, then read English text.
    suspend fun readSubtitle(frame: Bitmap): String {
        val h = frame.height / 4
        val strip = Bitmap.createBitmap(frame, 0, frame.height - h, frame.width, h)
        val image = InputImage.fromBitmap(strip, 0)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it.text.trim()) }
                .addOnFailureListener { cont.resume("") }
        }
    }

    // Ask Claude for a natural Arabic translation.
    suspend fun toArabic(english: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("model", "claude-haiku-4-5")
            .put("max_tokens", 300)
            .put("system", "Translate game subtitles from English to natural Arabic. Reply with only the Arabic, nothing else.")
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", english)))
        val req = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        http.newCall(req).execute().use { res ->
            val json = JSONObject(res.body?.string() ?: return@use "")
            json.getJSONArray("content").getJSONObject(0).getString("text")
        }
    }
}

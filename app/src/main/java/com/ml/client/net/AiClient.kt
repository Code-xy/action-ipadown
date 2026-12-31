package com.ml.client.net

import com.google.gson.Gson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class AiClient {
    private val client = OkHttpClient.Builder()
        .protocols(listOf(Protocol.HTTP_1_1))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /** OpenAI 兼容 /chat/completions */
    fun chat(
        base: String, key: String, model: String,
        messages: List<Pair<String, String>>,
        temperature: Float, maxTokens: Int
    ): String {
        val url = base.trimEnd('/') + "/chat/completions"
        val payload = mapOf(
            "model" to model,
            "messages" to messages.map { mapOf("role" to it.first, "content" to it.second) },
            "temperature" to temperature,
            "max_tokens" to maxTokens
        )
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .post(gson.toJson(payload).toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { r ->
            val body = r.body?.string() ?: ""
            if (!r.isSuccessful) throw RuntimeException("AI HTTP ${r.code}: ${body.take(180)}")
            @Suppress("UNCHECKED_CAST")
            val root = gson.fromJson(body, Map::class.java) as Map<String, Any?>
            val choices = root["choices"] as? List<*>
            val first = choices?.firstOrNull() as? Map<*, *>
            val msg = first?.get("message") as? Map<*, *>
            val text = (msg?.get("content") as? String)?.trim() ?: ""
            if (text.isEmpty()) throw RuntimeException("AI 返回空")
            return text
        }
    }

    /** 拉取可用模型列表（OpenAI 兼容 /models） */
    fun models(base: String, key: String): List<String> {
        val url = base.trimEnd('/') + "/models"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $key")
            .get()
            .build()
        client.newCall(req).execute().use { r ->
            val body = r.body?.string() ?: ""
            if (!r.isSuccessful) throw RuntimeException("HTTP ${r.code}: ${body.take(120)}")
            @Suppress("UNCHECKED_CAST")
            val root = gson.fromJson(body, Map::class.java) as Map<String, Any?>
            val data = root["data"] as? List<*>
            return data?.mapNotNull { (it as? Map<*, *>)?.get("id") as? String }?.sorted() ?: emptyList()
        }
    }
}

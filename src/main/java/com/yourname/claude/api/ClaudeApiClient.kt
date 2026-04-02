package com.yourname.claude.api

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.yourname.claude.config.ClaudeSettings
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Claude API client handling streaming requests.
 */
@Service(Service.Level.APP)
class ClaudeApiClient {

    private val settings = ClaudeSettings.getInstance()
    private val mapper: ObjectMapper = jacksonObjectMapper()
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Send a streaming request to Claude API.
     * @param prompt user input
     * @param onChunk callback for each chunk received
     * @param onComplete callback when stream ends (successfully or with error)
     */
    fun streamRequest(
        prompt: String,
        onChunk: (String) -> Unit,
        onComplete: (Throwable?) -> Unit
    ) {
        val apiKey = settings.apiKey
        val baseUrl = settings.baseUrl
        val model = settings.model

        if (apiKey.isBlank() || baseUrl.isBlank()) {
            onComplete(IllegalStateException("API Key or Base URL not configured"))
            return
        }

        val url = "$baseUrl/v1/chat/completions"
        val messages = listOf(
            mapOf("role" to "system", "content" to SYSTEM_PROMPT),
            mapOf("role" to "user", "content" to prompt)
        )
        val body = mapOf(
            "model" to model,
            "messages" to messages,
            "temperature" to 0.1,
            "stream" to true
        )

        val json = mapper.writeValueAsString(body)
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                ApplicationManager.getApplication().invokeLater { onComplete(e) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val error = IOException("HTTP ${response.code}: ${response.body?.string()}")
                    response.close()
                    ApplicationManager.getApplication().invokeLater { onComplete(error) }
                    return
                }

                val source = response.body?.source()
                try {
                    while (true) {
                        val line = source?.readUtf8Line() ?: break
                        if (line.startsWith("data: ")) {
                            val data = line.substring(6)
                            if (data == "[DONE]") {
                                break
                            }
                            try {
                                val node = mapper.readValue<Map<String, Any>>(data)
                                val choices = node["choices"] as? List<Map<String, Any>>
                                val delta = choices?.firstOrNull()?.get("delta") as? Map<String, Any>
                                val content = delta?.get("content") as? String
                                if (content != null) {
                                    ApplicationManager.getApplication().invokeLater { onChunk(content) }
                                }
                            } catch (e: Exception) {
                                // ignore malformed JSON
                            }
                        }
                    }
                    ApplicationManager.getApplication().invokeLater { onComplete(null) }
                } catch (e: Exception) {
                    ApplicationManager.getApplication().invokeLater { onComplete(e) }
                } finally {
                    response.close()
                }
            }
        })
    }

    companion object {
        private const val SYSTEM_PROMPT = "你是专业Java/Kotlin编码助手，只输出可运行代码，不废话、不解释、不添加注释。"

        fun getInstance(): ClaudeApiClient {
            return ApplicationManager.getApplication().getService(ClaudeApiClient::class.java)
        }
    }
}
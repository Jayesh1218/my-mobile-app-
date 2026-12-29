package com.randi.workspace

import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object ApiClient {
    fun get(baseUrl: String, path: String, token: String, callback: (String) -> Unit) {
        thread(name = "randi-api") {
            val result = try {
                val cleanBase = baseUrl.trim().trimEnd('/')
                require(cleanBase.startsWith("https://")) { "Use an HTTPS backend URL." }
                val connection = (URL(cleanBase + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
                }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                "HTTP $code\n$body"
            } catch (e: Exception) {
                "Connection error: ${e.message ?: "unknown error"}"
            }
            Handler(Looper.getMainLooper()).post { callback(result) }
        }
    }
}

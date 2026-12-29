package com.randi.workspace

import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object ApiClient {
    fun get(baseUrl: String, path: String, token: String, callback: (String) -> Unit) {
        request(baseUrl, path, token, "GET", null, callback)
    }

    fun post(baseUrl: String, path: String, token: String, jsonBody: String, callback: (String) -> Unit) {
        request(baseUrl, path, token, "POST", jsonBody, callback)
    }

    private fun request(
        baseUrl: String,
        path: String,
        token: String,
        method: String,
        jsonBody: String?,
        callback: (String) -> Unit
    ) {
        thread(name = "randi-api") {
            val result = try {
                val cleanBase = baseUrl.trim().trimEnd('/')
                require(cleanBase.startsWith("https://")) { "Use an HTTPS backend URL." }
                val connection = (URL(cleanBase + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 10000
                    readTimeout = 15000
                    setRequestProperty("Accept", "application/json")
                    if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
                    if (jsonBody != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
                    }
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

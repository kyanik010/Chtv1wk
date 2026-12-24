package dev.novastream.core.network

import android.content.Context
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

object HttpClientFactory {
    fun create(context: Context): OkHttpClient {
        val cacheDir = File(context.cacheDir, "novastream_http_cache")
        return OkHttpClient.Builder()
            .cache(Cache(cacheDir, 32L * 1024L * 1024L))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun <T> streamGet(
        client: OkHttpClient,
        url: String,
        userAgent: String? = null,
        headers: Map<String, String> = emptyMap(),
        reader: (InputStream) -> T,
    ): T {
        val builder = Request.Builder().url(url).get()
        if (!userAgent.isNullOrBlank()) builder.header("User-Agent", userAgent)
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}: ${response.message}")
            val body = response.body ?: throw IOException("Empty HTTP response body")
            return body.byteStream().use(reader)
        }
    }
}

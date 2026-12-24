package dev.novastream.core.network

import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import java.io.IOException
import java.net.URI

data class RemoteMediaFile(val name: String, val path: String, val playbackUrl: String, val sizeBytes: Long)

private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "ts", "m3u8", "webm")

class WebDavClient(private val okHttpClient: OkHttpClient) {
    fun listVideoFiles(baseUrl: String, username: String, password: String): List<RemoteMediaFile> {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        val body = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:getcontentlength/></d:prop></d:propfind>"""
            .toRequestBody("text/xml; charset=utf-8".toMediaType())
        val req = Request.Builder().url(cleanUrl).method("PROPFIND", body).header("Depth", "1").apply {
            if (username.isNotBlank()) {
                val creds = Base64.encodeToString("$username:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                header("Authorization", "Basic $creds")
            }
        }.build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful && res.code != 207) throw IOException("WebDAV HTTP ${res.code}")
            val xml = res.body?.string().orEmpty()
            val hrefRegex = Regex("<(?:[a-zA-Z0-9]+:)?href>([^<]+)</(?:[a-zA-Z0-9]+:)?href>")
            val uri = URI(cleanUrl)
            val origin = "${uri.scheme}://${uri.authority}"
            return hrefRegex.findAll(xml).mapNotNull { m ->
                val rawHref = m.groupValues[1].trim()
                val name = rawHref.substringAfterLast('/').takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext !in videoExtensions) return@mapNotNull null
                val full = if (rawHref.startsWith("http")) rawHref else "$origin$rawHref"
                RemoteMediaFile(name, rawHref, full, 0L)
            }.toList()
        }
    }
}

class FtpClientWrapper {
    fun listVideoFiles(serverUrl: String, username: String, password: String): List<RemoteMediaFile> {
        val uri = URI(if (serverUrl.contains("://")) serverUrl.trim() else "ftp://${serverUrl.trim()}")
        val host = uri.host ?: throw IllegalArgumentException("Invalid FTP host")
        val port = if (uri.port > 0) uri.port else 21
        val dir = uri.path.orEmpty().ifBlank { "/" }
        val ftp = FTPClient()
        try {
            ftp.connectTimeout = 15_000
            ftp.connect(host, port)
            if (!ftp.login(username.ifBlank { "anonymous" }, password)) throw IOException("FTP login failed")
            ftp.enterLocalPassiveMode()
            ftp.setFileType(FTP.BINARY_FILE_TYPE)
            return ftp.listFiles(dir).orEmpty().mapNotNull { f ->
                if (!f.isFile) return@mapNotNull null
                val ext = f.name.substringAfterLast('.', "").lowercase()
                if (ext !in videoExtensions) return@mapNotNull null
                val fullPath = if (dir.endsWith("/")) "$dir${f.name}" else "$dir/${f.name}"
                val url = "ftp://$host:$port$fullPath"
                RemoteMediaFile(f.name, fullPath, url, f.size)
            }
        } finally {
            runCatching { if (ftp.isConnected) { ftp.logout(); ftp.disconnect() } }
        }
    }
}

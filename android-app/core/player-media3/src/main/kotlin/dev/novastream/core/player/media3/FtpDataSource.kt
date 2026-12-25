package dev.novastream.core.player.media3

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import java.io.IOException
import java.io.InputStream

/**
 * Pure Kotlin/JVM Media3 DataSource for FTP playback using Apache Commons Net.
 * Does NOT use libmpv or FFmpeg. Supports passive binary mode and byte-offset seeking via REST.
 */
@UnstableApi
class FtpDataSource(
    private val username: String = "anonymous",
    private val password: String = "",
    private val connectTimeoutMs: Int = 15_000,
) : BaseDataSource(/* isNetwork = */ true) {

    private var ftpClient: FTPClient? = null
    private var inputStream: InputStream? = null
    private var currentUri: Uri? = null
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        val uri = dataSpec.uri
        currentUri = uri
        transferInitializing(dataSpec)
        val host = uri.host ?: throw DataSourceException(PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
        val port = if (uri.port > 0) uri.port else 21
        val remotePath = uri.path?.takeIf { it.isNotBlank() } ?: "/"
        val client = FTPClient()
        try {
            client.connectTimeout = connectTimeoutMs
            client.defaultTimeout = connectTimeoutMs
            client.controlEncoding = "UTF-8"
            client.connect(host, port)
            val user = username.ifBlank { "anonymous" }
            if (!client.login(user, password)) {
                throw IOException("FTP authentication failed")
            }
            client.enterLocalPassiveMode()
            client.setFileType(FTP.BINARY_FILE_TYPE)
            client.soTimeout = connectTimeoutMs

            val fileSize = runCatching {
                val files = client.listFiles(remotePath)
                if (!files.isNullOrEmpty() && files[0].isFile && files[0].size >= 0L) files[0].size else -1L
            }.getOrDefault(-1L)

            if (dataSpec.position > 0L) {
                client.setRestartOffset(dataSpec.position)
            }
            val stream = client.retrieveFileStream(remotePath)
                ?: throw IOException("FTP retrieveFileStream returned null (reply=${client.replyCode})")

            ftpClient = client
            inputStream = stream
            opened = true

            bytesRemaining = when {
                dataSpec.length != C.LENGTH_UNSET.toLong() -> dataSpec.length
                fileSize >= 0L -> (fileSize - dataSpec.position).coerceAtLeast(0L)
                else -> C.LENGTH_UNSET.toLong()
            }
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: IOException) {
            runCatching { if (client.isConnected) client.disconnect() }
            throw DataSourceException(e, PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val stream = inputStream ?: return C.RESULT_END_OF_INPUT
        val bytesToRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            minOf(bytesRemaining, length.toLong()).toInt()
        }
        val read = try {
            stream.read(buffer, offset, bytesToRead)
        } catch (e: IOException) {
            throw DataSourceException(e, PlaybackException.ERROR_CODE_IO_UNSPECIFIED)
        }
        if (read == -1) return C.RESULT_END_OF_INPUT
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= read.toLong()
        }
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        currentUri = null
        try {
            inputStream?.close()
        } catch (_: IOException) {
        } finally {
            inputStream = null
            ftpClient?.let { client ->
                runCatching {
                    if (client.isConnected) {
                        runCatching { client.abort() }
                        runCatching { client.logout() }
                        client.disconnect()
                    }
                }
            }
            ftpClient = null
            if (opened) {
                opened = false
                transferEnded()
            }
        }
    }

    class Factory(
        private val credentialsProvider: () -> Pair<String, String>,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            val (user, pass) = credentialsProvider()
            return FtpDataSource(username = user, password = pass)
        }
    }
}

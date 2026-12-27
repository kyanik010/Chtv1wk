package dev.novastream.core.common

import android.util.Log
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object SafeLogger {
    private val secretParamRegex = Regex(
        pattern = "(?i)(password|pass|token|api_key|apikey|secret|auth|username|user)=[^&\\s]+",
    )
    private val urlUserInfoRegex = Regex("://[^/@\\s]+:[^/@\\s]+@")

    fun redact(message: String): String {
        val scrubbed = secretParamRegex.replace(message) { match ->
            "${match.groupValues[1]}=***"
        }
        return urlUserInfoRegex.replace(scrubbed, "://***:***@")
    }

    fun d(tag: String, message: String) { Log.d(tag, redact(message)) }
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        Log.w(tag, redact(message), throwable?.let { RuntimeException(redact(it.message ?: it.javaClass.simpleName)) })
    }
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, redact(message), throwable?.let { RuntimeException(redact(it.message ?: it.javaClass.simpleName)) })
    }
}

object Formatters {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val bracketTagRegex = Regex("[\\[\\(].*?[\\]\\)]")
    private val nonAlphaNumRegex = Regex("[^\\p{L}\\p{N}]+")
    private val multiSpaceRegex = Regex("\\s+")

    fun formatDurationMs(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatTimeEpochMs(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(timeFormatter)

    fun sanitizeDisplayUrl(rawUrl: String): String = try {
        val uri = URI(rawUrl.trim())
        if (uri.scheme != null && uri.host != null) {
            "${uri.scheme}://${uri.host}" + (if (uri.port > 0) ":${uri.port}" else "")
        } else SafeLogger.redact(rawUrl)
    } catch (_: Exception) {
        SafeLogger.redact(rawUrl)
    }

    fun normalizeTitle(input: String): String {
        val lower = input.lowercase(Locale.ROOT)
        val noBrackets = bracketTagRegex.replace(lower, " ")
        val alphaNum = nonAlphaNumRegex.replace(noBrackets, " ").trim()
        return multiSpaceRegex.replace(alphaNum, " ")
    }
}

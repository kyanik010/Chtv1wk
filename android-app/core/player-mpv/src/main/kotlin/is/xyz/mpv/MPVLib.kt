package `is`.xyz.mpv

import android.content.Context
import android.graphics.Bitmap
import android.view.Surface
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Exact JNI binding matching libmpv.so + libplayer.so (mpv-android ABI).
 * Dynamically checks library availability so apps without GPLv3 native binaries
 * gracefully fall back to Media3 without crashing on UnsatisfiedLinkError.
 */
object MPVLib {
    @Volatile
    private var loadAttempted: Boolean = false

    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    @Synchronized
    fun ensureNativeLoaded(): Boolean {
        if (loadAttempted) return isNativeLoaded
        loadAttempted = true
        isNativeLoaded = try {
            System.loadLibrary("mpv")
            System.loadLibrary("player")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: SecurityException) {
            false
        }
        return isNativeLoaded
    }

    @JvmStatic external fun create(appctx: Context)
    @JvmStatic external fun init()
    @JvmStatic external fun destroy()
    @JvmStatic external fun attachSurface(surface: Surface)
    @JvmStatic external fun detachSurface()
    @JvmStatic external fun command(cmd: Array<out String>)
    @JvmStatic external fun setOptionString(name: String, value: String): Int

    @JvmStatic external fun grabThumbnail(dimension: Int): Bitmap?

    @JvmStatic external fun getPropertyInt(property: String): Int?
    @JvmStatic external fun setPropertyInt(property: String, value: Int)
    @JvmStatic external fun getPropertyDouble(property: String): Double?
    @JvmStatic external fun setPropertyDouble(property: String, value: Double)
    @JvmStatic external fun getPropertyBoolean(property: String): Boolean?
    @JvmStatic external fun setPropertyBoolean(property: String, value: Boolean)
    @JvmStatic external fun getPropertyString(property: String): String?
    @JvmStatic external fun setPropertyString(property: String, value: String)

    @JvmStatic external fun observeProperty(property: String, format: Int)

    private val observers = CopyOnWriteArrayList<EventObserver>()
    private val logObservers = CopyOnWriteArrayList<LogObserver>()

    fun addObserver(o: EventObserver) {
        observers.addIfAbsent(o)
    }

    fun removeObserver(o: EventObserver) {
        observers.remove(o)
    }

    fun addLogObserver(o: LogObserver) {
        logObservers.addIfAbsent(o)
    }

    fun removeLogObserver(o: LogObserver) {
        logObservers.remove(o)
    }

    @JvmStatic
    fun eventProperty(property: String) {
        observers.forEach { it.eventProperty(property) }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Boolean) {
        observers.forEach { it.eventProperty(property, value) }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Long) {
        observers.forEach { it.eventProperty(property, value) }
    }

    @JvmStatic
    fun eventProperty(property: String, value: Double) {
        observers.forEach { it.eventProperty(property, value) }
    }

    @JvmStatic
    fun eventProperty(property: String, value: String) {
        observers.forEach { it.eventProperty(property, value) }
    }

    @JvmStatic
    fun event(eventId: Int) {
        observers.forEach { it.event(eventId) }
    }

    @JvmStatic
    fun logMessage(prefix: String, level: Int, text: String) {
        logObservers.forEach { it.logMessage(prefix, level, text) }
    }

    interface EventObserver {
        fun eventProperty(property: String) {}
        fun eventProperty(property: String, value: Boolean) {}
        fun eventProperty(property: String, value: Long) {}
        fun eventProperty(property: String, value: Double) {}
        fun eventProperty(property: String, value: String) {}
        fun event(eventId: Int) {}
    }

    interface LogObserver {
        fun logMessage(prefix: String, level: Int, text: String)
    }

    object MpvFormat {
        const val MPV_FORMAT_NONE = 0
        const val MPV_FORMAT_STRING = 1
        const val MPV_FORMAT_OSD_STRING = 2
        const val MPV_FORMAT_FLAG = 3
        const val MPV_FORMAT_INT64 = 4
        const val MPV_FORMAT_DOUBLE = 5
    }

    object MpvEvent {
        const val MPV_EVENT_NONE = 0
        const val MPV_EVENT_SHUTDOWN = 1
        const val MPV_EVENT_LOG_MESSAGE = 2
        const val MPV_EVENT_START_FILE = 6
        const val MPV_EVENT_END_FILE = 7
        const val MPV_EVENT_FILE_LOADED = 8
        const val MPV_EVENT_IDLE = 11
        const val MPV_EVENT_TICK = 14
        const val MPV_EVENT_VIDEO_RECONFIG = 17
        const val MPV_EVENT_AUDIO_RECONFIG = 18
        const val MPV_EVENT_SEEK = 20
        const val MPV_EVENT_PLAYBACK_RESTART = 21
    }
}

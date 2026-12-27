# Preserve exact JNI bridge class and callback signatures for libplayer.so (mpv-android ABI)
-keep class is.xyz.mpv.MPVLib { *; }
-keep interface is.xyz.mpv.MPVLib$EventObserver { *; }
-keep interface is.xyz.mpv.MPVLib$LogObserver { *; }

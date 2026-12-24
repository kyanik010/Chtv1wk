# NovaStream Clean-Room R8 / ProGuard Rules

# Preserve Kotlin Serialization generated serializers & companion metadata
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.novastream.**$$serializer { *; }
-keepclassmembers class dev.novastream.** {
    *** Companion;
}
-keepclasseswithmembers class dev.novastream.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class dev.novastream.** { *; }
-keep @androidx.room.Dao interface dev.novastream.** { *; }

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# OkHttp / Commons Net / ZXing
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.apache.commons.net.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# Keep Navigation Compose type-safe routes
-keep class dev.novastream.iptv.Route** { *; }

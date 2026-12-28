# =========================================================
# Stella v1.0.0 — R8 / ProGuard Release Rules
# =========================================================

# Keep Stella data models, enums, and notification/service entrypoints
-keep class com.stella.player.MediaPlaybackService { *; }
-keep class com.stella.player.MainActivity { *; }
-keep class com.stella.player.Track { *; }
-keep class com.stella.player.LyricLine { *; }
-keep class com.stella.player.LyricWord { *; }
-keep class com.stella.player.AppSettings { *; }
-keep class com.stella.player.MediaNotificationSnapshot { *; }
-keep enum com.stella.player.** { *; }

# Keep Kuromoji IPADIC tokenizer & dictionary loaders intact
-keep class com.atilika.kuromoji.** { *; }
-dontwarn com.atilika.kuromoji.**

# Keep Media3 / ExoPlayer HLS & video rendering components
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep AndroidX MediaSession / Notification MediaStyle
-keep class android.support.v4.media.** { *; }
-keep class androidx.media.** { *; }
-dontwarn android.support.v4.media.**

# Kotlin coroutines & metadata
-keep class kotlin.Metadata { *; }
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-dontwarn kotlinx.coroutines.**
-dontwarn org.slf4j.**
-dontwarn javax.**

# Preserve line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable

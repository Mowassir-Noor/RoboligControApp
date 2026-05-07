# ProGuard rules for Robolig Control App
-keep class com.robolig.control.** { *; }
-keep class com.hoho.android.usbserial.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# USB Serial
-keep class com.hoho.android.usbserial.** { *; }

# OkHttp
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }

# WebRTC
-keep class org.webrtc.** { *; }

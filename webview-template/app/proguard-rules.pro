# ============================================================
# PROGUARD RULES PARA WEBVIEW TEMPLATE
# ============================================================

# Mantener clases de WebView y JavaScript Interfaces
-keep class com.rhoaias.webview.WebAppInterface { *; }
-keep class com.rhoaias.webview.WebViewEngine { *; }
-keep class com.rhoaias.webview.MainActivity { *; }

# Mantener configuración serializable
-keep class com.rhoaias.webview.config.** { *; }
-keepclassmembers class com.rhoaias.webview.config.** { *; }

# Mantener seguridad
-keep class com.rhoaias.webview.security.** { *; }
-keep class com.rhoaias.webview.storage.** { *; }
-keep class com.rhoaias.webview.ui.** { *; }
-keep class com.rhoaias.webview.permissions.** { *; }

# Kotlin
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$Companion { *; }

# Serialization
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# WebView
-keepclassmembers class * extends android.webkit.WebViewClient { *; }
-keepclassmembers class * extends android.webkit.WebChromeClient { *; }

# OkHttp
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-dontwarn okhttp3.**

# Material
-keep class com.google.android.material.** { *; }

# Evitar warnings
-dontwarn android.webkit.**
-dontwarn androidx.webkit.**
-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.serialization.**

# Optimizaciones
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification

# Keep source file names and line numbers for debugging
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes EnclosingMethod
-keepattributes InnerClasses

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
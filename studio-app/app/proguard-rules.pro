# ============================================================
# PROGUARD RULES PARA STUDIO APP
# ============================================================

# Mantener modelo de datos
-keep class com.rhoaias.studio.domain.model.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# ViewModel
-keep class com.rhoaias.studio.ui.viewmodel.** { *; }

# Serialization
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}

# Kotlin
-keep class kotlin.Metadata { *; }
-keepclassmembers class **$Companion { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**

# Compose
-dontwarn androidx.compose.**

# Apache Commons IO
-dontwarn org.apache.commons.io.**

# Optimizaciones
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification

# Keep source file names and line numbers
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
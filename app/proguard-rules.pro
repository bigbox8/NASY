# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * { @retrofit2.http.* <methods>; }
-dontwarn retrofit2.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Gson
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# API models - keep all data classes
-keep class com.nasy.assistant.data.remote.models.** { *; }
-keep class com.nasy.assistant.data.local.** { *; }

# Room (even though compiler is disabled, keep runtime classes)
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Media3 / ExoPlayer
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }

# Coil
-dontwarn coil.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# Keep Compose
-dontwarn androidx.compose.**

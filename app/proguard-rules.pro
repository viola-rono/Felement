# Telefam R8 Obfuscation & Shrinking Rules

# Repackage & obfuscate aggressively while stripping sensitive source metadata
-repackageclasses 't.a'
-allowaccessmodification
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip debug/verbose Log calls in release APKs
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# Preserve JNI native bridge methods for C++ core engine
-keepclasseswithmembernames class com.telefam.company.core.TelefamNativeBridge {
    native <methods>;
}
-keep class com.telefam.company.core.TelefamNativeBridge {
    public static *;
}

# Preserve Moshi generated adapters and DTOs
-keep class com.telefam.company.data.remote.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * extends com.squareup.moshi.JsonAdapter {
    public <init>(...);
}

# OkHttp & Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Coil
-dontwarn coil.**

# Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**

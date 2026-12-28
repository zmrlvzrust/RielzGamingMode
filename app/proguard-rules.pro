# Ariel Gaming Mode ProGuard / R8 Keep Rules
# Safe to keep enabled if you turn on isMinifyEnabled = true in release builds.

# Preserve @Keep annotations and constructors (needed by Shizuku UserService)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @androidx.annotation.Keep class * { *; }
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <init>(...);
    @androidx.annotation.Keep <methods>;
}

# Shizuku API & AIDL UserService IPC
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class com.example.core.shizuku.ArielUserService { *; }
-keep class com.example.core.shizuku.IArielUserService { *; }
-keep class com.example.core.shizuku.IArielUserService$** { *; }

# Room entities & database classes
-keep class com.example.data.db.** { *; }

# Preserve source line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable

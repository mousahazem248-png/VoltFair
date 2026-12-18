# VoltFair R8 / ProGuard Rules

# Keep Room database & generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.voltfair.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.voltfair.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.voltfair.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.voltfair.app.core.export.**$$serializer { *; }
-keepclassmembers class com.voltfair.app.core.export.** {
    *** Companion;
}
-keepclasseswithmembers class com.voltfair.app.core.export.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep ZXing QR encoder/decoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Strip verbose debug logs in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

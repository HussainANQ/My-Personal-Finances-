# R8 / ProGuard rules for release builds (isMinifyEnabled = true).
# Room, Hilt/Dagger, Compose, Coil, DataStore and kotlinx-serialization ship their own consumer
# rules; only app-specific needs are listed here.

# Readable crash reports: keep line numbers, hide the original file name. Upload the generated
# mapping file (app/build/outputs/mapping/release/mapping.txt) with each release so stack traces
# can be de-obfuscated.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Generic attributes needed by annotations, generics and nested types.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Enums are persisted by name (Room TypeConverters and DataStore preferences use name/valueOf), so
# their constants and valueOf/values must never be renamed or removed.
-keep enum com.example.core.data.local.entity.** { *; }

# Type-safe Navigation routes are @Serializable classes whose generated serializers are looked up at
# runtime (standard kotlinx-serialization rules, scoped to this app).
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}

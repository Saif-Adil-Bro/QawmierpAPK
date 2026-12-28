-keepattributes *Annotation*
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class com.qawmierp.apk.core.network.dto.** { *; }
-dontwarn kotlinx.serialization.**

# Batch 27 B1: R8 (internal/release minify) — Tink (via security-crypto)
# references Error Prone annotations that are not on the runtime classpath.
# Annotations only; safe to ignore.
-dontwarn com.google.errorprone.annotations.**

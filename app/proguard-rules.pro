# Preserve generic signatures, annotations, and inner/enclosing classes needed
# by Retrofit (Method.getGenericParameterTypes) and kotlinx.serialization
# reflective serializer lookup in R8 full mode.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault

# Keep all Retrofit service interfaces and their method signatures.
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep interface com.qawmierp.apk.core.network.*ApiService { *; }

# Keep all @Serializable models in the app (without allowshrinking) plus their
# Companion.serializer(...) and $$serializer classes so R8 full mode never
# deletes DTOs referenced only as generic arguments (e.g. ApiResponse<Dto> or
# ApiResponse<List<Dto>>) and rewrites Retrofit Signatures to java.lang.Object.
-keep,includedescriptorclasses @kotlinx.serialization.Serializable class com.qawmierp.apk.** { *; }
-keepclassmembers class com.qawmierp.apk.** {
    *** Companion;
}
-keepclasseswithmembers class com.qawmierp.apk.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.qawmierp.apk.**$$serializer { *; }
-keep class com.qawmierp.apk.core.network.dto.** implements kotlinx.serialization.KSerializer { *; }

-keepclassmembers class kotlinx.serialization.json.** { *; }
-dontwarn kotlinx.serialization.**

# Batch 27 B1: R8 (internal/release minify) — Tink (via security-crypto)
# references Error Prone annotations that are not on the runtime classpath.
# Annotations only; safe to ignore.
-dontwarn com.google.errorprone.annotations.**

# LiteRT/TFLite JNI classes must survive R8 in release/internal builds.
-keep class org.tensorflow.lite.** { *; }
-keep class com.google.ai.edge.litert.** { *; }
-dontwarn org.tensorflow.lite.**
-dontwarn com.google.ai.edge.litert.**

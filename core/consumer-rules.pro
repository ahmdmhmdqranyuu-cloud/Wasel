# Keep Moshi reflection-based DTOs intact when R8 minification is enabled
-keep class com.aistudio.wasel.core.model.** { *; }
-keepattributes *Annotation*, Signature

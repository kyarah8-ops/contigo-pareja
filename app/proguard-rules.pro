# Keep kotlinx.serialization models intact if minify is enabled in the future
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.contigo.pareja.model.**$$serializer { *; }
-keepclassmembers class com.contigo.pareja.model.** {
    *** Companion;
}

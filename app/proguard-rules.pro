# Wire models are looked up by kotlinx.serialization at runtime.
-keep class com.argorice.repairflow.data.model.** { *; }
-keepclassmembers class com.argorice.repairflow.data.model.** {
    *** Companion;
}

# Retrofit with suspend functions under R8 full mode.
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>

-dontwarn org.slf4j.**

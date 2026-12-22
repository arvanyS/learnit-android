# kotlinx.serialization: keep backup models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keep,includedescriptorclasses class com.mctech.learnit.**$$serializer { *; }
-keepclassmembers class com.mctech.learnit.** {
    *** Companion;
}
-keepclasseswithmembers class com.mctech.learnit.** {
    kotlinx.serialization.KSerializer serializer(...);
}

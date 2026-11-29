# Lingua Roots release rules.
# kotlinx.serialization ships its own R8 rules; these keep our generated serializers in any R8 mode.
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.nsp.linguaroots.**$$serializer { *; }
-keepclassmembers class com.nsp.linguaroots.** {
    *** Companion;
}
-keepclasseswithmembers class com.nsp.linguaroots.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class com.nsp.linguaroots.**
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

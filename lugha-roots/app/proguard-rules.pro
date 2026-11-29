# Lugha Roots release rules.
# kotlinx.serialization ships its own R8 rules; these keep our generated serializers in any R8 mode.
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.nsp.lugharoots.**$$serializer { *; }
-keepclassmembers class com.nsp.lugharoots.** {
    *** Companion;
}
-keepclasseswithmembers class com.nsp.lugharoots.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class com.nsp.lugharoots.**
-keepclassmembers class <1>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

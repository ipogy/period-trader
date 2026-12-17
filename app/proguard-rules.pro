# Keep annotations, generic signatures, and enclosing metadata required by kotlinx.serialization & Navigation 3
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep @Serializable domain models, enums, and Navigation 3 routes + generated serializers
-keep,includedescriptorclasses class com.periodtrader.app.domain.model.**$$serializer { *; }
-keepclassmembers class com.periodtrader.app.domain.model.** {
    *** Companion;
}
-keep,includedescriptorclasses class com.periodtrader.app.*Route$$serializer { *; }
-keepclassmembers class com.periodtrader.app.*Route {
    *** Companion;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-keepclasseswithmembers class * {
    public kotlinx.serialization.KSerializer serializer(...);
}

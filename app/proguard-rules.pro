# C0nX0le — R8 / ProGuard Rules
# Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech

# Keep kotlinx.serialization generated serializers for LayoutProfile & Navigation routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class tech.ttox.c0nx0le.**$$serializer { *; }
-keepclassmembers class tech.ttox.c0nx0le.** {
    *** Companion;
}
-keepclasseswithmembers class tech.ttox.c0nx0le.** {
    kotlinx.serialization.KSerializer serializer(...);
}

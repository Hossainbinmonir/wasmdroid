# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep Shizuku UserService and AIDL classes
-keep class com.example.shizuku.WorkProfileUserService { *; }
-keep class com.example.shizuku.IWorkProfileService** { *; }

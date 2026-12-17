# Add project specific ProGuard rules here.
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class com.medicamp.app.data.model.** { *; }
-dontwarn com.google.errorprone.annotations.**

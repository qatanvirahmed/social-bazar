# Social Bazar ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.socialbazar.app.data.model.** { *; }
-keepclassmembers class com.socialbazar.app.data.model.** { *; }
-keepclassmembers class com.google.firebase.** { *; }

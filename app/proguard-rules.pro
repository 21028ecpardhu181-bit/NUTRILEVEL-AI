# NutriLevel AI ProGuard / R8 rules for fast, compact release APKs
# Keep full class tree-shaking & resource shrinking while avoiding slow bytecode re-optimization passes
-dontoptimize

# Preserve Firestore @Keep models and domain data classes serialized by Firestore
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.domain.** { *; }

# Preserve BroadcastReceivers declared in AndroidManifest.xml
-keep class com.example.core.DailyReminderReceiver { *; }
-keep class com.example.core.ReminderBootReceiver { *; }

# Keep Jetpack Credential Manager & Google Identity classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Firebase AI Logic / Firestore / Auth reflection targets
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**

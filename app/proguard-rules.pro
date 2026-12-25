-keep class com.pedro.** { *; }

# Direct ADB connection (Wireless debugging + classic adb tcpip).
-keep class io.github.muntashirakon.adb.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Android components referenced by name in the manifest.
-keep class * extends android.app.Activity
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.app.Application
-keep class * extends android.content.ContentProvider

# Kotlin serialization (used for Settings).
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keep class kotlin.reflect.** { *; }
-keep class kotlinx.serialization.** { *; }
-keep @kotlinx.serialization.Serializable class * { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName *;
}

# ML Kit text recognition.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }

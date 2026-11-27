# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /usr/local/Cellar/android-sdk/24.3.3/tools/proguard/proguard-android.txt

-keepattributes *Annotation*
-keepattributes Exceptions
-keepattributes InnerClasses
-keepattributes Signature
-keepattributes SourceFile,LineNumberTable

# Room
-keep class com.soundimitate.data.model.** { *; }
-keep interface com.soundimitate.data.db.** { *; }

# Kotlin
-keepclassmembers,allowobfuscation class * {
    @androidx.room.* <methods>;
}

# JNI / native
-keep class com.soundimitate.local.NativeControl { *; }
-keep class com.soundimitate.local.NativeBridge { *; }
-keepclassmembers class com.soundimitate.local.NativeBridge {
    native <methods>;
}

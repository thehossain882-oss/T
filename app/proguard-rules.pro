# NOVA-1.0 Release ProGuard / R8 Rules
# Note: isMinifyEnabled is currently false for safe Firestore reflection mapping.
# These rules ensure smooth compatibility if R8 shrinking is enabled for Google Play.

# Keep Firestore data models and their constructors/fields for toObject() deserialization
-keep class com.example.data.** { *; }
-keepclassmembers class com.example.data.** {
    public <init>(...);
    public <methods>;
    public <fields>;
}

# Keep attributes needed for Firestore reflection and readable crash stack traces
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault,*Annotation*
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Firebase & Google Play Services
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**

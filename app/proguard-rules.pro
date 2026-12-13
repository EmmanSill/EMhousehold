# ProGuard / R8 configuration for Google Play Store release builds (.aab / .apk)

# Preserve line numbers for Play Console crash reports while hiding raw source filenames
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*
-renamesourcefileattribute SourceFile

# Keep Kotlin reflection metadata required by Moshi KotlinJsonAdapterFactory
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keep class com.squareup.moshi.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { *; }

# Keep Firebase Firestore data models & serialization constructors
-keep class com.example.familyos.data.remote.** { *; }
-keepclassmembers class com.example.familyos.data.remote.** {
    *;
}

# Keep Room Database entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep class com.example.familyos.data.local.** { *; }

# Keep all domain, feature & UI models serialized via JSON / Moshi / QR / Firestore
-keep class com.example.familyos.model.** { *; }
-keep class com.example.familyos.finance.model.** { *; }
-keep class com.example.familyos.relationships.model.** { *; }
-keep class com.example.familyos.guide.model.** { *; }
-keep class com.example.familyos.domain.** { *; }

# Keep Moshi & Retrofit interfaces
-keep interface com.example.** { *; }
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn kotlinx.coroutines.**
-dontwarn kotlin.reflect.**

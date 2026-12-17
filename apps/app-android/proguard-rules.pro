# R8 for the store build (and for the "minified" variant used to test it). Kotlin, kotlinx.serialization, Ktor,
# Firebase, Coil and Compose bring their own rules; only what they are missing goes here.

# kotlinx.serialization: the serializers of our classes (the typed navigation routes use them too).
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keep,includedescriptorclasses class dev.keel.**$$serializer { *; }
-keepclassmembers class dev.keel.** {
    *** Companion;
}
-keepclasseswithmembers class dev.keel.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Ktor y lo que menciona sin usar en Android.
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn java.lang.management.**

# Crashlytics: pilas legibles (con el mapping que sube su plugin).
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Room (used by WorkManager) creates its database by reflection with the empty constructor: R8 removed it and the app
# crashed on launch.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

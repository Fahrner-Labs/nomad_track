# R8 / ProGuard rules for the release build.
# Most libraries here (Compose, Koin's constructor DSL, SQLDelight, kotlinx-
# coroutines) ship their own consumer rules and need nothing. The rules below
# cover the two things R8 can actually break in this app: kotlinx.serialization
# (type-safe Navigation routes + any @Serializable model) and MapLibre's JNI.

# ---- kotlinx.serialization (canonical keep set) ----
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# Keep `Companion` fields of @Serializable classes.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers public class <1> {
    static <1>$Companion Companion;
}

# Keep `serializer()` on companion objects of @Serializable classes.
-if @kotlinx.serialization.Serializable class ** {
    static **$Companion Companion;
}
-keepclassmembers class <2>$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep `INSTANCE.serializer()` of @Serializable objects (our nav data objects).
-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

# Serializers retrieved from named companions.
-keepclassmembers class **.*$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}

# Type-safe Navigation routes are @Serializable and resolved reflectively —
# keep the whole route hierarchy and its generated serializers.
-keep class com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute { *; }
-keep class com.fahrnerlabs.nomadtrack.navigation.NomadTrackRoute$* { *; }
-keep,includedescriptorclasses class com.fahrnerlabs.nomadtrack.**$$serializer { *; }

# ---- Room (used internally by WorkManager for its job DB) ----
# Room instantiates the generated `*_Impl` database via a reflective no-arg
# constructor; R8 was stripping it → NoSuchMethodException on WorkDatabase_Impl
# at startup. Keep the constructors of every RoomDatabase subclass.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-dontwarn androidx.room.**

# ---- MapLibre (defensive; the AAR ships consumer rules, but its native
#      bindings must survive) ----
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**

# ---- Silence notes for reflection-free DI/logging ----
-dontwarn kotlinx.**

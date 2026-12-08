# ==============================================================================
# Cadence (com.studio.cadence) R8 / ProGuard Rules
# ==============================================================================

# Preserve source file names and line numbers for readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations

# ------------------------------------------------------------------------------
# Room Database Entities, DAOs, TypeConverters & Relations
# ------------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.studio.cadence.data.local.entity.** { *; }
-keep class com.studio.cadence.data.local.dao.** { *; }
-keep class com.studio.cadence.data.local.converter.** { *; }
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}

# ------------------------------------------------------------------------------
# Dagger / Hilt Generated Components & Entry Points
# ------------------------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-keep @dagger.hilt.EntryPoint interface * { *; }
-keep @dagger.hilt.InstallIn class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * {
    <init>(...);
}
-keep class com.studio.cadence.di.** { *; }
-keep class hilt_aggregated_deps.** { *; }
-keep class dagger.hilt.internal.aggregatedroot.codegen.** { *; }

# ------------------------------------------------------------------------------
# Kotlinx Serialization (@Serializable Navigation Routes & Data Models)
# ------------------------------------------------------------------------------
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.ui.navigation.**$$serializer { *; }
-keep,includedescriptorclasses class com.studio.cadence.**$$serializer { *; }
-keepclassmembers class com.example.ui.navigation.** {
    *** Companion;
}
-keepclassmembers class com.studio.cadence.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.studio.cadence.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }

# ------------------------------------------------------------------------------
# AndroidX Biometric, Lifecycle, ViewModel, Navigation & WorkManager
# ------------------------------------------------------------------------------
-keep class androidx.biometric.** { *; }
-keep class androidx.lifecycle.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.studio.cadence.platform.CadenceReminderReceiver { *; }

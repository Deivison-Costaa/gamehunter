# DealHunter ProGuard Rules

# ─── Debug info ──────────────────────────────────────────────────────────────
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ─── Kotlin ──────────────────────────────────────────────────────────────────
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# ─── Hilt ────────────────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.android.AndroidEntryPoint <methods>;
}
# Hilt-generated component and module classes must survive R8.
-keep @dagger.hilt.InstallIn class * { *; }
-keep @dagger.Module class * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }

# ─── Hilt WorkManager (AssistedInject) ────────────────────────────────────────
# Without these rules, R8 removes the generated AssistedFactory and Hilt modules,
# causing HiltWorkerFactory to return null → WorkManager falls back to the default
# factory which cannot instantiate PriceAlertWorker (assisted constructor).
-keep @androidx.hilt.work.HiltWorker class * { *; }
-keep class * extends androidx.hilt.work.HiltWorkerFactory { *; }
-keep @dagger.assisted.AssistedInject class * { *; }
-keep @dagger.assisted.AssistedFactory class * { *; }
-keepclassmembers class * {
    @dagger.assisted.Assisted *;
    @dagger.assisted.AssistedInject <init>(...);
}

# ─── Retrofit + OkHttp ───────────────────────────────────────────────────────
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
# Retrofit interfaces: R8 renames annotated methods, breaking runtime proxy creation.
-keep,allowobfuscation,allowshrinking interface com.dealhunter.app.**.service.* { *; }
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-keepattributes Signature
-keepattributes Exceptions
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }
-dontwarn okio.**

# ─── Kotlinx Serialization ───────────────────────────────────────────────────
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.dealhunter.app.**$$serializer { *; }
-keepclassmembers class com.dealhunter.app.** { *** Companion; }
-keepclasseswithmembers class com.dealhunter.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Keep @Serializable classes and their fields so Json encode/decode works at runtime.
-keep @kotlinx.serialization.Serializable class com.dealhunter.app.** { *; }

# ─── Room ────────────────────────────────────────────────────────────────────
# R8 renames Entity/DAO fields → Room SQL column names don't match → SQLiteException.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.TypeConverter class * { *; }
-keepclassmembers @androidx.room.Entity class * { *; }
-keepclassmembers @androidx.room.TypeConverters class * { *; }
-dontwarn androidx.room.**

# ─── Media3 (ExoPlayer) ──────────────────────────────────────────────────────
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# ─── JavaMail (android-mail) ─────────────────────────────────────────────────
-keep class com.sun.mail.** { *; }
-keep class javax.mail.** { *; }
-dontwarn com.sun.mail.**
-dontwarn javax.activation.**

# ─── Firebase ────────────────────────────────────────────────────────────────
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# ─── Coroutines ──────────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** { volatile <fields>; }

# ─── WorkManager ─────────────────────────────────────────────────────────────
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ─── Coil ────────────────────────────────────────────────────────────────────
-dontwarn coil3.**

# ─── Process Phoenix ─────────────────────────────────────────────────────────
-keep class com.jakewharton.processphoenix.** { *; }

# Reglas R8 / ProGuard para Bloqueador de Llamadas (Release / Play Store)

# Conservar servicios declarados en AndroidManifest.xml
-keep class com.guillehack.callblocker.service.** { *; }
-keep class com.guillehack.callblocker.MainActivity { *; }
-keep class com.guillehack.callblocker.CallBlockerApplication { *; }

# Room entities y converters
-keep class com.guillehack.callblocker.data.model.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <methods>;
}

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# Preservar nombres de línea para stacktraces legibles en Play Console
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

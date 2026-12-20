# ==============================================================================
# ORBYN Release R8 / ProGuard Optimization & Shrinking Rules
# Configured for maximum APK size reduction while keeping Android, Compose,
# ViewModel, Navigation, FileProvider, and PackageInstaller runtime-safe.
# ==============================================================================

# --- Aggressive Optimization & Name Obfuscation ---
-optimizationpasses 5
-allowaccessmodification
-repackageclasses ''
-overloadaggressively
-dontusemixedcaseclassnames
-renamesourcefileattribute SourceFile

# Keep only attributes required by Android/Compose/Coroutines at runtime
-keepattributes *Annotation*,EnclosingMethod,InnerClasses,Signature,Exceptions

# --- Strip Verbose / Debug Logging & Kotlin Parameter Name Strings ---
# Removes Log.v / Log.d / Log.i calls and string literals in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Removes Kotlin parameter-null-check error message string constants
# (saves significant DEX string-pool space in Compose-heavy codebases)
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkNotNullParameter(java.lang.Object, java.lang.String);
    public static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
}

# --- Remove Compose Debug Assertions ---
-assumenosideeffects class androidx.compose.runtime.ComposerKt {
    public static boolean isTraceInProgress();
    public static void traceEventStart(int, int, int, java.lang.String);
    public static void traceEventEnd();
}

# --- App Entry Points (manifest / reflection instantiated) ---
-keep class com.example.MainActivity { *; }
-keep class com.example.data.ApkInstallReceiver {
    public <init>();
    public void onReceive(android.content.Context, android.content.Intent);
}
-keep class com.example.ui.OrbynViewModel {
    public <init>(android.app.Application);
}

# Keep AndroidViewModel / ViewModel reflective constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
}

# Keep FileProvider referenced from AndroidManifest.xml
-keep class androidx.core.content.FileProvider { *; }

# --- Android Platform / Optional Warnings ---
-dontwarn org.xmlpull.v1.**
-dontwarn javax.annotation.**
-dontwarn kotlin.annotations.jvm.**
-dontwarn androidx.compose.ui.tooling.**

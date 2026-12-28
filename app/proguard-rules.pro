# Release hardening: rename, shrink and repackage everything R8 can prove unreachable.
-allowaccessmodification
-repackageclasses ''
-renamesourcefileattribute S

# Keep only runtime metadata that AndroidX/Media3 need; line tables are stripped.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Native vault entry points are resolved by JNI name; keep only this tiny bridge.
-keep class com.codex.xhsweb.Vault { *; }

# Strip verbose library logging in release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static boolean isLoggable(...);
}

# Keep Android entry points declared in AndroidManifest.xml
-keep class com.antigravity.makegreat.ui.MainActivity { *; }
-keep class com.antigravity.makegreat.plugins.launcher.ProxyLaunchActivity { *; }
-keep class com.antigravity.makegreat.core.host.AgAccessibilityService { *; }

# Keep configuration and plugin pack models & enum metadata
-keep class com.antigravity.makegreat.core.model.** { *; }
-keepclassmembers enum com.antigravity.makegreat.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers for readable crash traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

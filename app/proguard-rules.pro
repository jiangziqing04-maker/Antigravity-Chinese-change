# Keep Android entry points declared in AndroidManifest.xml
-keep class com.antigravity.chinesechange.ui.MainActivity { *; }
-keep class com.antigravity.chinesechange.plugins.launcher.ProxyLaunchActivity { *; }
-keep class com.antigravity.chinesechange.core.host.AgAccessibilityService { *; }

# Keep configuration and plugin pack models & enum metadata
-keep class com.antigravity.chinesechange.core.model.** { *; }
-keepclassmembers enum com.antigravity.chinesechange.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers for readable crash traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

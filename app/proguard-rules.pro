# Safar Browser - Optimized ProGuard & R8 Configuration for Smallest Release APK Size

# Preserve line numbers and source files for clean crash traces (optional, strip for minimum size)
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose

# Optimize and remove unused code aggressively
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification

# Room Database Entities and DAOs
-keep class androidx.room.** { *; }
-dontwarn androidx.room.paging.**
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * {
    @androidx.room.Insert *;
    @androidx.room.Update *;
    @androidx.room.Delete *;
    @androidx.room.Query *;
}

# Safar Browser Models
-keep class com.safar.browser.data.model.** { *; }

# WebView JavaScript Interfaces
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keepclassmembers class com.safar.browser.ui.components.WebViewContainer$* {
    public *;
}

# OkHttp & Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keep class kotlinx.coroutines.** { *; }

# Compose & Lifecycle
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

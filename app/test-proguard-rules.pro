# R8 rules for the instrumented test APK when it targets the minified release build.
# The test APK is shrunk against the release app; it is never shipped.
-dontobfuscate
-dontwarn javax.lang.model.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.junit.**
-dontwarn org.hamcrest.**
-dontwarn junit.**
-dontwarn kotlin.**
# Test classes, and the JUnit / AndroidX Test / Compose test runners they reach by reflection.
-keep class com.mahdi.finance.** { *; }
-keep class androidx.test.** { *; }
-keep class org.junit.** { *; }
-keep class junit.** { *; }
-keep class org.hamcrest.** { *; }
-keep class androidx.compose.ui.test.** { *; }

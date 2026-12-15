# SQLCipher JNI
-keep class net.zetetic.database.** { *; }
-keep class net.zetetic.database.sqlcipher.** { *; }
# BouncyCastle Argon2 (reflection-free, but keep the generator)
-keep class org.bouncycastle.crypto.generators.Argon2BytesGenerator { *; }
-keep class org.bouncycastle.crypto.params.Argon2Parameters** { *; }
-dontwarn org.bouncycastle.**
# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.mahdi.finance.** { *** Companion; }
-keepclasseswithmembers class com.mahdi.finance.** { kotlinx.serialization.KSerializer serializer(...); }
# Strip android.util.Log in release
-assumenosideeffects class android.util.Log { public static *** d(...); public static *** v(...); public static *** i(...); public static *** w(...); public static *** e(...); }
# App and engine code is small: keep it un-obfuscated so stack traces stay readable and the
# same release build can be exercised by the on-device test suite. R8 still shrinks libraries.
-keep class com.mahdi.finance.** { *; }

# JNI entry points of the native Argon2id.
-keep class com.lambdapioneer.argon2kt.** { *; }

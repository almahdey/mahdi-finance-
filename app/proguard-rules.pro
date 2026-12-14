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

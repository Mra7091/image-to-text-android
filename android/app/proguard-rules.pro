# Keep EncryptedSharedPreferences / Tink crypto classes intact for R8/ProGuard
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

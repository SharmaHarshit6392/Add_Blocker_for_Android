# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

-keep class com.adblocker.** { *; }
-keepclassmembers class com.adblocker.** { *; }

# Keep VPN Service
-keep class * extends android.net.VpnService { *; }

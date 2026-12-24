# Amazon's Appstore library finds its own classes by name.
-dontwarn com.amazon.**
-keep class com.amazon.** { *; }
-keepattributes *Annotation*

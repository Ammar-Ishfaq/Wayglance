# Wayglance release rules
# Keep osmdroid internals that are reached via reflection.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**

# Gson model classes are parsed by field name.
-keep class com.ammarishfaq.wayglance.domain.model.** { *; }

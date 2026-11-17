# Wayglance release rules
# Keep osmdroid internals that are reached via reflection.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**

# Gson model classes are parsed by field name.
-keep class com.ammarishfaq.wayglance.domain.model.** { *; }

# Enum names are persisted in DataStore (PanelType, ThemeMode) and read back with valueOf.
-keepclassmembers enum com.ammarishfaq.wayglance.** { *; }

# Keep crash stack traces readable (map with the mapping.txt R8 writes).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

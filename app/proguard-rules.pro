# Reglas R8/ProGuard para HyperIsland Pro+
# Mantener Activity y servicios registrados en AndroidManifest.xml
-keep class com.hyperisland.redminote13proplus.MainActivity { *; }
-keep class com.hyperisland.redminote13proplus.service.DynamicIslandOverlayService { *; }
-keep class com.hyperisland.redminote13proplus.service.IslandNotificationListener { *; }

# Mantener nombres de enums persistidos en SharedPreferences
-keepclassmembers enum com.hyperisland.redminote13proplus.config.UnlockAnimStyle {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Evitar avisos de metadatos en clases internas de coroutines
-dontwarn kotlinx.coroutines.**

# osmdroid reflects over its tile source classes and reads its own resources.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# The notification listener is instantiated by the system by name.
-keep class app.plainer.media.PlainerNotificationListener { *; }

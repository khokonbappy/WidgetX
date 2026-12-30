# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.widgetx.**$$serializer { *; }
-keepclassmembers class com.widgetx.** {
    *** Companion;
}
-keepclasseswithmembers class com.widgetx.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.widgetx.core.model.** { *; }
-keep class com.widgetx.core.backup.** { *; }
-keep class com.widgetx.data.external.CachedHourlyPoint { *; }
-keep class com.widgetx.data.external.CachedForecastDay { *; }
-keep class com.widgetx.data.external.CachedWeatherRecord { *; }
-keep class com.widgetx.data.external.CachedMarketRecord { *; }

# Room entities & database
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class com.widgetx.core.database.entity.** { *; }

# Glance receivers, callbacks & WorkManager workers (instantiated reflectively)
-keep class com.widgetx.host.** extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}
-keep class com.widgetx.host.** implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
-keep class com.widgetx.host.WidgetRefreshWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp optional annotations
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

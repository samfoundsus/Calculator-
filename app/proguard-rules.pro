# Calculator release R8 optimization & keep rules

# Preserve Kotlin metadata, generic signatures, inner-class info, and annotations
# required by Jetpack Glance, Compose, Room, DataStore, WorkManager, and Coroutines
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,AnnotationDefault,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations,RuntimeInvisibleAnnotations
-keep class kotlin.Metadata { *; }
-keep @interface androidx.compose.runtime.** { *; }
-keep @interface androidx.glance.** { *; }

# --- Room Database, Entities, and DAOs (App History/Currency DB + WorkManager WorkDatabase) ---
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.** { *; }

# --- Jetpack Glance AppWidget, Receivers, ActionCallbacks, State, and Internal Runtime ---
-keep class com.example.widget.** { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    public *;
}
-keep class * implements androidx.glance.state.GlanceStateDefinition { *; }
-keep class androidx.glance.** { *; }
-keep class * extends androidx.glance.appwidget.protobuf.GeneratedMessageLite { *; }
-keepclassmembers class * extends androidx.glance.appwidget.protobuf.GeneratedMessageLite {
    <fields>;
    <methods>;
}

# --- WorkManager & App Startup (Glance runs widget sessions via WorkManager SessionWorker) ---
-keep class androidx.work.** { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.work.InputMerger { *; }
-keep class androidx.startup.** { *; }
-keep class * extends androidx.startup.Initializer { *; }

# --- Jetpack DataStore Preferences (Widget state & App Settings/Memory/Updater storage) ---
-keep class androidx.datastore.** { *; }
-keep class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
    <methods>;
}

# --- Navigation Modes, Converter, and Math/Tools Enums & Models ---
-keep class com.example.ui.navigation.** { *; }
-keep class com.example.converter.** { *; }

# --- Downloadable Fonts & App Resource IDs Referenced by Name or Reflection ---
-keep class androidx.compose.ui.text.googlefonts.** { *; }
-keep class androidx.core.provider.FontRequest { *; }
-keep class androidx.core.provider.FontsContractCompat { *; }
-keep class androidx.core.provider.FontsContractCompat$* { *; }
-keep class com.example.R$array { *; }
-keep class com.example.R$layout { *; }
-keep class com.example.R$drawable { *; }
-keep class com.example.R$color { *; }
-keep class com.example.R$string { *; }
-keep class com.example.R$xml { *; }

# --- In-app GitHub Updater, FileProvider, and PackageInstaller ---
-keep class com.example.updater.** { *; }
-keep class androidx.core.content.FileProvider { *; }

# --- ViewModels instantiated via ViewModelProvider ---
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# --- Strip verbose/debug Android log calls in release builds (preserve Log.e / Log.w) ---
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

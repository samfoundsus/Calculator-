# Calculator release R8 optimization & keep rules

# Preserve generic signatures and inner-class metadata required by Room, Coroutines, and DataStore
-keepattributes Signature,InnerClasses,EnclosingMethod

# --- Room Database, Entities, and DAOs ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.CalculatorDatabase { *; }
-keep class com.example.data.CalculatorDatabase_Impl { *; }
-keep class com.example.data.history.** { *; }
-keep class com.example.data.currency.** { *; }

# --- Jetpack Glance AppWidget, Receivers, and ActionCallbacks ---
# Glance instantiates ActionCallback implementations reflectively via their no-arg constructor
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
    public *;
}
-keep class com.example.widget.CalculatorWidget { *; }
-keep class com.example.widget.CalculatorWidgetReceiver { *; }
-keep class com.example.widget.CalculatorWidgetActionCallback {
    public <init>();
    public *;
}

# --- Jetpack DataStore Preferences (ProtobufLite reflection) ---
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# --- Google Fonts provider & bundled font resources ---
-keep class androidx.core.provider.FontRequest { *; }
-keep class androidx.core.provider.FontsContractCompat { *; }
-keep class androidx.core.provider.FontsContractCompat$* { *; }
-keep class com.example.R$font { *; }

# --- In-app GitHub Updater, FileProvider, and PackageInstaller ---
-keep class com.example.updater.GitHubReleaseInfo { *; }
-keep class com.example.updater.UpdateCheckResult { *; }
-keep class com.example.updater.UpdateCheckResult$* { *; }
-keep class com.example.updater.UpdateErrorReason { *; }
-keep class com.example.updater.GitHubReleaseClient { *; }
-keep class com.example.updater.ApkInstallManager { *; }
-keep class com.example.updater.UpdateInstallReceiver { *; }
-keep class com.example.updater.UpdateInstallEvents { *; }
-keep class com.example.updater.InstallEvent { *; }
-keep class com.example.updater.InstallEvent$* { *; }
-keep class androidx.core.content.FileProvider { *; }

# --- Currency API Models ---
-keep class com.example.converter.CurrencyFetchResult { *; }
-keep class com.example.converter.CurrencyFetchResult$* { *; }

# --- ViewModels instantiated via ViewModelProvider ---
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# --- Strip verbose/debug Android log calls in release builds ---
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

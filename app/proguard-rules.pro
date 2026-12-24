# Add project specific ProGuard rules here.
# Keep AppFunctions service, entrypoints, and serializable parameter/result models
-keep class com.amiami.gadgethub.appfunctions.** { *; }
-keep @androidx.appfunctions.AppFunctionSerializable class * { *; }

# Keep Glance AppWidget receivers, providers, and CompanionDeviceManager service
-keep class com.amiami.gadgethub.widget.** { *; }
-keep class com.amiami.gadgethub.bluetooth.GadgetCompanionDeviceService { *; }
-keep class com.amiami.gadgethub.tile.** { *; }

# Preserve line numbers for CrashReportStore stack traces
-keepattributes SourceFile,LineNumberTable

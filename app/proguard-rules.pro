# Keep Room database entities and generated implementations
-keep class com.independentapps.qrscanner.data.local.** { *; }

# Keep domain models
-keep class com.independentapps.qrscanner.domain.model.** { *; }

# ML Kit Barcode Scanning
-keep class com.google.mlkit.vision.barcode.** { *; }
-dontwarn com.google.mlkit.**

# ZXing Core
-keep class com.google.zxing.** { *; }

# Strip verbose/debug/info logs from release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

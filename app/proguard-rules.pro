# Keep Room database entities and generated implementations
-keep class com.independentapps.qrscanner.data.local.** { *; }

# Keep domain models serialized or passed via navigation
-keep class com.independentapps.qrscanner.domain.model.** { *; }

# ML Kit Barcode Scanning
-keep class com.google.mlkit.vision.barcode.** { *; }
-dontwarn com.google.mlkit.**

# ZXing Core
-keep class com.google.zxing.** { *; }

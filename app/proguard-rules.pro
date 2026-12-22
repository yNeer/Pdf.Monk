# PDF Monk R8 / ProGuard keep rules (aggressive shrinking for <15 MB arm64-v8a release APK)

# Preserve JNI bridge entry points called by Rust libpdf_monk_core.so
-keep class com.example.pdf.PdfMonkCoreBridge {
    native <methods>;
    public static ** *;
}
-keepclassmembers class com.example.pdf.PdfMonkCoreBridge {
    native <methods>;
}

# PdfBox-Android: allow R8 to strip unused classes; only silence optional desktop warnings
-keep class com.tom_roush.pdfbox.pdmodel.font.PDType1Font { *; }
-keep class com.tom_roush.pdfbox.android.PDFBoxResourceLoader { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn org.apache.fontbox.**
-dontwarn org.bouncycastle.**

# Tesseract4Android / Leptonica JNI classes
-keep class com.googlecode.tesseract.android.** { *; }
-keep class com.googlecode.leptonica.android.** { *; }
-keep class cz.adaptech.tesseract4android.** { *; }

# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *

# Ignore optional JDK/AWT warnings
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.xml.**
-dontwarn org.w3c.**
-dontwarn org.xml.**
-dontwarn com.google.zxing.**

# Compact stack trace metadata
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

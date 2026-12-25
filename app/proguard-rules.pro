# ContaApp R8 / ProGuard rules

# Preserve Kotlin metadata and coroutines
-keepattributes RuntimeVisibleAnnotations,Signature,InnerClasses,EnclosingMethod
-dontwarn kotlinx.coroutines.**

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# AppWidgetProvider and manifest components
-keep class com.contaapp.android.widget.ContaWidgetProvider { *; }
-keep class com.contaapp.android.ContaApplication { *; }
-keep class com.contaapp.android.MainActivity { *; }

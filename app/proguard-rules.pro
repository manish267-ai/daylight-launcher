# Preserve Kotlin/Compose/AndroidX metadata safely with R8 optimizations
-dontwarn kotlin.**
-dontwarn kotlinx.coroutines.**
-dontwarn org.xmlpull.v1.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep enum values used with valueOf() in SharedPreferences persistence
-keepclassmembers enum com.daylight.hub.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application);
}

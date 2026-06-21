-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

-keepclasseswithmembers class * {
    @dagger.* <methods>;
}

-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }

-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

-keep class com.cel.bg.** { *; }

# Compose Navigation animated transitions (used on NavHost at startup)
-keep,allowobfuscation class androidx.compose.animation.** { *; }
-keep,allowobfuscation class androidx.navigation.compose.** { *; }
-keep,allowobfuscation class androidx.compose.runtime.** { *; }

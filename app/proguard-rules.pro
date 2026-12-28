# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.policyscope.**$$serializer { *; }
-keepclassmembers class com.northfield.policyscope.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.policyscope.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Database & Entities
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.northfield.policyscope.data.local.** { *; }

# ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# Google Play Billing v8
-keep class com.android.billingclient.api.** { *; }

# Firebase AI Logic & Auth & Firestore
-keepattributes Signature
-keepclassmembers class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }

# Jetpack Glance AppWidget
-keep class com.northfield.policyscope.widget.** { *; }

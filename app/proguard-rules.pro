# Sonnet ProGuard / R8 rules

-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Room database & entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Media3 PlaybackService referenced in AndroidManifest
-keep class com.example.player.PlaybackService { *; }

# Keep Moshi generic map adapter & Kotlin metadata
-keep class com.squareup.moshi.** { *; }
-dontwarn okio.**

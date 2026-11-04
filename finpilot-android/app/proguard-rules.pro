# FinPilot Proguard Rules

# Room
-keep class androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Gson / Retrofit DTOs
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.finpilot.app.network.** { *; }
-keep class com.finpilot.app.database.** { *; }
-keep class com.finpilot.app.sms.** { *; }
-keep class com.google.gson.** { *; }
-keep class retrofit2.** { *; }

# WorkManager
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }

# Security / Crypto
-keep class androidx.security.crypto.** { *; }

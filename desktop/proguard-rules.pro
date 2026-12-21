# On top of Compose's default rules (Kotlin, coroutines, serialization, Skiko). ProGuard only shrinks the libraries:
# the app's own classes are small, and Room, Compose resources and serialization look some of them up by name.
-keep class com.mowtiie.** { *; }

# Native code calls into these by name (the bundled SQLite, and DPAPI and the registry through JNA).
-keep class androidx.sqlite.** { *; }
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }

# DataStore's preferences are protobuf-lite messages, read by reflection.
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { <fields>; }

# Optional TLS providers OkHttp looks for and does not need.
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Room entities & generated classes
-keep class com.pulsenews.app.data.local.** { *; }

# Keep OkHttp / Jsoup reflection & networking
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.jsoup.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

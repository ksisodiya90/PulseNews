# R8 Full-Mode lossless optimization (preserving ART startup profile & shrinking DEX string/package tables)
-mergeinterfacesaggressively
-repackageclasses 'o'
-allowaccessmodification

# Targeted Room & WorkManager keeps (Room DAO/Entity calls are compile-time generated, not reflective)
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.pulsenews.app.worker.** { <init>(...); }

# Strip Kotlin compiler null-check parameter-name strings, coroutine debug branches & logs in release
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    public static void checkNotNull(java.lang.Object);
    public static void checkNotNull(java.lang.Object, java.lang.String);
    public static void checkExpressionValueIsNotNull(java.lang.Object, java.lang.String);
    public static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
    public static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
    public static void checkNotNullParameter(java.lang.Object, java.lang.String);
    public static void checkReturnedValueIsNotNull(java.lang.Object, java.lang.String, java.lang.String);
    public static void checkFieldIsNotNull(java.lang.Object, java.lang.String, java.lang.String);
}

-assumenosideeffects class kotlinx.coroutines.DebugKt {
    public static boolean getASSERTIONS_ENABLED() return false;
    public static boolean getDEBUG() return false;
    public static boolean getRECOVER_STACK_TRACES() return false;
}

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep OkHttp / Jsoup reflection & networking
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.jsoup.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

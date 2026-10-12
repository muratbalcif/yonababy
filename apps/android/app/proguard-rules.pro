# Gson JSON anahtarını alan adından okur. Sınıf ve metot adları karartılır.
-keepclassmembers class com.yonababy.app.** {
    <fields>;
}

-keepclassmembers enum com.yonababy.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

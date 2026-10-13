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


# Firebase component discovery
# Reflection ile oluşturulan registrar constructor'larını koru.

-keep class com.google.firebase.components.ComponentRegistrar { *; }

-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}

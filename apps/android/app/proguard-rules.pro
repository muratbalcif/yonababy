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

# ==========================================
# YonaBaby - Android R8 / ProGuard
# ==========================================

# Stack trace ve reflection metadata
-keepattributes SourceFile,LineNumberTable
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations,RuntimeInvisibleParameterAnnotations
-keepattributes AnnotationDefault

-renamesourcefileattribute SourceFile

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Retrofit API interfaces
# Replace with the actual API interface package.
# Example:
# -keep interface com.yonababy.app.data.remote.api.** { *; }

# Gson models - ONLY if Gson is used
# Replace with the actual DTO package.
# -keep class com.yonababy.app.data.remote.dto.** { *; }
# -keepclassmembers class com.yonababy.app.data.remote.dto.** {
#     <fields>;
# }

# Gson TypeToken - ONLY if Gson is used
# -keep class * extends com.google.gson.reflect.TypeToken

# Java serialization - ONLY if used
# -keepclassmembers class * implements java.io.Serializable {
#     private static final long serialVersionUID;
#     private void writeObject(java.io.ObjectOutputStream);
#     private void readObject(java.io.ObjectInputStream);
#     java.lang.Object writeReplace();
#     java.lang.Object readResolve();
# }

# Do not add broad keep rules for Compose,
# Firebase, OkHttp or all application classes.
# Their libraries normally provide consumer rules.

# Preserve crash diagnostics
-printconfiguration build/outputs/logs/yonababy-r8-config.txt


# Firebase component discovery
# Reflection ile oluşturulan registrar constructor'larını koru.

-keep class com.google.firebase.components.ComponentRegistrar { *; }

-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}

# ==============================================
# YonaBaby - Release R8 Configuration
# ==============================================

# Crashlytics stack trace diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson / Retrofit reflection metadata
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Gson API models
# API modelleri alan isimlerini JSON anahtari olarak kullanir.
# R8 full mode, -keep ile eslesmeyen sinifin Signature kaydini siler.
# Retrofit 2.11 suspend yanit tipini Continuation<T> icinden okur.
# T silinirse imza Continuation<Object> olur, Gson JSON nesnesini Map yapar
# ve Kotlin check-cast basari yolunu da silip her zaman ClassCastException firlatir.
# Retrofit consumer kurali donus tipi <3>'u korur; suspend metotta bu Object'tir, T degil.
-keep,allowobfuscation class com.yonababy.app.api.** {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.hospitalbag.model.** {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.guide.model.** {
    <init>(...);
}
# Prenatal API response models: preserve constructors and generic signature in R8 full mode.
-keep,allowobfuscation class com.yonababy.app.feature.prenatal.model.** {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.journal.data.api.** {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.birth.data.StoryAccessWire {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.birth.data.StoryStoresWire {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.birth.data.StoryReceiptBody {
    <init>(...);
}
-keep,allowobfuscation class com.yonababy.app.feature.birth.data.StoryRestoreBody {
    <init>(...);
}
-keepclassmembers class com.yonababy.app.api.** {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.hospitalbag.model.** {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.guide.model.** {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.prenatal.model.** {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.journal.data.api.** {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.birth.data.StoryAccessWire {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.birth.data.StoryStoresWire {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.birth.data.StoryReceiptBody {
    !transient <fields>;
}
-keepclassmembers class com.yonababy.app.feature.birth.data.StoryRestoreBody {
    !transient <fields>;
}
-keep,allowobfuscation class com.yonababy.app.feature.prenatal.model.** {
    <init>(...);
}

-keepclassmembers class com.yonababy.app.feature.prenatal.model.** {
    !transient <fields>;
}

# Gson / Retrofit metadata
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations
-keepattributes RuntimeVisibleParameterAnnotations,RuntimeInvisibleParameterAnnotations
-keepattributes AnnotationDefault

# Root API request/response DTOs
-keep,allowobfuscation class com.yonababy.app.api.** {
    <init>(...);
}

-keepclassmembers class com.yonababy.app.api.** {
    !transient <fields>;
}

# Feature model packages (nested package path included)
-keep,allowobfuscation class com.yonababy.app.feature.**.model.** {
    <init>(...);
}

-keepclassmembers class com.yonababy.app.feature.**.model.** {
    !transient <fields>;
}

# Feature-specific API DTOs
-keep,allowobfuscation class com.yonababy.app.feature.**.data.api.** {
    <init>(...);
}

-keepclassmembers class com.yonababy.app.feature.**.data.api.** {
    !transient <fields>;
}

# Gson generic types
-keep,allowobfuscation class com.google.gson.reflect.TypeToken
-keep,allowobfuscation class * extends com.google.gson.reflect.TypeToken

# Kotlin suspend Retrofit response types
-keep,allowobfuscation,allowoptimization class kotlin.coroutines.Continuation

# Firebase registrar reflection
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}

# Diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson generic TypeToken
# Gson 2.11.0 consumer rules ile de korunur.
-keep,allowobfuscation class com.google.gson.reflect.TypeToken
-keep,allowobfuscation class * extends com.google.gson.reflect.TypeToken

# Continuation sinifinin kendisi Retrofit kuraliyla durur.
# Yanit tipi ayri olarak yukaridaki model siniflarinda korunur.
-keep,allowobfuscation,allowoptimization class kotlin.coroutines.Continuation



# R8 diagnostics
-printconfiguration build/outputs/logs/yonababy-r8-config.txt

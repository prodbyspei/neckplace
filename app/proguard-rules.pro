# Neckplace — Release R8 / ProGuard Kuralları (Gün 44)

# Anlaşılır stack trace satır numaraları (ücretsiz / ek SDK gerektirmez)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Genel refleksiyon, Hilt, Coroutines ve Firebase nitelikleri
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault

# Jetpack Glance widget ve ActionCallback refleksiyonla sıfır-argüman <init>() çağrısı yapar
-keep class com.neckplace.app.widget.NeckplaceHomeWidgetReceiver { public <init>(); }
-keep class com.neckplace.app.widget.NeckplaceHomeWidget { *; }
-keep class com.neckplace.app.widget.SendThinkingPulseAction { public <init>(); *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# WorkManager CoroutineWorker (Context, WorkerParameters) kurucusu
-keep class com.neckplace.app.sync.OfflineSyncWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Hilt @EntryPoint arayüzleri (Glance ve WorkManager erişimi)
-keep interface com.neckplace.app.widget.NeckplaceWidgetEntryPoint { *; }
-keep interface com.neckplace.app.sync.OfflineSyncEntryPoint { *; }

# Firebase Cloud Messaging servisi
-keep class com.neckplace.app.notifications.NeckplaceMessagingService { public <init>(); }

# Enum .name / entries serileştirme ve veri modelleri
-keep enum com.neckplace.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public ** name();
}
-keep class com.neckplace.core.database.PendingSyncKind {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public ** name();
}
-keep class com.neckplace.core.model.** { *; }

# AndroidX Biometric ve Credential Manager güvenlik kuralları
-keep class androidx.biometric.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

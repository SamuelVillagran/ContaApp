# Reglas ProGuard / R8 para ContaApp

# Conservar metadatos necesarios para kotlinx.serialization y reflexión de Kotlin
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod

# kotlinx.serialization - DTOs y serializadores de sincronización con Google Drive
-keepclassmembers class com.contaapp.feature.sync.** {
    *** Companion;
}
-keepclasseswithmembers class com.contaapp.feature.sync.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.contaapp.feature.sync.**$$serializer { *; }

# Room - entidades, convertidores y enums usados en persistencia local
-keep class com.contaapp.core.data.local.entity.** { *; }
-keep class com.contaapp.core.data.local.ConvertoresRoom { *; }
-keepclassmembers enum com.contaapp.core.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.contaapp.core.data.local.entity.EstadoSincronizacion {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Silenciar advertencias inofensivas de anotaciones opcionales en Play Services / ML Kit
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**

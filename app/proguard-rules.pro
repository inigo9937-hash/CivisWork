# ProGuard / R8 rules for CivisWork
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep class com.example.ShieldRoute { *; }
-keep class com.example.CnvRoute { *; }
-keep class com.example.AuditRoute { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    void <init>();
}

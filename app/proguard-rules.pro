# R8 / ProGuard rules for Douyin Notify Evo.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep enum com.huimaotech.douyinnotifyevo.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

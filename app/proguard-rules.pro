# Keep Firebase model classes intact for reflection-based deserialization
-keepclassmembers class com.campusfind.app.models.** {
    public <init>();
    public *** get*();
    public void set*(***);
}
-keep class com.campusfind.app.models.** { *; }

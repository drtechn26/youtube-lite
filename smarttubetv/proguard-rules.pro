# Youtube Lite ProGuard / R8 keep rules

-dontobfuscate
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod

# J2V8 native JNI bridge (required for YouTube JS decryption)
-keep class com.eclipsesource.v8.** { *; }

# SmartTube / MediaServiceCore / Google API / Retrofit / JsonPath / Gson models (reflection)
-keep class com.liskovsoft.youtubeapi.** { *; }
-keep class com.liskovsoft.mediaserviceinterfaces.** { *; }
-keep class com.liskovsoft.googleapi.** { *; }
-keep class com.liskovsoft.googlecommon.** { *; }
-keep class com.liskovsoft.sharedutils.** { *; }
-keep class com.liskovsoft.smartyoutubetv2.common.app.models.** { *; }
-keep class com.liskovsoft.smartyoutubetv2.common.prefs.** { *; }
-keep class com.liskovsoft.smartyoutubetv2.common.app.presenters.** { *; }

# Keep all @JsonPath / @SerializedName / @RegExp annotated classes and members
-keep @interface com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPath { *; }
-keepclassmembers class * {
    @com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPath <fields>;
    @com.liskovsoft.googlecommon.common.converters.jsonpath.JsonPath <methods>;
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.Expose <fields>;
}

# JSON & Retrofit serialization
-keep class com.jayway.jsonpath.** { *; }
-keep class net.minidev.** { *; }
-keep class com.google.gson.** { *; }
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Networking & TLS
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.chromium.net.** { *; }

# Protobuf / SABR / ExoPlayer
-keep class com.google.protobuf.** { *; }
-keep class com.google.android.exoplayer2.** { *; }

# Glide / WebP
-keep class com.bumptech.glide.** { *; }

# Android components referenced from XML/reflection
-keep class com.liskovsoft.smartyoutubetv2.tv.phone.** { *; }
-keep class com.github.vkay94.dtpv.** { *; }
-keepclassmembers class com.liskovsoft.smartyoutubetv2.tv.ui.playback.PlaybackFragment {
    private android.support.v4.media.session.MediaSessionCompat mMediaSession;
    private com.google.android.exoplayer2.ext.mediasession.MediaSessionConnector mMediaSessionConnector;
}

# Keep WorkManager workers
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Suppress harmless warnings from third-party libraries
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn com.jayway.jsonpath.**
-dontwarn net.minidev.**
-dontwarn retrofit2.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.xbill.DNS.spi.**
-dontwarn sun.misc.Unsafe
-dontwarn sun.net.spi.**
-dontwarn java.lang.invoke.**
-dontwarn org.json.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn okio.**
-dontwarn okhttp3.**
-dontwarn com.eclipsesource.v8.**
-dontwarn org.mozilla.javascript.**
-dontwarn net.gotev.speech.**
-dontwarn com.squareup.okhttp.**

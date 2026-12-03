# ===== 星幕 StarCurtain / SuperLyric 混淆保留规则 =====

# 模块入口（LSPosed 通过反射实例化）
-keep class com.hchen.superlyric.HookEntrance { *; }
-keep class com.rainbow.statusbarlyric.XposedEntry { *; }

# 我们的模块代码（大量反射/hook 目标）
-keep class com.rainbow.statusbarlyric.** { *; }

# SuperLyric 引擎与 provider（@HookThis 生成表 + 反射）
-keep class com.hchen.superlyric.** { *; }

# SuperLyricApi（Binder 接口、Parcelable 模型）
-keep class com.hchen.superlyricapi.** { *; }
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# hooktool / libxposed（反射 + 注解处理）
-keep class com.hchen.hooktool.** { *; }
-keep class io.github.libxposed.** { *; }
-dontwarn io.github.libxposed.**

# DexKit（native + 反射）
-keep class org.luckypray.dexkit.** { *; }
-dontwarn org.luckypray.dexkit.**

# MMKV（JNI）
-keep class com.tencent.mmkv.** { *; }

# OkHttp / Gson 反射
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class com.google.gson.** { *; }
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# Kotlin
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**

# Compose / miuix 通过反射读取的部分
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**
-dontwarn top.yukonga.**
# 隐藏 API / 系统内部类（编译期不可见，运行期由系统提供）
-dontwarn android.os.ServiceManager
-dontwarn android.app.ActivityThread
-dontwarn android.app.**
-dontwarn com.android.internal.**
-dontwarn com.android.server.**
-dontwarn android.media.**
-dontwarn sun.misc.**

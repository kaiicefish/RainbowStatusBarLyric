# 星幕 StarCurtain

状态栏 / 桌面歌词 LSPosed 模块：在 SystemUI 中自绘歌词层，支持逐字上色、中文翻译、上下句提示、粒子与星空调色板；内置 [SuperLyric](https://github.com/HChenX/SuperLyric) 歌词引擎与设置界面。

## 功能

- 状态栏 / 桌面 / 悬浮窗歌词，逐字上色与渐变配色
- 中文翻译、上下句（副歌词）展示
- 粒子特效：随进度炸开、整句炸、拖尾、3D 旋转、触摸互动（需 root 权限）
- 星空主题背景：星点闪烁、随机颜色/长度/速度的流星
- 内置 SuperLyric 4.2 引擎：Hook 抓词 + 网络取词，支持多款音乐应用
- 支持的应用：
  - 已测试：网易云音乐、QQ 音乐、酷狗音乐
  - 未经测试理论适配：酷狗概念版、酷我音乐、酷我车机版、小米音乐、咪咕音乐、汽水音乐、波点音乐、Apple Music、Poweramp、Spotify

## 构建

环境要求：JDK 17+、Android SDK（compileSdk 37）、Gradle 9.8（Wrapper 已附带）。

```bash
./gradlew :app:assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`

> 仓库不提供预编译 APK / Release 下载，请自行构建。

## 使用

1. 安装 APK，在 LSPosed 中启用「星幕」模块；
2. 作用域勾选：系统框架（system）、系统界面（com.android.systemui）、以及你使用的音乐 App；
3. 重启手机（或重启作用域）后打开 App，按需调整外观 / 动效 / 粒子 / 位置；
4. 播放音乐即可在状态栏看到歌词。

## 目录结构

```
app/           模块本体（SystemUI 歌词层、设置界面、内置 SuperLyric UI）
lyric-kernel/  SuperLyric 歌词模型与解析
shared/        SuperLyric 共享契约
hook-anchors/  SuperLyric Hook 锚点
hooks-id/      SuperLyric 歌曲身份提取
lyric-hook/    SuperLyric 歌词正文抓取
lyric-network/ SuperLyric 网络取词
lyric-service/ SuperLyric system_server 服务
processor/     SuperLyric @HookThis 注解处理器
```

## 许可

本项目整体以 **GNU GPL v3** 发布，详见 [LICENSE](LICENSE) 与 [NOTICE](NOTICE)。

包含来自 SuperLyric 4.2（作者 HChenX，GPL-3.0）的代码，并做了集成与修改，修改说明见 NOTICE。

## 致谢

- [SuperLyric](https://github.com/HChenX/SuperLyric) — HChenX
- [SuperLyricApi](https://github.com/HChenX/SuperLyricApi)
- miuix / Jetpack Compose / AndroidX / OkHttp / MMKV / DexKit
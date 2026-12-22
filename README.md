# Hushio

基于 **Jetpack Compose + [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) (`0.9.5-rc06`)** 从零重写的纯净白噪音与专注助眠 Android 应用，遵循 HyperOS 4 Glass 交互规范，全套采用 **Tabler Icons v3.31.0** 线条图标（`minSdk 33`）。

> A clean-slate pure Android Compose white noise & focus utility aligned with HyperOS 4 Glass and Tabler outline iconography.

## 界面预览

| 白噪音（浅色） | 白噪音（深色） | 正在播放 | 控制中心快捷面板 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/sounds-light.png" width="200" alt="白噪音浅色模式" /> | <img src="docs/screenshots/sounds-dark.png" width="200" alt="白噪音深色模式" /> | <img src="docs/screenshots/active-sheet.png" width="200" alt="正在播放混音面板" /> | <img src="docs/screenshots/quick-panel.png" width="200" alt="控制中心快捷面板" /> |

| 探索 | 实时噪点与均衡器 | 双耳节拍 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/explore.png" width="200" alt="探索页" /> | <img src="docs/screenshots/noise-synth.png" width="200" alt="实时噪点与 6 段均衡" /> | <img src="docs/screenshots/binaural.png" width="200" alt="双耳节拍" /> |

## 主要功能

- **统一白噪音库（128 个音效）**
  - 内置 16 首零延迟 OGG 音效 + 按分类合并展示的在线扩展音效（支持多镜像自动回退、断点原子写入缓存与清理），界面无多余「在线/离线」标签。
  - 4 列控制中心风格圆形按钮 + 可折叠分类文件夹 + 本地音频导入（SAF，`mp3 / m4a / aac / wav / ogg / flac`）。
  - 支持**收藏置顶**与**固定搭配**（顶部胶囊一键切换、重命名、删除，默认显示 6 个可展开）。
  - **天气氛围联动**（可选开关）：基于粗略定位 + [Open-Meteo](https://open-meteo.com/) 自动推荐对应声音组合。
  - 右上角菜单支持**随机搭配**（跨分类抽取 2–3 个已就绪音轨）、睡眠定时（结束前 30s 渐弱）、目录刷新与缓存清理。
- **听感与混音控制**
  - 底部浮动玻璃迷你播放条（空闲自动隐藏，跨 Tab 保持）。
  - **起播渐入**（1.5s 平滑曲线）、**自然起伏（Meander）**（5–12s 随机余弦呼吸浮动）、**耳机断开自动暂停**。
  - **允许与其他应用同时播放**开关（默认开启，不抢音频焦点、不占音乐媒体卡片）。
- **控制中心快捷磁贴与悬浮窗**
  - `TileService` 单击一键开关（恢复上次搭配 / 全部暂停，同步刷新磁贴状态）。
  - 长按（`QS_TILE_PREFERENCES`）弹出仿 HyperOS 4 `蓝牙` 卡片质感的烟熏玻璃面板：顶部开关、媒体音量滑块、按 `固定搭配 → 收藏 → 常用排序` 展示秒播声音列表，兼容横屏对称居中。
- **探索工具箱**
  - **实时噪点 + 6 段均衡**：`AudioTrack` 实时合成 **白 / 粉 / 棕 / 蓝 / 紫** 五色噪点（零体积、零循环接缝）+ 6 段 RBJ Biquad EQ（`125 Hz – 4 kHz`，±12 dB）。
  - **双耳节拍**：立体声正弦波合成（`Delta 2.5Hz / Theta 6Hz / Alpha 10Hz / Beta 16Hz` + `120–360 Hz` 基频调节）。
  - **呼吸练习**、**番茄专注**、**翻页时钟**。
- **国际化与主题**
  - 支持联合国 6 种官方语言（简体中文 / English / Français / Español / Русский / العربية，阿拉伯语完整 RTL 镜像），应用内即时切换且同步翻译全部音效名与分类。
  - 支持浅色 / 深色 / 跟随系统 / Monet 动态取色、种子强调色、渐进模糊与超椭圆圆角。

## 环境与构建

- **Gradle**: `9.9.4` / **AGP**: `9.5.3`（内置 Kotlin）/ **Compose Compiler**: `2.5.0`
- **JDK**: `21`
- **SDK**: `compileSdk = 37.2` / `targetSdk = 37` / `minSdk = 33`

```bash
./gradlew :app:assembleDebug
```

Windows PowerShell：

```powershell
.\gradlew.bat :app:assembleRelease
```

> 说明：`app/build.gradle.kts` 中 `release` 当前暂用 `debug` 签名方便本地测试；正式对外分发前请替换为自己的正式 keystore。

## 目录结构

```text
app/src/main/kotlin/org/hushio/app/
├── MainActivity.kt               # Edge-to-edge 与系统栏外观同步
├── QuickSoundPanelActivity.kt    # 控制中心长按烟熏玻璃快捷面板
├── tile/HushioTileService.kt     # 控制中心快捷磁贴
├── audio/                        # 多轨 Media3 引擎、AudioTrack 实时合成、远程缓存、SAF 本地导入
├── weather/WeatherManager.kt     # Open-Meteo 天气与逆地理编码缓存
├── prefs/                        # SharedPreferences 与收藏/搭配存储
├── i18n/                         # 6 语言 UI 字符串与音效译名
├── state/HushioAppState.kt       # 不可变 UI 状态与路由枚举
├── theme/HushioTheme.kt          # Miuix ThemeController 与色彩配置
└── ui/                           # Sounds / Explore / Settings / 抽屉 / 呼吸 / 番茄 / 时钟 / 噪点 / 双耳节拍
```

## 开源许可与致谢

本项目基于 **[Apache License 2.0](LICENSE)** 开源，第三方依赖与资源版权声明见 [NOTICE](NOTICE)：

- [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix)（Apache-2.0）
- [XMSLEEP](https://github.com/Tosencen/XMSLEEP)（MIT）—— 内置白噪音与提示音素材（CC0 / Pixabay Content License）及品牌标志起源
- [Tabler Icons v3.31.0](https://github.com/tabler/tabler-icons)（MIT）
- [moodist](https://github.com/remvze/moodist)（MIT）
- [Open-Meteo](https://open-meteo.com/)（天气氛围数据源）

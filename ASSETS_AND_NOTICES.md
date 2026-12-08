# 素材版权、AI 声明与第三方开源声明 (Assets & Third-Party Notices)

本文件说明 **GoziWar** 仓库内源代码、音频、图像及第三方依赖库的版权归属与使用许可。

---

## 1. 源代码许可 (Source Code)

- 目录范围：`app/src/main/java/**`、`app/src/main/res/**/*.xml`、`build.gradle.kts`、`app/build.gradle.kts`、`settings.gradle.kts`、`gradle.properties`
- 许可协议：**[MIT License](LICENSE)**（`Copyright (c) 2026 Eiyowe`）。可自由用于学习、修改、派生开发与分发，但需保留原始版权声明与 MIT 许可声明。

---

## 2. 音频素材声明 (Audio Assets)

### 2.1 CC0 开源可商用音效
- 文件：`app/src/main/res/raw/sfx_accent.wav`、`sfx_flip.wav`、`sfx_soft_warn.wav`、`sfx_success.wav`、`sfx_tap.wav`、`sfx_tick.wav`
- 许可协议：**CC0 1.0 Universal (Public Domain Dedication)** —— 无版权限制，允许自由复制、修改与商业使用。

### 2.2 背景音乐与程序化 8-bit 音效
- 背景音乐：`app/src/main/res/raw/bgm_home.mp3`、`bgm_stage.mp3`、`bgm_boss.mp3`（文件内嵌 `Google LLC` C2PA 内容来源凭证，为作者本人通过 AI 音频工具生成并持有的配乐资产）
- 战斗 8-bit 音效：[GoziWarAudio.kt](app/src/main/java/com/goziwords/goziwar/GoziWarAudio.kt) 中实时波形合成的 Chiptune 音效（受 MIT 协议覆盖）
- 使用范围：允许随本开源项目运行、编译与非独立商业拆分使用；未经作者授权，请勿将 `bgm_*.mp3` 提取为独立商业音效包/曲库再分发。

---

## 3. 美术与像素贴图声明 (Visual & Pixel-Art Assets)

- 文件范围：`app/src/main/res/drawable-nodpi/*.png`、`app/src/main/res/mipmap-*/ic_launcher*.png`
- 来源说明：全部战机、Boss、背景、Logo 及应用图标均由作者使用 **Gemini** 与 **GPT** 辅助生成，并结合自研像素脚本裁剪、去背、精修后集成，无任何第三方商业游戏拆包或侵权立绘素材。
- 使用范围：可随本项目代码一并编译、展示与非独立商业拆分分发；本仓库所含全部角色与机体命名均为原创设定，与任何商业动漫、游戏或虚拟形象无关联。

---

## 4. 第三方开源依赖声明 (Third-Party Libraries)

本项目构建及运行时使用以下开放源代码组件（均基于 **Apache License 2.0**，与 MIT 兼容）：

| 组件 | 归属方 | 协议 |
|---|---|---|
| AndroidX Core KTX (`androidx.core:core-ktx`) | Google LLC (AOSP) | Apache-2.0 |
| AndroidX Activity Compose (`androidx.activity:activity-compose`) | Google LLC (AOSP) | Apache-2.0 |
| Jetpack Compose (`androidx.compose.*` BOM) | Google LLC (AOSP) | Apache-2.0 |
| Kotlin Standard Library & Compiler (`org.jetbrains.kotlin.*`) | JetBrains s.r.o. | Apache-2.0 |
| Gson (`com.google.code.gson:gson`) | Google LLC | Apache-2.0 |

---

## 5. 商标免责声明 (Trademark Notice)

本文中提及的 **Android**、**Jetpack Compose**、**Gemini** 为 Google LLC 注册商标或服务标识；**Kotlin** 为 JetBrains s.r.o. 商标；**GPT** 为 OpenAI 商标；**Unity**、**Godot**、**LibGDX** 等名词仅作技术对比说明。本项目为独立开源作品，与上述组织或企业无任何官方合作、背书或从属关系。

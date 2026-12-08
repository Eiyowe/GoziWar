<div align="center">

<img src="app/src/main/res/drawable-nodpi/goziwar_title_logo.png" alt="GoziWar Logo" width="420" />

### 纯原生 Jetpack Compose + Canvas 16-bit 像素弹幕射击 RPG（零游戏引擎）

*Pure Android Jetpack Compose & Canvas Bullet-Hell Shmup RPG — No Unity, No Godot, No LibGDX*

[![Android](https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.20-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Canvas%2060fps-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-FACC15.svg)](LICENSE)

[下载最新 Release APK](https://github.com/Eiyowe/GoziWar/releases) · [核心亮点](#核心技术与玩法亮点) · [编译运行](#编译运行) · [素材声明](#开源协议与素材声明)

</div>

---

## 项目简介

**GoziWar** 是一款完全基于 **Android Jetpack Compose + Canvas** 手写的像素风纵版弹幕射击 RPG（独立单包名 `com.goziwords.goziwar`）。不依赖 Unity、Godot 或 LibGDX 等任何外部游戏引擎，全项目仅使用 Kotlin、Jetpack Compose UI 与 Gson 实现完整游戏循环、碰撞检测、多阶段 Boss 弹幕机、肉鸽卡牌养成以及 8-bit 像素音效系统。

<div align="center">
<table>
  <tr>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/ship_goziwar.png" width="76"/><br/><sub>粉彩超电磁少女</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/ship_zheng.png" width="76"/><br/><sub>Zheng·Mk-I</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/ship_kagero.png" width="76"/><br/><sub>Kagero-焦01号</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/ship_full.png" width="76"/><br/><sub>Full-全01</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/boss_crimson_witch.png" width="84"/><br/><sub>绯月魔女</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/boss_moyin.png" width="84"/><br/><sub>时渊圣女</sub></td>
    <td align="center"><img src="app/src/main/res/drawable-nodpi/boss_dreadnought.png" width="110"/><br/><sub>虚空无畏战舰</sub></td>
  </tr>
</table>
</div>

---

## 核心技术与玩法亮点

- **零游戏引擎的 60fps Compose Canvas 引擎**
  - 利用 `withInfiniteAnimationFrameNanos` 驱动确定性 `dt` 战斗主循环（[GoziWarGame.kt](app/src/main/java/com/goziwords/goziwar/GoziWarGame.kt) / [GoziWarEngine.kt](app/src/main/java/com/goziwords/goziwar/GoziWarEngine.kt)），在一层 `Canvas` 内完成背景视差滚动、动态粒子火花、像素尾焰、弹幕拖尾与碰撞结算。
  - 自定义硬边 16-bit 像素控件系统（[GoziWarPixelUi.kt](app/src/main/java/com/goziwords/goziwar/GoziWarPixelUi.kt)），包含铆钉装甲边框、双层生命/护盾进度条与可交互商店 UI。
- **双世界 10 关冒险 + 多阶段高观赏性 Boss**
  - 涵盖两大像素世界（`1-1 ~ 2-5`）、`10` 种行为迥异的敌机（自爆蝠、分裂史莱姆、狙击机、护盾龟、布雷机等）与 **7 位风格化多阶段 Boss**（含时间回溯、血月领域、引力奇点等弹幕编排，[GoziWarBossAI.kt](app/src/main/java/com/goziwords/goziwar/GoziWarBossAI.kt)）。
  - 战前可选 **普通 / 困难 / 地狱** 三档难度；内置 Boss 高频受击**动态护甲减伤**机制（顶部 HUD 实时显示减伤百分比）。
- **无尽肉鸽挑战 & 全宽无畏战舰**
  - 通关 `1-5` 解锁无尽模式：波次敌机随波次叠加血量与弹幕密度，每 `3` 波随机抽取属性强化卡牌，第 `20 / 40 / 60...` 波登场全屏宽度像素**虚空无畏战舰**，结合双货币（金币 + 钻石）解锁与升阶体系。
- **15+ 专属弹道战机 & 开发者战机**
  - 每台战机均配备独立普通射击、特殊武器、环绕僚机、专属必杀技与动态像素尾焰渲染（[GoziWarBulletSprites.kt](app/src/main/java/com/goziwords/goziwar/GoziWarBulletSprites.kt) / [GoziWarSprites.kt](app/src/main/java/com/goziwords/goziwar/GoziWarSprites.kt)）。
  - 开发者战机在激活前默认从机库隐藏，可在「设置」界面连续点击底部 Logo `7` 次查看公开开发者兑换码。
- **实时 Chiptune 音效合成 + BGM 系统**
  - [GoziWarAudio.kt](app/src/main/java/com/goziwords/goziwar/GoziWarAudio.kt) 结合 `AudioTrack` / `SoundPool` 与自研背景音乐无缝切换大厅、关卡与 Boss 战斗节奏。
- **附带实验性局域网联机源码参考**
  - 为保证单机核心体验流畅稳定，当前 `v2.5.0` 开源发行版已从大厅隐藏双人联机入口；完整的 UDP + TCP 双通道实验联机代码仍保留于 [GoziWarLanCoop.kt](app/src/main/java/com/goziwords/goziwar/GoziWarLanCoop.kt) 供交流学习。

---

## 目录结构

```text
app/src/main/java/com/goziwords/goziwar/
├── GoziWarActivity.kt       # 应用入口与 Gson 本地存档归一化
├── GoziWarData.kt           # 战机、武器、饰品、关卡、Boss、无尽卡牌配置
├── GoziWarEngine.kt         # 主循环、物理/弹幕更新、碰撞、伤害与 Boss 动态减伤
├── GoziWarBossAI.kt         # 多阶段 Boss 弹幕编排与无畏战舰逻辑
├── GoziWarRender.kt         # Compose Canvas 战场主渲染器
├── GoziWarBulletSprites.kt  # 像素射弹与 Boss 华丽弹幕精灵缓存
├── GoziWarSprites.kt        # 动态像素尾焰、头像与阵型渲染
├── GoziWarScreens.kt        # 大厅、世界地图、机库、装备、设置界面
├── GoziWarShopAndBuffs.kt   # 金币/钻石商店与无尽肉鸽选卡界面
├── GoziWarPixelUi.kt        # 16-bit 像素 UI 基础组件库
├── GoziWarAudio.kt          # CC0 音效 + BGM + 8-bit 音效管理
├── GoziWarHaptics.kt        # 战斗触觉震动反馈
├── GoziWarTheme.kt          # 深空像素暗色主题与配色
└── GoziWarLanCoop.kt        # (实验性源码保留) UDP/TCP 局域网双人联机模块
```

---

## 编译运行

- **直接体验**：前往 [Releases](https://github.com/Eiyowe/GoziWar/releases) 下载安装 `GoziWar_v2.5.0_release.apk`（Android 7.0+）。
- **源码编译**（JDK 17 + Android SDK 35）：

```bash
# 编译 Debug 包
./gradlew assembleDebug

# 编译 Release 包
./gradlew assembleRelease
```

---

## 开源协议与素材声明

完整版权与第三方依赖清单请参见 **[ASSETS_AND_NOTICES.md](ASSETS_AND_NOTICES.md)**：

1. **源代码**：遵循 [MIT License](LICENSE) 开源，可自由学习、修改与二次开发；仓库内 `assembleRelease` 默认启用 debug 签名以便直接编译测试（正式上架分发请自行配置私有签名密钥）。
2. **UI 与战斗交互音效 (`app/src/main/res/raw/sfx_*.wav`)**：采用 **CC0 1.0 (Public Domain)** 开源可商用音效。
3. **背景音乐与程序化 8-bit 音效 (`bgm_*.mp3` & `GoziWarAudio.kt`)**：为作者本人持有的原创/AI 配乐资产，随项目开源运行时使用。
4. **像素美术贴图 (`app/src/main/res/drawable-nodpi/*.png`)**：由作者使用 **Gemini** 与 **GPT** 辅助生成并手工精修裁边，随本项目开源使用；全游戏角色与Boss命名均为原创设定，无任何第三方商业素材拆包或IP授权关联。
5. **第三方依赖**：基于 AndroidX / Jetpack Compose / Kotlin / Gson（均遵循 **Apache-2.0** 协议）。

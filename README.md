# Antigravity 中文汉化（Android LSPosed 模块）

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Platform: Android 14+](https://img.shields.io/badge/Android-14%2B%20(API%2034%2B)-3DDC84.svg)](#兼容环境)
[![Framework: LSPosed](https://img.shields.io/badge/Framework-LSPosed%20%2F%20Xposed-orange.svg)](#安装与使用)
[![CI Build](https://github.com/hutaoze177/antigravity-zh-lsposed/actions/workflows/build.yml/badge.svg)](https://github.com/hutaoze177/antigravity-zh-lsposed/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/hutaoze177/antigravity-zh-lsposed)](https://github.com/hutaoze177/antigravity-zh-lsposed/releases)

> 面向 **Android 正式版 Google Antigravity（`com.google.android.apps.antigravity`）** 的轻量级、无侵入、零权限原生中文界面本地化 LSPosed (Xposed) 模块。
>
> **English Summary**: A lightweight, zero-permission, non-invasive LSPosed/Xposed module that localizes the official Google Antigravity Android app (`com.google.android.apps.antigravity`) into Simplified Chinese by hooking `android.content.res.Resources` using stable resource entry names (`entryName`) rather than hardcoded numeric IDs. It does not modify the original APK or signature, and never touches networking, authentication, billing, or user data.

---

## 核心亮点

- **跨版本抗漂移（按稳定资源名匹配）**：通过 `getResourceEntryName(resId)` 动态匹配语义键名（如 `home_new_thread`、`settings_telemetry_toggle`），并写入 `ConcurrentHashMap<Int, String>` 缓存实现 $O(1)$ 零开销查找；相比硬编码 `0x7f12xxxx` 数字 ID，在 Google Antigravity 版本迭代时具备更强的稳定性。
- **精准覆盖 `1,490` 条业务 UI 词条**：针对官方 `split_config.zh.apk` 缺失的 Antigravity 业务界面（首页、对话、设置、项目管理、插件、模型选择、远控配对、产物预览、授权提示等）提供自然简洁的简体中文译文。
- **100% 格式化占位符安全校验**：构建前逐条校验所有 Java 格式化占位符（`%s`、`%1$s`、`%d`、`%%` 等）与 ICU 复数变量，确保 **0 错配**；已自动过滤 SVG 矢量路径及非 UI 技术键。
- **云端插件描述展示层汉化**：针对插件市场/已安装插件列表的动态英文简介，通过 Android 框架排版入口（`BoringLayout` / `StaticLayout.Builder`）做纯展示层整句精确匹配（不碰网络层、不依赖混淆类名），并支持外置 `plugin_descriptions_zh.json` 热更新补充。
- **外置词典热更新**：无需重新编译 APK，只需在手机本地放置 `/sdcard/Android/media/com.google.android.apps.antigravity/locale_zh.json`（或 `plugin_descriptions_zh.json`）即可实时覆盖或补充任意词条。
- **极简纯净 & 零权限**：无桌面启动图标、`AndroidManifest.xml` 零权限申请、纯 Kotlin + Gradle Kotlin DSL 构建、安装包仅约 `2.3 MB`。

---

## 模块信息与兼容环境

| 项目 | 说明 |
|---|---|
| 模块包名 | `io.antigravityzh.lsposed` |
| 目标作用域 | `com.google.android.apps.antigravity` |
| 最低系统要求 | Android 14+（`minSdk = 34`，与目标应用官方要求一致） |
| 目标编译 SDK | Android API 36（`compileSdk = 36` / `targetSdk = 36`） |
| 依赖框架 | LSPosed（Xposed API 82 / `xposedminversion = 93`） |
| 内置词条数 | `1,490` 条原创简体中文 UI 译文（`assets/locale_zh.json`） |

---

## 工作原理与防崩护栏（Fail-Open）

正式版 Android Antigravity 为纯原生 **Jetpack Compose + Material 3** 应用，界面文字通过 `stringResource(R.string.xxx)` 经由 `android.content.res.Resources` 读取。本模块仅 Hook 以下三个本地读取入口：

- `Resources.getText(int)`
- `Resources.getString(int)`
- `Resources.getString(int, Object[])`

```mermaid
flowchart LR
    A["Resources.getText / getString(resId)"] --> B{"resId 高 8 位 == 0x7f?"}
    B -- 否（系统框架资源） --> Z["直接放行原版结果"]
    B -- 是 --> C{"idCache 缓存命中?"}
    C -- 命中译文 --> E["返回中文 / 安全 String.format"]
    C -- 命中未翻译标记 --> Z
    C -- 未命中 --> D["校验包名 == antigravity 且类型为 string\n按 entryName 查询 locale_zh.json 并缓存"]
    D -- 命中 --> E
    D -- 未命中 / 任何异常 --> Z
```

### 四重安全护栏
1. **严格包隔离**：仅在 `com.google.android.apps.antigravity` 进程内挂载，快速跳过所有非 `0x7f......` 的 Android 系统框架资源，绝不干扰系统或其他库。
2. **防递归死循环**：内置 `ThreadLocal<Boolean>` 重入守卫，解析资源名期间绝不二次触发 Hook。
3. **格式化安全兜底**：`getString(int, Object...)` 内使用 `try/catch` 包裹 `String.format`，任何异常自动回退原始英文结果（Fail-Open），绝不因格式化异常导致宿主闪退。
4. **天生零误伤正文**：只拦截官方 UI 字符串资源 ID，永远不会改动 AI 对话正文、代码 Diff、文件路径或用户输入内容。

---

## 安装与使用

1. 前往 [Releases](https://github.com/hutaoze177/antigravity-zh-lsposed/releases) 下载最新 `antigravity-zh-lsposed-*-debug.apk` 并安装（本模块无桌面图标）。
2. 打开 **LSPosed Manager** → 模块 → 启用 **Antigravity 中文汉化**。
3. 确认作用域勾选 **`com.google.android.apps.antigravity`**。
4. **强行停止**并重新打开 Google Antigravity，即可看到原生中文界面。
5. 如需回退或停用：在 LSPosed Manager 中关闭本模块并重启 Google Antigravity 即可完全恢复原状。

### 验证是否生效（LSPosed 日志排查）
在 LSPosed Manager 日志（或 `adb logcat`）中搜索关键字 `[AntigravityZh]`，正常加载会输出类似以下日志：
```text
[AntigravityZh] loaded in com.google.android.apps.antigravity (com.google.android.apps.antigravity)
[AntigravityZh] loaded bundled assets/locale_zh.json (1490 entries)
[AntigravityZh][ResHook] Resources hooks installed (1490 entries ready)
```

---

## 外置词典热更新（自定义译文）

无需重编译 APK，即可随时微调或补充词条：

1. 在手机存储创建文件：
   ```text
   /sdcard/Android/media/com.google.android.apps.antigravity/locale_zh.json
   ```
2. 写入标准 UTF-8 JSON（格式为 `"资源键名": "自定义中文"`）：
   ```json
   {
     "home_new_thread": "开启新对话",
     "settings_telemetry_toggle": "开启诊断遥测"
   }
   ```
3. 强行停止并重新打开 Google Antigravity，外置文件中的条目将自动覆盖内置词典。

---

## 编译与构建

### 方式一：GitHub Actions 云端自动构建（推荐）
推送到 `main` 分支或手动触发 [.github/workflows/build.yml](.github/workflows/build.yml)，云端会自动校验 `locale_zh.json` 语法并使用 **JDK 17 + Android SDK API 36 + Gradle 8.11.1** 编译上传 Debug APK。

### 方式二：本地构建
环境要求：JDK 17、Gradle 8.11.1、Android SDK API 36。
```bash
gradle assembleDebug
# 输出路径: app/build/outputs/apk/debug/app-debug.apk
```

---

## 常见问题（FAQ）

- **Q：安装后桌面找不到图标？**  
  A：正常现象。本模块设计为纯后台无图标 LSPosed 模块，直接在 LSPosed Manager 的「模块」列表中启用即可。
- **Q：启用后界面仍是英文？**  
  A：请确认三点：① 已在 LSPosed 中勾选 `com.google.android.apps.antigravity` 作用域；② 已对 Google Antigravity 执行**强行停止**后再重新启动；③ 检查 LSPosed 日志中是否有 `[AntigravityZh]` 输出。
- **Q：会影响 Google 账号安全或触发完整性检测吗？**  
  A：本模块不修改原版 APK 文件与签名，不申请网络/敏感权限，也不 Hook 任何网络、认证、计费或遥测逻辑，仅作用于本地 UI 字符串资源展示。

---

## 合规与免责声明

- 本项目为非官方开源本地化工具，与 Google 无任何隶属或官方背书关系。
- 仓库中不包含任何原版 APK、反编译代码或闭源英文文案；`assets/locale_zh.json` 仅包含资源键名与原创简体中文译文。
- 本项目仅供个人学习与体验使用，使用过程中产生的一切风险由使用者自行承担。

## 开源协议与致谢

本项目基于 **MIT License** 开源，详见 [LICENSE](LICENSE)。  
部分桌面端通用中文术语参考了开源社区项目 [Antigravity-Chinese-Localization](https://github.com/antigravity-cn-community/Antigravity-Chinese-Localization)（MIT License）。

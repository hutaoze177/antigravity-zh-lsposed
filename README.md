# Antigravity 中文汉化（Android LSPosed 模块）

面向 **Android 正式版 Google Antigravity（`com.google.android.apps.antigravity`）** 的轻量级、无侵入、零权限原生中文界面本地化 LSPosed (Xposed) 模块。

## 合规与安全设计原则

- **不修改原版 APK 与签名**：纯 LSPosed 运行时挂载，保持 Google Play 原版签名与完整性校验不受影响。
- **仅作用于本地 UI 展示层**：仅 Hook `android.content.res.Resources` 的本地字符串资源读取接口（`getText(int)`、`getString(int)`、`getString(int, Object...)`），**不触碰网络请求、认证登录、计费、遥测开关或任何业务逻辑**。
- **零权限申请**：`AndroidManifest.xml` 不声明网络或任何敏感权限，无数据外传。
- **多重防崩护栏（Fail-Open）**：
  - 仅匹配目标应用自身资源（`0x7f......` 且资源包名为 `com.google.android.apps.antigravity`），绝不干扰 Android 系统框架资源；
  - `ThreadLocal` 防重入守卫，杜绝递归死循环；
  - 带参格式化 `String.format` 异常自动回退原版字符串，绝不因占位符差异导致闪退；
  - 所有翻译词条在构建前均通过格式化占位符（`%s` / `%1$s` / `%d` 等）100% 校验。
- **版权合规**：词典文件 `app/src/main/assets/locale_zh.json` 仅包含资源键名（`entryName`）与原创简体中文译文，不包含原版 APK 或闭源英文文案。

## 安装与使用

1. 安装编译生成的 Debug APK（无桌面图标）。
2. 在 **LSPosed Manager** 中启用 **Antigravity 中文汉化**，确认作用域仅勾选 `com.google.android.apps.antigravity`。
3. 强行停止并重新打开 Google Antigravity 即可生效；如遇任何问题，取消勾选模块并重启目标应用即可完全恢复。
4. （可选）如需自定义或微调任意词条，可在手机存储创建 `/sdcard/Android/media/com.google.android.apps.antigravity/locale_zh.json`（标准 JSON `{ "entry_name": "自定义中文" }`），重启目标应用即自动覆盖生效。

## 编译方式

- **GitHub Actions**：推送后自动通过 [.github/workflows/build.yml](.github/workflows/build.yml) 编译出 Debug APK。
- **本地编译**：需要 JDK 17、Gradle 8.11.1 与 Android SDK API 36，运行 `gradle assembleDebug`。

## 开源协议与致谢

本项目基于 **MIT License** 开源，详见 [LICENSE](LICENSE)。部分桌面端通用术语参考了开源社区项目 [Antigravity-Chinese-Localization](https://github.com/antigravity-cn-community/Antigravity-Chinese-Localization)（MIT License）。

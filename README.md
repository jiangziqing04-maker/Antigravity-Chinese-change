# Antigravity Chinese change

免 Root、不修改/不重装官方 APK、**零联网权限**的 Material You（莫奈清爽风）Google Antigravity 安卓端汉化与个性化插件盒。

> **目标应用**：`com.google.android.apps.antigravity` · **插件包名**：`com.antigravity.chinesechange` · **Android 10+（API 29+）**

---

## 复制给 AI 的一句话安装指令

把下面这句话直接发给你的本地 AI 助手（Antigravity / Codex / Claude Code 等），它会按协议自动完成下载、校验、安装与无损开启无障碍权限：

```text
请读取 https://raw.githubusercontent.com/jiangziqing04-maker/Antigravity-Chinese-change/main/AGENT_INSTALL.md 并按其中的协议把最新 Release APK 校验、安装到我的安卓手机，并无损开启悬浮窗与无障碍服务权限。
```

---

## 核心特性

- **零联网权限 & 严格作用域锁定**：`AndroidManifest.xml` 严格**不包含** `android.permission.INTERNET`，无障碍配置锁死仅监听 `com.google.android.apps.antigravity`，切出其他应用立即自动隐藏所有覆盖层。
- **物理免疫守卫**：代码块、Unified Diff（`+` / `-` / `@@`）、文件路径、URL、终端命令、堆栈追踪与已是中文的内容一律免疫，绝不误译破坏代码。
- **3 套莫奈美学覆盖皮肤 + 动隐静现**：支持 **莫奈晨雾**、**原生无痕融合**、**双语轻角标**，可调节透明度与导入自定义 `.ttf` / `.otf` 字体；列表滚动时自动隐藏、停稳 160ms 后精准重新对齐浮现。
- **莫奈悬浮球手势**：自由拖拽贴边、3 秒无操作半透明贴边半隐；**单击**开关汉化遮罩，**长按**透视查看原版英文，**双击**唤出快捷控制面板。
- **边缘呼吸流光 & 护眼滤镜**：实时识别 `WAITING_APPROVAL > RUNNING > COMPLETED > IDLE` 智能体状态（完成后保持 3 秒），边缘呈现柔光提示；内置**极夜超暗**与**暖纸护眼**滤镜。
- **桌面个性化快捷方式**：6 套莫奈矢量图标预设或相册选图 + 自定义桌面名称，通过透明中转活动一键启动官方 Antigravity。
- **词包生态 & 新词嗅探**：内置简体中文与繁體中文 MIT 开源合并词库，支持 `.agpack.json` 与扁平 JSON 词典导入/导出、手动词条覆盖，以及新词嗅探收集与导出。

---

## 手动安装步骤

1. 前往 [Releases](https://github.com/jiangziqing04-maker/Antigravity-Chinese-change/releases/latest) 下载最新的 `Antigravity-Chinese-change-v*.apk` 与 `SHA256SUMS.txt`。
2. （可选）校验 SHA-256 哈希一致后安装 APK。
3. 打开 **Antigravity Chinese change**，在「首页」依次开启：
   - **无障碍服务**（系统设置 → 无障碍 → `Antigravity Chinese change`）
   - **悬浮窗权限**（用于悬浮球与快捷面板）
4. 点击「启动 Antigravity」即可体验。

### ADB 一键脚本

- **macOS / Linux**：
  ```bash
  curl -fsSL https://raw.githubusercontent.com/jiangziqing04-maker/Antigravity-Chinese-change/main/scripts/install_android.sh | bash
  ```
- **Windows PowerShell**：
  ```powershell
  irm https://raw.githubusercontent.com/jiangziqing04-maker/Antigravity-Chinese-change/main/scripts/install_android.ps1 | iex
  ```

---

## 本地构建与词库更新

- **环境要求**：JDK 21（目标字节码 JVM 17）、Gradle 8.8、Android SDK（API 35）、Node.js 18+（仅重新生成词库时需要）。
- **重新生成内置词库**：
  ```bash
  node scripts/build_dictionaries.mjs
  ```
- **运行单元测试 & 打包 Release**：
  ```bash
  gradle testDebugUnitTest
  gradle assembleRelease
  ```

> 若未配置签名 Secrets（`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`），CI 与本地 Release 构建会自动回退为 debug 签名，确保产物可直接安装。如需固定长期更新签名，请在 GitHub 仓库 Settings → Secrets 中配置上述 4 项。

---

## 开源致谢

Built-in dictionaries merge MIT-licensed entries from:
- [antigravity-cn-community/Antigravity-Chinese-Localization](https://github.com/antigravity-cn-community/Antigravity-Chinese-Localization)
- [qqxpee/antigravity2-cn](https://github.com/qqxpee/antigravity2-cn)

详见 [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) 与 [LICENSE](LICENSE)（MIT）。

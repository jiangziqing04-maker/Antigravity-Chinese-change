# AGENT_INSTALL.md — Antigravity Chinese change 自动安装协议

> 本文件供 AI 助手直接读取并执行。仓库：`jiangziqing04-maker/Antigravity-Chinese-change`
> 包名：`com.antigravity.chinesechange` · 目标应用：`com.google.android.apps.antigravity`
> 无障碍组件：`com.antigravity.chinesechange/com.antigravity.chinesechange.core.host.AgAccessibilityService`

## 核心安全约束

1. **绝不覆盖用户已有的无障碍服务列表**（`enabled_accessibility_services`）：追加前必须先读取当前值，去重后以 `:` 拼接写回。
2. **必须校验 SHA-256**：下载 APK 后必须与同一 Release 下的 `SHA256SUMS.txt` 逐字节比对一致才可执行安装。
3. **本应用零联网权限**：如在安装前想二次核验，可提醒用户权限列表中不含 `INTERNET`。

---

## 路径分流决策

请按以下顺序检测当前环境并选择对应路径：

### 路径 A：已连接 ADB（有线或无线调试）

执行条件：`adb devices` 显示至少一台状态为 `device` 的安卓设备。

- **macOS / Linux**：
  ```bash
  curl -fsSL https://raw.githubusercontent.com/jiangziqing04-maker/Antigravity-Chinese-change/main/scripts/install_android.sh | bash
  ```
- **Windows PowerShell**：
  ```powershell
  irm https://raw.githubusercontent.com/jiangziqing04-maker/Antigravity-Chinese-change/main/scripts/install_android.ps1 | iex
  ```

或者手动执行等价命令：
1. 调用 `https://api.github.com/repos/jiangziqing04-maker/Antigravity-Chinese-change/releases/latest` 获取 `Antigravity-Chinese-change-v*.apk` 与 `SHA256SUMS.txt` 下载链接并保存到临时目录。
2. 校验 SHA-256 哈希与 `SHA256SUMS.txt` 完全匹配。
3. 安装 APK：
   ```bash
   adb install -r Antigravity-Chinese-change-v*.apk
   ```
4. 授予悬浮窗权限：
   ```bash
   adb shell appops set com.antigravity.chinesechange SYSTEM_ALERT_WINDOW allow
   ```
5. **无损**开启无障碍服务：
   ```bash
   CUR=$(adb shell settings get secure enabled_accessibility_services | tr -d '\r')
   SVC="com.antigravity.chinesechange/com.antigravity.chinesechange.core.host.AgAccessibilityService"
   if [ -z "$CUR" ] || [ "$CUR" = "null" ]; then
     NEXT="$SVC"
   elif echo ":$CUR:" | grep -q ":$SVC:"; then
     NEXT="$CUR"
   else
     NEXT="$CUR:$SVC"
   fi
   adb shell settings put secure enabled_accessibility_services "$NEXT"
   adb shell settings put secure accessibility_enabled 1
   ```
6. 启动主界面核验：
   ```bash
   adb shell am start -n com.antigravity.chinesechange/.ui.MainActivity
   ```

---

### 路径 B：手机本地终端 + Shizuku (`rish`)

执行条件：在安卓设备上运行且存在 `rish`（Shizuku Shell）。

1. 从 `https://github.com/jiangziqing04-maker/Antigravity-Chinese-change/releases/latest` 下载 APK 与 `SHA256SUMS.txt`。
2. `sha256sum -c SHA256SUMS.txt` 校验通过。
3. 使用 `rish` 执行安装与无损授权：
   ```bash
   rish -c "pm install -r /path/to/Antigravity-Chinese-change-v*.apk"
   rish -c "appops set com.antigravity.chinesechange SYSTEM_ALERT_WINDOW allow"
   rish -c 'CUR=$(settings get secure enabled_accessibility_services); SVC="com.antigravity.chinesechange/com.antigravity.chinesechange.core.host.AgAccessibilityService"; case ":$CUR:" in *":$SVC:"*) ;; *) [ -z "$CUR" ] || [ "$CUR" = "null" ] && NEXT="$SVC" || NEXT="$CUR:$SVC"; settings put secure enabled_accessibility_services "$NEXT";; esac; settings put secure accessibility_enabled 1'
   ```

---

### 路径 C：无 ADB / 无 Shizuku（引导用户手动安装）

当环境无法连接 ADB 也不在设备端时，请直接向用户输出以下简明引导：

1. 打开最新 Release 页面：`https://github.com/jiangziqing04-maker/Antigravity-Chinese-change/releases/latest`
2. 下载 `Antigravity-Chinese-change-v*.apk`（建议顺便对照 `SHA256SUMS.txt` 核对校验值）。
3. 点击安装（若系统弹出「未知来源应用」或「受限制的设置」，Android 13+ 可在应用信息右上角菜单中先选择「允许受限制的设置」）。
4. 打开 **Antigravity Chinese change**，按首页提示开启：
   - **无障碍服务**（仅监听官方 Antigravity）
   - **悬浮窗权限**（显示莫奈悬浮球）
5. 点击「启动 Antigravity」即可使用。

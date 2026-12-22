package com.antigravity.chinesechange.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.antigravity.chinesechange.core.host.AgAccessibilityService
import com.antigravity.chinesechange.core.host.ServiceBridge
import com.antigravity.chinesechange.core.store.ConfigStore
import com.antigravity.chinesechange.plugins.launcher.LauncherAliasManager
import com.antigravity.chinesechange.ui.screens.HomeScreen
import com.antigravity.chinesechange.ui.screens.PacksScreen
import com.antigravity.chinesechange.ui.screens.PluginsScreen
import com.antigravity.chinesechange.ui.theme.AntigravityMonetTheme

class MainActivity : ComponentActivity() {

    private lateinit var configStore: ConfigStore
    private var accessibilityEnabledState = mutableStateOf(false)
    private var overlayPermissionState = mutableStateOf(false)
    private var targetInstalledState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configStore = ConfigStore.get(this)
        refreshSystemStatus()

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSystemStatus()
            }
        })

        setContent {
            AntigravityMonetTheme {
                val config by configStore.config.collectAsState()
                val packs by configStore.packs.collectAsState()
                val sniffed by configStore.sniffed.collectAsState()
                val runtimeState by ServiceBridge.state.collectAsState()
                val accessibilityEnabled by accessibilityEnabledState
                val overlayGranted by overlayPermissionState
                val targetInstalled by targetInstalledState

                var selectedTab by remember { mutableIntStateOf(0) }

                val importPackLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri ?: return@rememberLauncherForActivityResult
                    val name = queryDisplayName(uri) ?: "imported_pack"
                    val raw = runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                    if (raw == null) {
                        toast("无法读取所选词包文件")
                    } else {
                        val res = configStore.importPackFromJson(raw, name.substringBeforeLast('.'))
                        res.onSuccess {
                            ServiceBridge.notifyConfigChanged()
                            toast("已导入词包：${it.name}（${it.entries.size} 条）")
                        }.onFailure {
                            toast("词包格式错误：${it.message}")
                        }
                    }
                }

                val exportSniffedLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri ?: return@rememberLauncherForActivityResult
                    runCatching {
                        val content = configStore.exportSniffedAsPack()
                        contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(content.toByteArray(Charsets.UTF_8))
                        }
                    }.onSuccess {
                        toast("已导出新词词包")
                    }.onFailure {
                        toast("导出失败：${it.message}")
                    }
                }

                val pickFontLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri ?: return@rememberLauncherForActivityResult
                    val name = queryDisplayName(uri) ?: "custom_font.ttf"
                    configStore.importCustomFont(uri, name)
                        .onSuccess {
                            ServiceBridge.notifyConfigChanged()
                            toast("已应用字体：$name")
                        }
                        .onFailure { toast("字体导入失败：${it.message}") }
                }

                val pickIconLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri ?: return@rememberLauncherForActivityResult
                    configStore.importCustomIcon(uri)
                        .onSuccess { toast("已加载自定义图标，可点击固定到桌面") }
                        .onFailure { toast("图片读取失败：${it.message}") }
                }

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Filled.Home, contentDescription = "首页") },
                                label = { Text("首页") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Filled.Build, contentDescription = "插件") },
                                label = { Text("插件") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "词包") },
                                label = { Text("词包") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                config = config,
                                runtimeState = runtimeState,
                                accessibilityEnabled = accessibilityEnabled,
                                overlayPermissionGranted = overlayGranted,
                                targetAppInstalled = targetInstalled,
                                onOpenAccessibilitySettings = {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                onOpenOverlaySettings = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                    startActivity(intent)
                                },
                                onLaunchAntigravity = {
                                    if (!LauncherAliasManager.launchTargetApp(this@MainActivity)) {
                                        toast("未检测到官方 Google Antigravity")
                                    }
                                },
                                onToggleOverlay = { enabled ->
                                    configStore.updateConfig { it.copy(overlayEnabled = enabled) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onSelectLanguage = { mode ->
                                    configStore.updateConfig { it.copy(languageMode = mode) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onToggleFloatingBall = { enabled ->
                                    configStore.updateConfig { it.copy(floatingBallEnabled = enabled) }
                                    ServiceBridge.notifyConfigChanged()
                                }
                            )

                            1 -> PluginsScreen(
                                config = config,
                                presets = configStore.builtinPresets,
                                onApplyPreset = { preset ->
                                    configStore.applyPreset(preset)
                                    ServiceBridge.notifyConfigChanged()
                                    toast("已应用预设：${preset.name}")
                                },
                                onSelectSkin = { skin ->
                                    configStore.updateConfig { it.copy(overlaySkin = skin) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onChangeOpacity = { opacity ->
                                    configStore.updateConfig { it.copy(overlayOpacity = opacity) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onPickFont = {
                                    pickFontLauncher.launch(arrayOf("font/*", "application/octet-stream"))
                                },
                                onClearFont = {
                                    configStore.clearCustomFont()
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onToggleEdgeGlow = { enabled ->
                                    configStore.updateConfig { it.copy(edgeGlowEnabled = enabled) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onSelectEyeCare = { mode ->
                                    configStore.updateConfig { it.copy(eyeCareMode = mode) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onChangeAliasName = { name ->
                                    configStore.updateConfig { it.copy(launcherAliasName = name) }
                                },
                                onSelectIconPreset = { preset ->
                                    configStore.updateConfig {
                                        it.copy(
                                            launcherIconPreset = preset,
                                            launcherCustomIconPath = null
                                        )
                                    }
                                },
                                onPickCustomIcon = {
                                    pickIconLauncher.launch(arrayOf("image/*"))
                                },
                                onClearCustomIcon = {
                                    configStore.clearCustomIcon()
                                },
                                onPinShortcut = {
                                    LauncherAliasManager.pinShortcut(
                                        context = this@MainActivity,
                                        label = config.launcherAliasName,
                                        preset = config.launcherIconPreset,
                                        customIconPath = config.launcherCustomIconPath
                                    ).onSuccess {
                                        toast("已发送桌面快捷方式请求")
                                    }.onFailure {
                                        toast(it.message ?: "无法创建快捷方式")
                                    }
                                }
                            )

                            2 -> PacksScreen(
                                config = config,
                                builtinZhCnCount = configStore.builtinZhCn.size,
                                builtinZhTwCount = configStore.builtinZhTw.size,
                                packs = packs,
                                sniffed = sniffed,
                                onImportPack = {
                                    importPackLauncher.launch(arrayOf("application/json", "text/plain"))
                                },
                                onTogglePack = { id, enabled ->
                                    configStore.togglePack(id, enabled)
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onDeletePack = { id ->
                                    configStore.deletePack(id)
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onAddOverride = { src, dst ->
                                    configStore.setUserOverride(src, dst)
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onRemoveOverride = { src ->
                                    configStore.removeUserOverride(src)
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onToggleSniffer = { enabled ->
                                    configStore.updateConfig { it.copy(snifferEnabled = enabled) }
                                    ServiceBridge.notifyConfigChanged()
                                },
                                onExportSniffed = {
                                    exportSniffedLauncher.launch("antigravity_sniffed.agpack.json")
                                },
                                onClearSniffed = {
                                    configStore.clearSniffed()
                                    ServiceBridge.notifyConfigChanged()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun refreshSystemStatus() {
        accessibilityEnabledState.value = isAccessibilityServiceEnabled()
        overlayPermissionState.value = Settings.canDrawOverlays(this)
        targetInstalledState.value = LauncherAliasManager.isTargetAppInstalled(this)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val targetComponent = "$packageName/${AgAccessibilityService::class.java.name}"
        val shortComponent = "$packageName/.core.host.AgAccessibilityService"
        return enabled.split(':').any {
            it.equals(targetComponent, ignoreCase = true) ||
                it.equals(shortComponent, ignoreCase = true)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}

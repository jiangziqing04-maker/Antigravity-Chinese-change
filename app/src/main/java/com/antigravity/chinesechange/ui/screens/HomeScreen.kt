package com.antigravity.chinesechange.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.core.model.ServiceRuntimeState
import com.antigravity.chinesechange.ui.components.LivePreviewStage

@Composable
fun HomeScreen(
    config: AppConfig,
    runtimeState: ServiceRuntimeState,
    accessibilityEnabled: Boolean,
    overlayPermissionGranted: Boolean,
    targetAppInstalled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onLaunchAntigravity: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onSelectLanguage: (LanguagePackMode) -> Unit,
    onToggleFloatingBall: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            )
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Antigravity Chinese change",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "免 Root · 零联网权限 · 仅作用于官方 Antigravity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(14.dp))

                StatusLine("无障碍服务", accessibilityEnabled || runtimeState.serviceConnected, "已就绪", "未开启")
                StatusLine("悬浮窗权限", overlayPermissionGranted, "已授权", "待授权")
                StatusLine("目标应用", targetAppInstalled, "已安装", "未检测到")

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!accessibilityEnabled) {
                        Button(
                            onClick = onOpenAccessibilitySettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("开启无障碍")
                        }
                    } else {
                        Button(
                            onClick = onLaunchAntigravity,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("启动 Antigravity")
                        }
                    }

                    if (!overlayPermissionGranted) {
                        OutlinedButton(
                            onClick = onOpenOverlaySettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("悬浮窗授权")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onOpenAccessibilitySettings,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("服务设置")
                        }
                    }
                }
            }
        }

        // Interactive Live Preview Stage
        LivePreviewStage(config = config)

        // Quick Switchboard
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "快捷开关",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                SwitchRow(
                    title = "总汉化遮罩",
                    subtitle = "在 Antigravity 内自动启用实时像素级覆盖",
                    checked = config.overlayEnabled,
                    onCheckedChange = onToggleOverlay
                )

                SwitchRow(
                    title = "莫奈悬浮球",
                    subtitle = "单击开关 · 长按透视英文 · 双击快捷面板",
                    checked = config.floatingBallEnabled,
                    onCheckedChange = onToggleFloatingBall
                )

                Text(
                    text = "默认语言包",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LanguagePackMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.languageMode == mode,
                            onClick = { onSelectLanguage(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StatusLine(label: String, ok: Boolean, okText: String, failText: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            text = if (ok) "● $okText" else "○ $failText",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

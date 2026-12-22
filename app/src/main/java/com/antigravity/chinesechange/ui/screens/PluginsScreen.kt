package com.antigravity.chinesechange.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.core.model.LauncherIconPreset
import com.antigravity.chinesechange.core.model.OverlaySkin
import com.antigravity.chinesechange.core.model.PresetProfile

@Composable
fun PluginsScreen(
    config: AppConfig,
    presets: List<PresetProfile>,
    onApplyPreset: (PresetProfile) -> Unit,
    onSelectSkin: (OverlaySkin) -> Unit,
    onChangeOpacity: (Float) -> Unit,
    onPickFont: () -> Unit,
    onClearFont: () -> Unit,
    onToggleEdgeGlow: (Boolean) -> Unit,
    onSelectEyeCare: (EyeCareMode) -> Unit,
    onChangeAliasName: (String) -> Unit,
    onSelectIconPreset: (LauncherIconPreset) -> Unit,
    onPickCustomIcon: () -> Unit,
    onClearCustomIcon: () -> Unit,
    onPinShortcut: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Overlay Skins & Typography
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "覆盖皮肤与字体",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                if (presets.isNotEmpty()) {
                    Text(
                        text = "内置莫奈美学预设",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = config.overlaySkin == preset.skin &&
                                    config.eyeCareMode == preset.eyeCareMode,
                                onClick = { onApplyPreset(preset) },
                                label = { Text(preset.name, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlaySkin.entries.forEach { skin ->
                        val selected = config.overlaySkin == skin
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .clickable { onSelectSkin(skin) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(skin.label, fontWeight = FontWeight.Medium)
                                Text(
                                    skin.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Text("已选", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Text(
                    text = "遮罩不透明度：${(config.overlayOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = config.overlayOpacity,
                    onValueChange = onChangeOpacity,
                    valueRange = 0.50f..1.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onPickFont, modifier = Modifier.weight(1f)) {
                        Text(config.customFontName ?: "导入自定义字体 (.ttf)")
                    }
                    if (config.customFontPath != null) {
                        OutlinedButton(onClick = onClearFont) {
                            Text("恢复默认")
                        }
                    }
                }
            }
        }

        // 2. Ambient Edge Glow & Eye-Care Filter
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "氛围流光与护眼滤镜",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                SwitchRow(
                    title = "智能体状态边缘呼吸流光",
                    subtitle = "优先级：等待审批 > 运行中 > 完成（保持3秒）",
                    checked = config.edgeGlowEnabled,
                    onCheckedChange = onToggleEdgeGlow
                )
                Text(
                    text = "护眼遮罩模式",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EyeCareMode.entries.forEach { mode ->
                        FilterChip(
                            selected = config.eyeCareMode == mode,
                            onClick = { onSelectEyeCare(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // 3. Launcher Icon & Alias Customization
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "桌面图标与快捷方式",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = config.launcherAliasName,
                    onValueChange = onChangeAliasName,
                    label = { Text("自定义桌面名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "莫奈图标预设（6 套）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val rows = LauncherIconPreset.entries.chunked(3)
                rows.forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = config.launcherIconPreset == preset &&
                                config.launcherCustomIconPath == null
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectIconPreset(preset) }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(preset.bgTopHex), Color(preset.bgBottomHex))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "A",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = Color(preset.glyphHex)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(preset.label, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onPickCustomIcon, modifier = Modifier.weight(1f)) {
                        Text(if (config.launcherCustomIconPath != null) "已选相册图片" else "从相册选图")
                    }
                    if (config.launcherCustomIconPath != null) {
                        OutlinedButton(onClick = onClearCustomIcon) {
                            Text("用预设")
                        }
                    }
                }

                Button(onClick = onPinShortcut, modifier = Modifier.fillMaxWidth()) {
                    Text("固定到桌面快捷方式")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

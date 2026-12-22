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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.PluginPackManifest
import com.antigravity.chinesechange.core.model.SniffedString

@Composable
fun PacksScreen(
    config: AppConfig,
    builtinZhCnCount: Int,
    builtinZhTwCount: Int,
    packs: List<PluginPackManifest>,
    sniffed: List<SniffedString>,
    onImportPack: () -> Unit,
    onTogglePack: (String, Boolean) -> Unit,
    onDeletePack: (String) -> Unit,
    onAddOverride: (String, String) -> Unit,
    onRemoveOverride: (String) -> Unit,
    onToggleSniffer: (Boolean) -> Unit,
    onExportSniffed: () -> Unit,
    onClearSniffed: () -> Unit
) {
    var srcInput by remember { mutableStateOf("") }
    var dstInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Built-in Dictionary Card
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "内置开源词库（MIT）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "简体中文：$builtinZhCnCount 条  ·  繁體中文：$builtinZhTwCount 条",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "内置离线词典，零联网。支持导入 .agpack.json 或扁平 JSON 词典覆盖。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onImportPack, modifier = Modifier.fillMaxWidth()) {
                    Text("导入词包 (.agpack.json / .json)")
                }
            }
        }

        // Imported Packs
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "已导入扩展词包（${packs.size}）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (packs.isEmpty()) {
                    Text(
                        text = "尚未导入任何自定义词包",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    packs.forEach { pack ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(pack.name, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${pack.entries.size} 条 · v${pack.version} · ${pack.author}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = pack.enabled,
                                onCheckedChange = { onTogglePack(pack.id, it) }
                            )
                            TextButton(onClick = { onDeletePack(pack.id) }) {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        // Manual Term Overrides
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "手动词条覆盖（最高优先级）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = srcInput,
                    onValueChange = { srcInput = it },
                    label = { Text("英文原文（如 Approve）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dstInput,
                    onValueChange = { dstInput = it },
                    label = { Text("自定义中文译文") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        if (srcInput.isNotBlank() && dstInput.isNotBlank()) {
                            onAddOverride(srcInput, dstInput)
                            srcInput = ""
                            dstInput = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存覆盖词条")
                }

                config.userOverrides.entries.forEach { (k, v) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$k → $v",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onRemoveOverride(k) }) {
                            Text("移除")
                        }
                    }
                }
            }
        }

        // New-String Sniffer
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "新词嗅探器",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                SwitchRow(
                    title = "收集未翻译的界面英文",
                    subtitle = "自动过滤代码、路径与数字，方便补全词库",
                    checked = config.snifferEnabled,
                    onCheckedChange = onToggleSniffer
                )
                Text(
                    text = "已捕获候选新词：${sniffed.size} 条",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportSniffed,
                        enabled = sniffed.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("导出 .agpack.json")
                    }
                    OutlinedButton(
                        onClick = onClearSniffed,
                        enabled = sniffed.isNotEmpty()
                    ) {
                        Text("清空")
                    }
                }
                sniffed.take(8).forEach { item ->
                    Text(
                        text = "• ${item.text} (×${item.count})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

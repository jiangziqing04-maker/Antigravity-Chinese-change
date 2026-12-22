package com.antigravity.chinesechange.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.chinesechange.core.model.AgentState
import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.core.model.OverlaySkin

@Composable
fun LivePreviewStage(
    config: AppConfig,
    modifier: Modifier = Modifier
) {
    var previewState by remember { mutableStateOf(AgentState.RUNNING) }
    var xray by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "edgeGlow")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glowColorTarget = when {
        !config.edgeGlowEnabled || previewState == AgentState.IDLE -> Color.Transparent
        previewState == AgentState.WAITING_APPROVAL -> Color(0xFFE89B2D)
        previewState == AgentState.RUNNING -> MaterialTheme.colorScheme.primary
        else -> Color(0xFF32A875)
    }
    val glowColor by animateColorAsState(glowColorTarget, label = "glowColor")
    val eyeTint = when (config.eyeCareMode) {
        EyeCareMode.ULTRA_DARK -> Color(0x66080A0C)
        EyeCareMode.WARM_PAPER -> Color(0x2EFFC676)
        EyeCareMode.NONE -> Color.Transparent
    }

    val isTw = config.languageMode == LanguagePackMode.ZH_TW
    val showZh = config.overlayEnabled && !xray

    fun pick(en: String, cn: String, tw: String): String = when {
        !showZh -> en
        isTw -> tw
        else -> cn
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "实时预览台",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (xray) "透视原版英文中" else config.overlaySkin.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val borderWidth = if (config.edgeGlowEnabled && previewState != AgentState.IDLE) 2.5.dp else 1.dp
            val activeBorderColor = if (config.edgeGlowEnabled && previewState != AgentState.IDLE) {
                glowColor.copy(alpha = pulse)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(borderWidth, activeBorderColor, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PreviewBadge(
                            text = pick("Workspaces", "工作区", "工作區"),
                            enSub = "Workspaces",
                            config = config,
                            showZh = showZh
                        )
                        PreviewBadge(
                            text = when (previewState) {
                                AgentState.WAITING_APPROVAL -> pick("Waiting for approval", "等待审批", "等待核准")
                                AgentState.RUNNING -> pick("Running...", "运行中…", "執行中…")
                                AgentState.COMPLETED -> pick("Completed", "已完成", "已完成")
                                AgentState.IDLE -> pick("Ready", "就绪", "就緒")
                            },
                            enSub = previewState.name,
                            config = config,
                            showZh = showZh,
                            highlight = true
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Protected Diff / Code block (physical immunity showcase)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF171E1B))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "diff --git a/Engine.kt",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = Color(0xFF9BB0A6)
                            )
                            Text(
                                text = "已免疫保护",
                                fontSize = 10.sp,
                                color = Color(0xFF7FD1AE)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "- val timeout = 3000",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFFF29B9B)
                        )
                        Text(
                            text = "+ val timeout = 3_000L",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color(0xFF8BE0B5)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreviewBadge(
                            text = pick("Approve", "批准", "核准"),
                            enSub = "Approve",
                            config = config,
                            showZh = showZh,
                            highlight = true
                        )
                        PreviewBadge(
                            text = pick("Reject", "驳回", "駁回"),
                            enSub = "Reject",
                            config = config,
                            showZh = showZh
                        )
                        PreviewBadge(
                            text = pick("3 files changed", "已更改 3 个文件", "已變更 3 個檔案"),
                            enSub = "3 files changed",
                            config = config,
                            showZh = showZh
                        )
                    }
                }

                // Eye-care veil overlay
                if (eyeTint != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(eyeTint)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    AgentState.IDLE to "空闲",
                    AgentState.RUNNING to "运行",
                    AgentState.WAITING_APPROVAL to "审批",
                    AgentState.COMPLETED to "完成"
                ).forEach { (state, label) ->
                    FilterChip(
                        selected = previewState == state,
                        onClick = { previewState = state },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                FilterChip(
                    selected = xray,
                    onClick = { xray = !xray },
                    label = { Text("透视", fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
private fun PreviewBadge(
    text: String,
    enSub: String,
    config: AppConfig,
    showZh: Boolean,
    highlight: Boolean = false
) {
    val bgColor = when {
        !showZh -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        config.overlaySkin == OverlaySkin.MONET_MIST -> {
            val base = if (highlight) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer
            base.copy(alpha = config.overlayOpacity)
        }
        config.overlaySkin == OverlaySkin.NATIVE_SEAMLESS -> {
            MaterialTheme.colorScheme.surface.copy(alpha = config.overlayOpacity)
        }
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = config.overlayOpacity)
    }

    val borderColor = when {
        !showZh || config.overlaySkin == OverlaySkin.NATIVE_SEAMLESS -> Color.Transparent
        config.overlaySkin == OverlaySkin.MONET_MIST -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            color = if (highlight && showZh) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface
        )
        if (showZh && config.overlaySkin == OverlaySkin.BILINGUAL_BADGE && text != enSub) {
            Text(
                text = enSub,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

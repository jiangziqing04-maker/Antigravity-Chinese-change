package com.antigravity.chinesechange.core.model

enum class LanguagePackMode(val label: String, val code: String) {
    ZH_CN("简体中文", "zh-CN"),
    ZH_TW("繁體中文", "zh-TW"),
    CUSTOM_ONLY("仅自定义词包", "custom")
}

enum class OverlaySkin(val label: String, val description: String) {
    MONET_MIST("莫奈晨雾", "动态壁纸磨砂胶囊，轻盈柔和"),
    NATIVE_SEAMLESS("原生无痕融合", "贴合背景色，无边框融入原生 UI"),
    BILINGUAL_BADGE("双语轻角标", "中文为主，保留轻量英文角标")
}

enum class EyeCareMode(val label: String) {
    NONE("关闭"),
    ULTRA_DARK("极夜超暗"),
    WARM_PAPER("暖纸护眼")
}

enum class AgentState(val label: String) {
    IDLE("空闲"),
    RUNNING("运行中"),
    WAITING_APPROVAL("等待审批"),
    COMPLETED("已完成")
}

enum class LauncherIconPreset(
    val id: String,
    val label: String,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val glyphHex: Long,
    val accentHex: Long
) {
    MORNING_MIST("morning_mist", "晨雾绿", 0xFFE3F2EB, 0xFFB8DAC9, 0xFF1F5141, 0xFF4C9A7F),
    SAGE_GLASS("sage_glass", "鼠尾草", 0xFFE8EFE7, 0xFFC8D7C5, 0xFF314A34, 0xFF6B9071),
    TWILIGHT_INDIGO("twilight_indigo", "暮蓝", 0xFFE6EAF8, 0xFFC0CBF0, 0xFF283A73, 0xFF5D76C2),
    WARM_TERRACOTTA("warm_terracotta", "暖陶", 0xFFF8EAE2, 0xFFEAC8B6, 0xFF7A3A24, 0xFFC56B4B),
    OBSIDIAN_SPARK("obsidian_spark", "曜石", 0xFF23282E, 0xFF13161A, 0xFFE9F2EE, 0xFF6FD0B2),
    LOTUS_ROSE("lotus_rose", "莲雾粉", 0xFFF8E7EE, 0xFFEAC3D3, 0xFF782C4C, 0xFFC45C88)
}

data class AppConfig(
    val overlayEnabled: Boolean = true,
    val languageMode: LanguagePackMode = LanguagePackMode.ZH_CN,
    val overlaySkin: OverlaySkin = OverlaySkin.MONET_MIST,
    val overlayOpacity: Float = 0.94f,
    val floatingBallEnabled: Boolean = true,
    val edgeGlowEnabled: Boolean = true,
    val eyeCareMode: EyeCareMode = EyeCareMode.NONE,
    val snifferEnabled: Boolean = false,
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val launcherAliasName: String = "Antigravity",
    val launcherIconPreset: LauncherIconPreset = LauncherIconPreset.MORNING_MIST,
    val launcherCustomIconPath: String? = null,
    val userOverrides: Map<String, String> = emptyMap()
)

data class PluginPackManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val author: String = "local",
    val description: String = "",
    val language: String = "zh-CN",
    val entries: Map<String, String> = emptyMap(),
    val presetSkin: OverlaySkin? = null,
    val enabled: Boolean = true
)

data class PresetProfile(
    val id: String,
    val name: String,
    val description: String,
    val skin: OverlaySkin,
    val overlayOpacity: Float,
    val edgeGlowEnabled: Boolean,
    val eyeCareMode: EyeCareMode
)

data class TranslationTarget(
    val originalText: String,
    val translatedText: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val textSizeSp: Float = 14f
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

data class SniffedString(
    val text: String,
    val firstSeenMs: Long,
    val count: Int = 1
)

data class ServiceRuntimeState(
    val serviceConnected: Boolean = false,
    val targetAppActive: Boolean = false,
    val overlayEnabled: Boolean = true,
    val xrayActive: Boolean = false,
    val agentState: AgentState = AgentState.IDLE,
    val activeTranslationsCount: Int = 0,
    val sniffedCount: Int = 0,
    val isScrolling: Boolean = false
)

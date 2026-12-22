package com.antigravity.chinesechange

import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.core.model.LauncherIconPreset
import com.antigravity.chinesechange.core.model.OverlaySkin
import com.antigravity.chinesechange.core.model.PluginPackManifest
import com.antigravity.chinesechange.core.store.PluginPackCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginPackCodecTest {

    @Test
    fun manifestPackRoundTripPreservesAllFields() {
        val original = PluginPackManifest(
            id = "custom_monet_01",
            name = "莫奈极简词包",
            version = "1.2.0",
            author = "community",
            description = "测试往返编解码",
            language = "zh-CN",
            entries = mapOf("Approve" to "放行", "Reject" to "拒绝"),
            presetSkin = OverlaySkin.BILINGUAL_BADGE,
            enabled = true
        )
        val encoded = PluginPackCodec.encodePack(original)
        val decoded = PluginPackCodec.decodePack(encoded).getOrThrow()
        assertEquals(original, decoded)
    }

    @Test
    fun flatDictionaryJsonAutoWrapsIntoManifest() {
        val flat = """{"Approve": "批准", "Workspaces": "工作区"}"""
        val decoded = PluginPackCodec.decodePack(flat, fallbackName = "我的词典").getOrThrow()
        assertEquals("我的词典", decoded.name)
        assertEquals(2, decoded.entries.size)
        assertEquals("批准", decoded.entries["Approve"])
        assertEquals("工作区", decoded.entries["Workspaces"])
        assertTrue(decoded.enabled)
    }

    @Test
    fun malformedJsonReturnsFailureGracefully() {
        assertTrue(PluginPackCodec.decodePack("").isFailure)
        assertTrue(PluginPackCodec.decodePack("{ invalid json").isFailure)
        assertTrue(PluginPackCodec.decodePack("{}").isFailure)
        assertTrue(PluginPackCodec.decodeConfig("not-json").isFailure)
    }

    @Test
    fun appConfigRoundTripPreservesSettingsAndOverrides() {
        val original = AppConfig(
            overlayEnabled = false,
            languageMode = LanguagePackMode.ZH_TW,
            overlaySkin = OverlaySkin.NATIVE_SEAMLESS,
            overlayOpacity = 0.88f,
            floatingBallEnabled = false,
            edgeGlowEnabled = true,
            eyeCareMode = EyeCareMode.WARM_PAPER,
            snifferEnabled = true,
            customFontPath = "/data/user/0/custom.ttf",
            customFontName = "MiSans.ttf",
            launcherAliasName = "反重力助手",
            launcherIconPreset = LauncherIconPreset.TWILIGHT_INDIGO,
            launcherCustomIconPath = null,
            userOverrides = mapOf("Approve" to "核准")
        )
        val json = PluginPackCodec.encodeConfig(original)
        val decoded = PluginPackCodec.decodeConfig(json).getOrThrow()
        assertEquals(original.overlayEnabled, decoded.overlayEnabled)
        assertEquals(original.languageMode, decoded.languageMode)
        assertEquals(original.overlaySkin, decoded.overlaySkin)
        assertEquals(original.overlayOpacity, decoded.overlayOpacity, 0.001f)
        assertEquals(original.floatingBallEnabled, decoded.floatingBallEnabled)
        assertEquals(original.edgeGlowEnabled, decoded.edgeGlowEnabled)
        assertEquals(original.eyeCareMode, decoded.eyeCareMode)
        assertEquals(original.snifferEnabled, decoded.snifferEnabled)
        assertEquals(original.customFontPath, decoded.customFontPath)
        assertEquals(original.customFontName, decoded.customFontName)
        assertEquals(original.launcherAliasName, decoded.launcherAliasName)
        assertEquals(original.launcherIconPreset, decoded.launcherIconPreset)
        assertEquals(original.userOverrides, decoded.userOverrides)
    }
}

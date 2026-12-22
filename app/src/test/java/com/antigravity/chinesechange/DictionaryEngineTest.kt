package com.antigravity.chinesechange

import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.plugins.l10n.DictionaryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryEngineTest {

    @Test
    fun exactAndNormalizedMatchingWorkForSimplifiedAndTraditional() {
        val cnEngine = DictionaryEngine(
            builtinMap = mapOf("New conversation" to "新建对话", "Loading..." to "加载中..."),
            languageMode = LanguagePackMode.ZH_CN
        )
        assertEquals("新建对话", cnEngine.translate("New conversation"))
        assertEquals("新建对话", cnEngine.translate("  new   CONVERSATION  "))
        assertEquals("加载中...", cnEngine.translate("Loading…"))

        val twEngine = DictionaryEngine(
            builtinMap = mapOf("Settings" to "設定"),
            languageMode = LanguagePackMode.ZH_TW
        )
        assertEquals("設定", twEngine.translate("settings"))
    }

    @Test
    fun priorityOverridesBeatCustomPacksAndBuiltin() {
        val engine = DictionaryEngine(
            builtinMap = mapOf("Approve" to "批准", "Reject" to "驳回", "Close" to "关闭"),
            customPackMaps = listOf(mapOf("Approve" to "同意执行", "Reject" to "拒绝")),
            userOverrides = mapOf("Approve" to "立即放行"),
            languageMode = LanguagePackMode.ZH_CN
        )
        assertEquals("立即放行", engine.translate("Approve"))
        assertEquals("拒绝", engine.translate("Reject"))
        assertEquals("关闭", engine.translate("Close"))
    }

    @Test
    fun dynamicCountAndRelativeTimeRulesTranslateProperly() {
        val cnEngine = DictionaryEngine(languageMode = LanguagePackMode.ZH_CN)
        assertEquals("已更改 3 个文件", cnEngine.translate("3 files changed"))
        assertEquals("5 分钟前", cnEngine.translate("5m ago"))
        assertEquals("2 小时前", cnEngine.translate("2 hours ago"))
        assertEquals("第 2 / 5 步", cnEngine.translate("Step 2 of 5"))
        assertEquals("42 行", cnEngine.translate("42 lines"))

        val twEngine = DictionaryEngine(languageMode = LanguagePackMode.ZH_TW)
        assertEquals("已變更 3 個檔案", twEngine.translate("3 files changed"))
        assertEquals("5 分鐘前", twEngine.translate("5m ago"))
    }

    @Test
    fun physicalImmunityProtectsCodeDiffPathsUrlsAndCommands() {
        val engine = DictionaryEngine(
            builtinMap = mapOf("diff --git a/App.kt" to "SHOULD_NOT_TRANSLATE")
        )
        assertTrue(engine.isImmuneText("diff --git a/App.kt b/App.kt"))
        assertTrue(engine.isImmuneText("@@ -12,4 +12,6 @@"))
        assertTrue(engine.isImmuneText("+ val count = compute()"))
        assertTrue(engine.isImmuneText("/home/user/project/Main.kt"))
        assertTrue(engine.isImmuneText("C:\\Users\\demo\\file.txt"))
        assertTrue(engine.isImmuneText("https://github.com/jiangziqing04-maker/Antigravity-Chinese-change"))
        assertTrue(engine.isImmuneText("git push origin main"))
        assertTrue(engine.isImmuneText("snake_case_identifier"))
        assertNull(engine.translate("diff --git a/App.kt"))
    }

    @Test
    fun alreadyCjkTextIsImmuneFromRetranslation() {
        val engine = DictionaryEngine(builtinMap = mapOf("新建对话" to "New"))
        assertTrue(engine.isImmuneText("新建对话"))
        assertTrue(engine.isImmuneText("已完成 3 个任务"))
        assertNull(engine.translate("新建对话"))
    }

    @Test
    fun snifferFilterAcceptsUiLabelsAndRejectsNoise() {
        val engine = DictionaryEngine(
            builtinMap = mapOf("Approve" to "批准")
        )
        assertTrue(engine.shouldSniff("Open preview pane"))
        assertFalse(engine.shouldSniff("Approve"))
        assertFalse(engine.shouldSniff("a"))
        assertFalse(engine.shouldSniff("12345"))
        assertFalse(engine.shouldSniff("/usr/local/bin/node"))
        assertFalse(engine.shouldSniff("已翻译词条"))
        assertFalse(engine.shouldSniff("val result = fetchData()"))
    }
}

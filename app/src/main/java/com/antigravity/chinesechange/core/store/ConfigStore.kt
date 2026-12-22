package com.antigravity.chinesechange.core.store

import android.content.Context
import android.net.Uri
import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.core.model.PluginPackManifest
import com.antigravity.chinesechange.core.model.PresetProfile
import com.antigravity.chinesechange.core.model.SniffedString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class ConfigStore private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val configFile = File(appContext.filesDir, "config.json")
    private val packsDir = File(appContext.filesDir, "packs").apply { mkdirs() }
    private val fontsDir = File(appContext.filesDir, "fonts").apply { mkdirs() }
    private val iconsDir = File(appContext.filesDir, "icons").apply { mkdirs() }
    private val sniffedFile = File(appContext.filesDir, "sniffed.json")

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    private val _packs = MutableStateFlow(loadPacks())
    val packs: StateFlow<List<PluginPackManifest>> = _packs.asStateFlow()

    private val _sniffed = MutableStateFlow(loadSniffed())
    val sniffed: StateFlow<List<SniffedString>> = _sniffed.asStateFlow()

    val builtinZhCn: Map<String, String> by lazy {
        loadAssetDictionary("packs/builtin_zh_cn.json")
    }

    val builtinZhTw: Map<String, String> by lazy {
        loadAssetDictionary("packs/builtin_zh_tw.json")
    }

    val builtinPresets: List<PresetProfile> by lazy {
        runCatching {
            val raw = appContext.assets.open("packs/builtin_presets.json")
                .bufferedReader().use { it.readText() }
            PluginPackCodec.decodePresets(raw)
        }.getOrDefault(emptyList())
    }

    fun updateConfig(transform: (AppConfig) -> AppConfig) {
        val next = transform(_config.value)
        _config.value = next
        runCatching {
            configFile.writeText(PluginPackCodec.encodeConfig(next), Charsets.UTF_8)
        }
    }

    fun applyPreset(preset: PresetProfile) {
        updateConfig {
            it.copy(
                overlaySkin = preset.skin,
                overlayOpacity = preset.overlayOpacity,
                edgeGlowEnabled = preset.edgeGlowEnabled,
                eyeCareMode = preset.eyeCareMode
            )
        }
    }

    fun activeBuiltinDictionary(mode: LanguagePackMode): Map<String, String> {
        return when (mode) {
            LanguagePackMode.ZH_CN -> builtinZhCn
            LanguagePackMode.ZH_TW -> builtinZhTw
            LanguagePackMode.CUSTOM_ONLY -> emptyMap()
        }
    }

    fun importPackFromJson(rawJson: String, fallbackName: String): Result<PluginPackManifest> {
        val decoded = PluginPackCodec.decodePack(rawJson, fallbackName)
        decoded.onSuccess { manifest ->
            val sanitizedId = manifest.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(packsDir, "$sanitizedId.agpack.json")
            file.writeText(PluginPackCodec.encodePack(manifest), Charsets.UTF_8)
            _packs.value = loadPacks()
        }
        return decoded
    }

    fun togglePack(packId: String, enabled: Boolean) {
        val current = _packs.value.find { it.id == packId } ?: return
        val updated = current.copy(enabled = enabled)
        val file = packFile(packId)
        runCatching {
            file.writeText(PluginPackCodec.encodePack(updated), Charsets.UTF_8)
        }
        _packs.value = loadPacks()
    }

    fun deletePack(packId: String) {
        runCatching {
            packFile(packId).delete()
        }
        _packs.value = loadPacks()
    }

    fun setUserOverride(source: String, target: String) {
        val key = source.trim()
        val value = target.trim()
        if (key.isEmpty() || value.isEmpty()) return
        updateConfig {
            it.copy(userOverrides = it.userOverrides + (key to value))
        }
    }

    fun removeUserOverride(source: String) {
        updateConfig {
            it.copy(userOverrides = it.userOverrides - source)
        }
    }

    fun importCustomFont(uri: Uri, displayName: String): Result<String> {
        return runCatching {
            val dest = File(fontsDir, "custom_font.ttf")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("无法读取字体文件")
            updateConfig {
                it.copy(customFontPath = dest.absolutePath, customFontName = displayName)
            }
            dest.absolutePath
        }
    }

    fun clearCustomFont() {
        runCatching {
            _config.value.customFontPath?.let { File(it).delete() }
        }
        updateConfig {
            it.copy(customFontPath = null, customFontName = null)
        }
    }

    fun importCustomIcon(uri: Uri): Result<String> {
        return runCatching {
            val dest = File(iconsDir, "custom_launcher_icon.png")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("无法读取图片文件")
            updateConfig {
                it.copy(launcherCustomIconPath = dest.absolutePath)
            }
            dest.absolutePath
        }
    }

    fun clearCustomIcon() {
        runCatching {
            _config.value.launcherCustomIconPath?.let { File(it).delete() }
        }
        updateConfig {
            it.copy(launcherCustomIconPath = null)
        }
    }

    fun recordSniffedStrings(candidates: Collection<String>, nowMs: Long = System.currentTimeMillis()) {
        if (candidates.isEmpty()) return
        val mutable = _sniffed.value.associateBy { it.text }.toMutableMap()
        var changed = false
        for (raw in candidates) {
            val text = raw.trim()
            if (text.isEmpty()) continue
            val existing = mutable[text]
            if (existing != null) {
                mutable[text] = existing.copy(count = existing.count + 1)
                changed = true
            } else if (mutable.size < 400) {
                mutable[text] = SniffedString(text = text, firstSeenMs = nowMs, count = 1)
                changed = true
            }
        }
        if (changed) {
            val list = mutable.values.sortedByDescending { it.count }
            _sniffed.value = list
            saveSniffed(list)
        }
    }

    fun clearSniffed() {
        _sniffed.value = emptyList()
        runCatching { sniffedFile.delete() }
    }

    fun exportSniffedAsPack(): String {
        val entries = linkedMapOf<String, String>()
        for (item in _sniffed.value) {
            entries[item.text] = item.text
        }
        val manifest = PluginPackManifest(
            id = "sniffed_${System.currentTimeMillis() / 1000}",
            name = "新词嗅探导出包",
            version = "1.0.0",
            author = "sniffer",
            description = "由 Antigravity Chinese change 新词嗅探器导出（共 ${entries.size} 条待翻译）",
            language = _config.value.languageMode.code,
            entries = entries,
            enabled = true
        )
        return PluginPackCodec.encodePack(manifest)
    }

    private fun packFile(packId: String): File {
        val sanitized = packId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(packsDir, "$sanitized.agpack.json")
    }

    private fun loadConfig(): AppConfig {
        if (!configFile.exists()) return AppConfig()
        return runCatching {
            PluginPackCodec.decodeConfig(configFile.readText(Charsets.UTF_8)).getOrThrow()
        }.getOrDefault(AppConfig())
    }

    private fun loadPacks(): List<PluginPackManifest> {
        val files = packsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files.sortedBy { it.name }.mapNotNull { file ->
            runCatching {
                PluginPackCodec.decodePack(
                    file.readText(Charsets.UTF_8),
                    file.nameWithoutExtension.removeSuffix(".agpack")
                ).getOrNull()
            }.getOrNull()
        }
    }

    private fun loadSniffed(): List<SniffedString> {
        if (!sniffedFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(sniffedFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text")
                    if (text.isNotBlank()) {
                        add(
                            SniffedString(
                                text = text,
                                firstSeenMs = obj.optLong("firstSeenMs", 0L),
                                count = obj.optInt("count", 1)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSniffed(items: List<SniffedString>) {
        runCatching {
            val arr = JSONArray()
            for (item in items) {
                arr.put(
                    JSONObject().apply {
                        put("text", item.text)
                        put("firstSeenMs", item.firstSeenMs)
                        put("count", item.count)
                    }
                )
            }
            sniffedFile.writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    private fun loadAssetDictionary(assetPath: String): Map<String, String> {
        return runCatching {
            val raw = appContext.assets.open(assetPath).bufferedReader().use { it.readText() }
            PluginPackCodec.decodeFlatDictionary(raw)
        }.getOrDefault(emptyMap())
    }

    companion object {
        @Volatile
        private var instance: ConfigStore? = null

        fun get(context: Context): ConfigStore {
            return instance ?: synchronized(this) {
                instance ?: ConfigStore(context).also { instance = it }
            }
        }
    }
}

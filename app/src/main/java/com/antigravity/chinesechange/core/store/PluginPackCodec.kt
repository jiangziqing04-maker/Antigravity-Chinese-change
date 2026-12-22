package com.antigravity.chinesechange.core.store

import com.antigravity.chinesechange.core.model.AppConfig
import com.antigravity.chinesechange.core.model.EyeCareMode
import com.antigravity.chinesechange.core.model.LanguagePackMode
import com.antigravity.chinesechange.core.model.LauncherIconPreset
import com.antigravity.chinesechange.core.model.OverlaySkin
import com.antigravity.chinesechange.core.model.PluginPackManifest
import com.antigravity.chinesechange.core.model.PresetProfile
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

object PluginPackCodec {

    private const val FORMAT_VERSION = 1

    fun encodePack(manifest: PluginPackManifest): String {
        val entriesObj = JSONObject()
        manifest.entries.toSortedMap().forEach { (k, v) ->
            entriesObj.put(k, v)
        }
        return JSONObject().apply {
            put("format", "agpack")
            put("formatVersion", FORMAT_VERSION)
            put("id", manifest.id)
            put("name", manifest.name)
            put("version", manifest.version)
            put("author", manifest.author)
            put("description", manifest.description)
            put("language", manifest.language)
            put("enabled", manifest.enabled)
            if (manifest.presetSkin != null) {
                put("presetSkin", manifest.presetSkin.name)
            }
            put("entries", entriesObj)
        }.toString(2)
    }

    fun decodePack(rawJson: String, fallbackName: String = "导入词包"): Result<PluginPackManifest> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("词包内容为空"))
        }
        return runCatching {
            val root = JSONObject(trimmed)
            val isManifest = root.has("entries") && root.opt("entries") is JSONObject
            if (isManifest) {
                val entriesJson = root.getJSONObject("entries")
                val entries = parseStringMap(entriesJson)
                val id = root.optString("id").ifBlank {
                    "pack_${abs(root.optString("name", fallbackName).hashCode())}"
                }
                val name = root.optString("name").ifBlank { fallbackName }
                val version = root.optString("version").ifBlank { "1.0.0" }
                val author = root.optString("author").ifBlank { "local" }
                val description = root.optString("description")
                val language = root.optString("language").ifBlank { "zh-CN" }
                val enabled = root.optBoolean("enabled", true)
                val skin = root.optString("presetSkin")
                    .takeIf { it.isNotBlank() }
                    ?.let { raw -> runCatching { OverlaySkin.valueOf(raw) }.getOrNull() }
                PluginPackManifest(
                    id = id,
                    name = name,
                    version = version,
                    author = author,
                    description = description,
                    language = language,
                    entries = entries,
                    presetSkin = skin,
                    enabled = enabled
                )
            } else {
                // Auto-detect flat JSON dictionary: { "English": "中文" }
                val entries = parseStringMap(root)
                if (entries.isEmpty()) {
                    throw IllegalArgumentException("JSON 中未包含有效的字符串词条映射")
                }
                PluginPackManifest(
                    id = "flat_${abs(fallbackName.hashCode())}_${entries.size}",
                    name = fallbackName,
                    version = "1.0.0",
                    author = "imported-json",
                    description = "由扁平 JSON 词典自动导入（共 ${entries.size} 条）",
                    language = "zh-CN",
                    entries = entries,
                    enabled = true
                )
            }
        }
    }

    fun encodeConfig(config: AppConfig): String {
        val overridesObj = JSONObject()
        config.userOverrides.toSortedMap().forEach { (k, v) ->
            overridesObj.put(k, v)
        }
        return JSONObject().apply {
            put("overlayEnabled", config.overlayEnabled)
            put("languageMode", config.languageMode.name)
            put("overlaySkin", config.overlaySkin.name)
            put("overlayOpacity", config.overlayOpacity.toDouble())
            put("floatingBallEnabled", config.floatingBallEnabled)
            put("edgeGlowEnabled", config.edgeGlowEnabled)
            put("eyeCareMode", config.eyeCareMode.name)
            put("snifferEnabled", config.snifferEnabled)
            put("customFontPath", config.customFontPath ?: JSONObject.NULL)
            put("customFontName", config.customFontName ?: JSONObject.NULL)
            put("launcherAliasName", config.launcherAliasName)
            put("launcherIconPreset", config.launcherIconPreset.name)
            put("launcherCustomIconPath", config.launcherCustomIconPath ?: JSONObject.NULL)
            put("userOverrides", overridesObj)
        }.toString(2)
    }

    fun decodeConfig(rawJson: String): Result<AppConfig> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("配置内容为空"))
        }
        return runCatching {
            val root = JSONObject(trimmed)
            val overrides = root.optJSONObject("userOverrides")?.let(::parseStringMap) ?: emptyMap()
            AppConfig(
                overlayEnabled = root.optBoolean("overlayEnabled", true),
                languageMode = enumOrDefault(root.optString("languageMode"), LanguagePackMode.ZH_CN),
                overlaySkin = enumOrDefault(root.optString("overlaySkin"), OverlaySkin.MONET_MIST),
                overlayOpacity = root.optDouble("overlayOpacity", 0.94).toFloat().coerceIn(0.45f, 1.0f),
                floatingBallEnabled = root.optBoolean("floatingBallEnabled", true),
                edgeGlowEnabled = root.optBoolean("edgeGlowEnabled", true),
                eyeCareMode = enumOrDefault(root.optString("eyeCareMode"), EyeCareMode.NONE),
                snifferEnabled = root.optBoolean("snifferEnabled", false),
                customFontPath = root.optNullableString("customFontPath"),
                customFontName = root.optNullableString("customFontName"),
                launcherAliasName = root.optString("launcherAliasName").ifBlank { "Antigravity" },
                launcherIconPreset = enumOrDefault(
                    root.optString("launcherIconPreset"),
                    LauncherIconPreset.MORNING_MIST
                ),
                launcherCustomIconPath = root.optNullableString("launcherCustomIconPath"),
                userOverrides = overrides
            )
        }
    }

    fun decodeFlatDictionary(rawJson: String): Map<String, String> {
        return runCatching {
            parseStringMap(JSONObject(rawJson))
        }.getOrDefault(emptyMap())
    }

    fun decodePresets(rawJson: String): List<PresetProfile> {
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        PresetProfile(
                            id = obj.optString("id", "preset_$i"),
                            name = obj.optString("name", "预设 ${i + 1}"),
                            description = obj.optString("description"),
                            skin = enumOrDefault(obj.optString("skin"), OverlaySkin.MONET_MIST),
                            overlayOpacity = obj.optDouble("overlayOpacity", 0.94).toFloat()
                                .coerceIn(0.45f, 1.0f),
                            edgeGlowEnabled = obj.optBoolean("edgeGlowEnabled", true),
                            eyeCareMode = enumOrDefault(obj.optString("eyeCareMode"), EyeCareMode.NONE)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun parseStringMap(obj: JSONObject): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            if (value is String && key.isNotBlank() && value.isNotBlank()) {
                result[key] = value
            }
        }
        return result
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T {
        if (raw.isBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}

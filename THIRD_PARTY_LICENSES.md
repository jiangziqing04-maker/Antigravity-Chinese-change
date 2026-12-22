# Third-Party Licenses & Attribution

## Built-in Chinese Localization Dictionaries

The built-in Simplified Chinese (`builtin_zh_cn.json`) and Traditional Chinese (`builtin_zh_tw.json`) dictionaries are aggregated, deduplicated, and cleaned by `scripts/build_dictionaries.mjs` from the following open-source repositories, together with mobile-specific Antigravity UI entries authored for this project:

1. **Antigravity-Chinese-Localization**
   - Repository: https://github.com/antigravity-cn-community/Antigravity-Chinese-Localization
   - License: MIT License
   - Source used: `src/dictionary.js`

2. **antigravity2-cn**
   - Repository: https://github.com/qqxpee/antigravity2-cn
   - License: MIT License
   - Sources used: `dicts/*.json` and `dicts_tw/*.json`

## Android & Jetpack Libraries

- **AndroidX Core / Lifecycle / Activity Compose** — Apache License 2.0
- **Jetpack Compose & Material 3** — Apache License 2.0
- **JUnit 4** (unit test scope only) — Eclipse Public License 1.0
- **org.json** (unit test scope only) — JSON License (not bundled into runtime APK)

All upstream attributions and copyright notices remain intact with their respective authors.

package com.antigravity.chinesechange.core.host

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.antigravity.chinesechange.core.model.AgentState
import com.antigravity.chinesechange.core.model.TranslationTarget
import com.antigravity.chinesechange.core.store.ConfigStore
import com.antigravity.chinesechange.plugins.ambient.AgentStateDetector
import com.antigravity.chinesechange.plugins.ambient.AmbientOverlayView
import com.antigravity.chinesechange.plugins.common.MonetPaletteProvider
import com.antigravity.chinesechange.plugins.l10n.DictionaryEngine
import com.antigravity.chinesechange.plugins.l10n.TranslationOverlayView
import com.antigravity.chinesechange.plugins.launcher.LauncherAliasManager

class AgAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var configStore: ConfigStore
    private lateinit var dictionaryEngine: DictionaryEngine
    private val agentDetector = AgentStateDetector()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var translationView: TranslationOverlayView? = null
    private var ambientView: AmbientOverlayView? = null
    private var floatingBall: FloatingBallController? = null

    private var overlaysAttached = false
    private var targetActive = false
    private var xrayActive = false
    private var isScrolling = false
    private var lastConfigSig = ""

    private val scrollResumeRunnable = Runnable {
        isScrolling = false
        ServiceBridge.updateState { it.copy(isScrolling = false) }
        if (targetActive && !xrayActive) {
            translationView?.animate()?.alpha(1f)?.setDuration(140L)?.start()
            scanCurrentWindow()
        }
    }

    private val scanRunnable = Runnable {
        if (targetActive) {
            scanCurrentWindow()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        configStore = ConfigStore.get(this)
        rebuildDictionary(force = true)
        ServiceBridge.onConfigChanged = {
            mainHandler.post {
                rebuildDictionary(force = true)
                applyStyles()
                if (targetActive) {
                    updateFloatingBallVisibility()
                    scanCurrentWindow()
                }
            }
        }
        ServiceBridge.updateState {
            it.copy(
                serviceConnected = true,
                overlayEnabled = configStore.config.value.overlayEnabled,
                sniffedCount = configStore.sniffed.value.size
            )
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::configStore.isInitialized || event == null) return

        val eventPkg = event.packageName?.toString()
        val rootPkg = rootInActiveWindow?.packageName?.toString()

        // Hard scope guard: ONLY activate inside com.google.android.apps.antigravity
        val insideTarget = rootPkg == TARGET_PACKAGE || (rootPkg == null && eventPkg == TARGET_PACKAGE)
        if (!insideTarget) {
            if (targetActive) {
                targetActive = false
                detachOverlays()
                agentDetector.reset()
                ServiceBridge.updateState {
                    it.copy(
                        targetAppActive = false,
                        agentState = AgentState.IDLE,
                        activeTranslationsCount = 0
                    )
                }
            }
            return
        }

        if (!targetActive) {
            targetActive = true
            ensureOverlaysAttached()
            updateFloatingBallVisibility()
            ServiceBridge.updateState { it.copy(targetAppActive = true) }
        }

        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                // Hide-while-scrolling, show-when-idle (动隐静现)
                if (!isScrolling) {
                    isScrolling = true
                    translationView?.alpha = 0f
                    ServiceBridge.updateState { it.copy(isScrolling = true) }
                }
                mainHandler.removeCallbacks(scrollResumeRunnable)
                mainHandler.postDelayed(scrollResumeRunnable, SCROLL_DEBOUNCE_MS)
            }
            else -> {
                if (!isScrolling) {
                    mainHandler.removeCallbacks(scanRunnable)
                    mainHandler.postDelayed(scanRunnable, SCAN_DEBOUNCE_MS)
                }
            }
        }
    }

    override fun onInterrupt() {
        detachOverlays()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        detachOverlays()
        ServiceBridge.onConfigChanged = null
        ServiceBridge.updateState {
            it.copy(
                serviceConnected = false,
                targetAppActive = false,
                agentState = AgentState.IDLE,
                activeTranslationsCount = 0
            )
        }
        super.onDestroy()
    }

    private fun ensureOverlaysAttached() {
        if (overlaysAttached) {
            applyStyles()
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        val tView = TranslationOverlayView(this)
        val aView = AmbientOverlayView(this)
        translationView = tView
        ambientView = aView

        runCatching {
            windowManager.addView(aView, params)
            windowManager.addView(tView, params)
            overlaysAttached = true
            applyStyles()
        }
    }

    private fun updateFloatingBallVisibility() {
        val cfg = configStore.config.value
        if (targetActive && cfg.floatingBallEnabled) {
            if (floatingBall == null) {
                floatingBall = FloatingBallController(
                    context = this,
                    windowManager = windowManager,
                    configStore = configStore,
                    onToggleOverlay = {
                        configStore.updateConfig { it.copy(overlayEnabled = !it.overlayEnabled) }
                        applyStyles()
                        if (configStore.config.value.overlayEnabled) {
                            scanCurrentWindow()
                        } else {
                            translationView?.submitTargets(emptyList())
                        }
                    },
                    onXrayChanged = { active ->
                        xrayActive = active
                        translationView?.visibility = if (active) View.INVISIBLE else View.VISIBLE
                        ServiceBridge.updateState { it.copy(xrayActive = active) }
                    }
                )
            }
            floatingBall?.show()
        } else {
            floatingBall?.hide()
        }
    }

    private fun detachOverlays() {
        floatingBall?.hide()
        if (overlaysAttached) {
            translationView?.let { runCatching { windowManager.removeView(it) } }
            ambientView?.let { runCatching { windowManager.removeView(it) } }
            overlaysAttached = false
        }
        translationView = null
        ambientView = null
    }

    private fun applyStyles() {
        val cfg = configStore.config.value
        val palette = MonetPaletteProvider.resolve(this)
        translationView?.updateStyle(cfg.overlaySkin, cfg.overlayOpacity, cfg.customFontPath, palette)
        translationView?.visibility = if (cfg.overlayEnabled && !xrayActive) View.VISIBLE else View.INVISIBLE
        ambientView?.updateState(
            agentState = ServiceBridge.state.value.agentState,
            edgeGlowEnabled = cfg.edgeGlowEnabled,
            eyeCareMode = cfg.eyeCareMode,
            palette = palette
        )
        floatingBall?.refreshBadge()
        ServiceBridge.updateState {
            it.copy(
                overlayEnabled = cfg.overlayEnabled,
                sniffedCount = configStore.sniffed.value.size
            )
        }
    }

    private fun rebuildDictionary(force: Boolean = false) {
        val cfg = configStore.config.value
        val packs = configStore.packs.value.filter { it.enabled }
        val sig = "${cfg.languageMode}|${cfg.userOverrides.hashCode()}|${packs.map { it.id to it.entries.size }}"
        if (!force && sig == lastConfigSig) return
        lastConfigSig = sig
        dictionaryEngine = DictionaryEngine(
            builtinMap = configStore.activeBuiltinDictionary(cfg.languageMode),
            customPackMaps = packs.map { it.entries },
            userOverrides = cfg.userOverrides,
            languageMode = cfg.languageMode
        )
    }

    private fun scanCurrentWindow() {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != TARGET_PACKAGE) return

        rebuildDictionary()
        val cfg = configStore.config.value
        val visibleTexts = ArrayList<String>(96)
        val targets = ArrayList<TranslationTarget>(64)
        val sniffCandidates = ArrayList<String>(16)
        val bounds = Rect()
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)

        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (!node.isVisibleToUser) continue

            val cls = node.className?.toString().orEmpty()
            val isEditable = node.isEditable || cls.contains("EditText", ignoreCase = true)
            val isCodeContainer = cls.contains("CodeView", ignoreCase = true) ||
                cls.contains("Editor", ignoreCase = true)

            val label = node.text?.toString()?.trim()
                ?: node.contentDescription?.toString()?.trim()

            if (!label.isNullOrEmpty() && !isEditable) {
                visibleTexts.add(label)
                if (cfg.overlayEnabled && !isCodeContainer) {
                    node.getBoundsInScreen(bounds)
                    if (!bounds.isEmpty && bounds.width() >= 18 && bounds.height() >= 16) {
                        val translated = dictionaryEngine.translate(label)
                        if (translated != null && translated != label) {
                            targets.add(
                                TranslationTarget(
                                    originalText = label,
                                    translatedText = translated,
                                    left = bounds.left,
                                    top = bounds.top,
                                    right = bounds.right,
                                    bottom = bounds.bottom
                                )
                            )
                        } else if (cfg.snifferEnabled && dictionaryEngine.shouldSniff(label)) {
                            sniffCandidates.add(label)
                        }
                    }
                }
            }

            if (depth < MAX_DEPTH && !isCodeContainer) {
                val count = node.childCount
                for (i in 0 until count) {
                    val child = node.getChild(i) ?: continue
                    queue.add(child to (depth + 1))
                }
            }
        }

        val state = agentDetector.detect(visibleTexts)
        val palette = MonetPaletteProvider.resolve(this)
        ambientView?.updateState(state, cfg.edgeGlowEnabled, cfg.eyeCareMode, palette)
        translationView?.submitTargets(if (cfg.overlayEnabled) targets else emptyList())

        if (sniffCandidates.isNotEmpty()) {
            configStore.recordSniffedStrings(sniffCandidates)
        }

        ServiceBridge.updateState {
            it.copy(
                agentState = state,
                activeTranslationsCount = if (cfg.overlayEnabled) targets.size else 0,
                sniffedCount = configStore.sniffed.value.size
            )
        }
    }

    companion object {
        const val TARGET_PACKAGE = LauncherAliasManager.TARGET_PACKAGE
        private const val MAX_NODES = 220
        private const val MAX_DEPTH = 24
        private const val SCROLL_DEBOUNCE_MS = 160L
        private const val SCAN_DEBOUNCE_MS = 90L
    }
}

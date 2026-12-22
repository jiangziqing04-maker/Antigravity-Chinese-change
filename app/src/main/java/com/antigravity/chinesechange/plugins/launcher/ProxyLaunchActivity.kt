package com.antigravity.chinesechange.plugins.launcher

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.antigravity.chinesechange.ui.MainActivity

class ProxyLaunchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launched = LauncherAliasManager.launchTargetApp(this)
        if (!launched) {
            Toast.makeText(
                this,
                "未检测到官方 Google Antigravity，已打开插件盒首页",
                Toast.LENGTH_SHORT
            ).show()
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
            )
        }
        finish()
        overridePendingTransition(0, 0)
    }
}

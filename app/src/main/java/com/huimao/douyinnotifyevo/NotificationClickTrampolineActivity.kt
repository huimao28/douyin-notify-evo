/*
 * SPDX-FileCopyrightText: 2026 huimao28 and Douyin Notify Evolution contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.huimao.douyinnotifyevo

import android.app.Activity
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import android.widget.Toast

/**
 * Foreground click trampoline for evolved Douyin / Douyin Lite notifications.
 * Sends the original PendingIntent with MODE_BACKGROUND_ACTIVITY_START_ALLOWED (API 34+),
 * and falls back to launching the matching Douyin package if a BroadcastReceiver PendingIntent
 * queued the destination without bringing Douyin to the foreground.
 */
class NotificationClickTrampolineActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var sent = false
    private var leftForeground = false
    private var fallbackTriggered = false
    private var targetPackage: String = DouyinSourceApp.PACKAGE_NAME

    private val forwardRunnable = Runnable {
        if (!sent && !isFinishing) {
            sent = true
            dispatchClick()
        }
    }

    private val fallbackLaunchRunnable = Runnable {
        if (!leftForeground && !fallbackTriggered && !isFinishing) {
            fallbackTriggered = true
            launchDouyinApp()
        }
    }

    private val finishSafetyRunnable = Runnable {
        if (!isFinishing) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        targetPackage = intent.getStringExtra(EXTRA_SOURCE_PACKAGE)
            ?.takeIf { DouyinSourceApp.fromPackage(it) != null }
            ?: DouyinSourceApp.PACKAGE_NAME
        val appLabel = DouyinSourceApp.fromPackage(targetPackage)?.displayName ?: DouyinSourceApp.DISPLAY_NAME
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        setContentView(
            TextView(this).apply {
                text = "正在打开$appLabel…"
                textSize = 16f
                gravity = Gravity.CENTER
                setBackgroundColor(if (isNight) Color.parseColor("#0B0B17") else Color.parseColor("#FFF8F9"))
                setTextColor(if (isNight) Color.parseColor("#F5E6EA") else Color.parseColor("#2A151B"))
            }
        )
        handler.postDelayed(finishSafetyRunnable, 2_500L)
    }

    override fun onResume() {
        super.onResume()
        if (!sent) handler.postDelayed(forwardRunnable, 60L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !sent) {
            handler.removeCallbacks(forwardRunnable)
            handler.post(forwardRunnable)
        } else if (!hasFocus && sent) {
            leftForeground = true
            handler.removeCallbacks(fallbackLaunchRunnable)
            handler.removeCallbacks(finishSafetyRunnable)
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        if (sent) {
            leftForeground = true
            handler.removeCallbacks(fallbackLaunchRunnable)
            handler.removeCallbacks(finishSafetyRunnable)
            finish()
        }
    }

    private fun dispatchClick() {
        val nid = intent.getIntExtra(EXTRA_NID, -1)
        val sourceUserId = intent.getIntExtra(EXTRA_SOURCE_USER_ID, -1)
        val routeToken = intent.getStringExtra(EXTRA_ROUTE_TOKEN)
        val currentUserId = CurrentUserScope.id()

        val conv = if (sourceUserId == currentUserId && nid != -1) {
            ConversationStore.get(nid, sourceUserId)?.takeIf {
                CurrentUserScope.accepts(it) && (routeToken == null || it.routeToken == routeToken)
            }
        } else {
            null
        }
        val pi = conv?.contentIntent ?: intent.pendingIntentExtra(EXTRA_FALLBACK_CONTENT_INTENT)

        if (conv != null) {
            targetPackage = conv.sourceApp.packageName
            ConversationStore.remove(conv.nid, conv.sourceUserId)
            DouyinListenerService.refreshSummaries(this)
        }

        if (pi == null) {
            Log.w(TAG, "No source contentIntent; falling back to Douyin launcher")
            fallbackTriggered = true
            launchDouyinApp()
            return
        }

        val sendResult = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                val options = ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                }
                pi.send(this, 0, null, null, null, null, options.toBundle())
            } else {
                pi.send()
            }
        }

        if (sendResult.isFailure) {
            Log.w(TAG, "Source PendingIntent send failed: ${sendResult.exceptionOrNull()?.javaClass?.simpleName}")
            fallbackTriggered = true
            launchDouyinApp()
            return
        }

        handler.postDelayed(fallbackLaunchRunnable, 350L)
    }

    private fun launchDouyinApp() {
        val launch = packageManager.getLaunchIntentForPackage(targetPackage)
            ?: packageManager.getLaunchIntentForPackage(DouyinSourceApp.DOUYIN.packageName)
            ?: packageManager.getLaunchIntentForPackage(DouyinSourceApp.DOUYIN_LITE.packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            runCatching { startActivity(launch) }.onFailure {
                Log.w(TAG, "Failed to launch Douyin: ${it.javaClass.simpleName}")
                Toast.makeText(this, "未能打开抖音", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "未找到抖音应用", Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    @Suppress("DEPRECATION")
    private fun Intent.pendingIntentExtra(name: String): PendingIntent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(name, PendingIntent::class.java)
        } else {
            getParcelableExtra(name)
        }

    override fun onDestroy() {
        handler.removeCallbacks(forwardRunnable)
        handler.removeCallbacks(fallbackLaunchRunnable)
        handler.removeCallbacks(finishSafetyRunnable)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "DNE.ClickTrampoline"
        const val EXTRA_NID = "extra_nid"
        const val EXTRA_SOURCE_USER_ID = "extra_source_user_id"
        const val EXTRA_ROUTE_TOKEN = "extra_route_token"
        const val EXTRA_SOURCE_PACKAGE = "extra_source_package"
        const val EXTRA_FALLBACK_CONTENT_INTENT = "extra_fallback_content_intent"
    }
}

package com.gujin.usbinstallautoconfirm

import android.app.Activity
import android.content.ComponentName
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val connectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { updateStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(dp(24) + bars.left, dp(24) + bars.top, dp(24) + bars.right, dp(24) + bars.bottom)
                insets
            }
        }
        fun text(value: String, size: Float = 16f) = TextView(this).apply {
            text = value
            textSize = size
            setPadding(0, dp(12), 0, dp(12))
            layout.addView(this)
        }
        text("USB 安装自动确认", 26f)
        status = text("")
        text("开启无障碍服务后，所有小米 USB 安装提示都会自动确认。开启一次即可，无需保持此页面打开。")
        layout.addView(Button(this).apply {
            text = "打开无障碍设置"
            setOnClickListener { openAccessibility() }
        })
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(connectionReceiver, IntentFilter(InstallService.ACTION_CONNECTION), RECEIVER_NOT_EXPORTED)
        updateStatus()
    }

    override fun onPause() {
        unregisterReceiver(connectionReceiver)
        super.onPause()
    }

    private fun updateStatus() {
        val component = ComponentName(this, InstallService::class.java)
        val authorized = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.split(':')?.any { ComponentName.unflattenFromString(it) == component } == true
        val state = when {
            !authorized -> "请开启无障碍服务"
            !InstallService.connected -> "等待系统连接服务"
            else -> "已开启，等待 USB 安装"
        }
        status.text = state
    }

    private fun openAccessibility() {
        val intent = Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS").putExtra(
            Intent.EXTRA_COMPONENT_NAME, ComponentName(this, InstallService::class.java).flattenToString()
        )
        if (runCatching { startActivity(intent) }.isFailure) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

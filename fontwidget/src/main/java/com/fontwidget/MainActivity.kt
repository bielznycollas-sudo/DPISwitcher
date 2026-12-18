package com.fontwidget

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import rikka.shizuku.Shizuku

/** Tela mínima: nível atual, estado do Shizuku e o botão para autorizar. */
class MainActivity : Activity() {

    private lateinit var tvLevel: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvFeedback: TextView
    private lateinit var btnAction: Button

    private val binderReceived = Shizuku.OnBinderReceivedListener { runOnUiThread { refresh() } }
    private val binderDead = Shizuku.OnBinderDeadListener { runOnUiThread { refresh() } }
    private val permissionResult =
        Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { refresh() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tvLevel = findViewById(R.id.level)
        tvStatus = findViewById(R.id.status)
        tvFeedback = findViewById(R.id.feedback)
        btnAction = findViewById(R.id.btn_action)
        btnAction.setOnClickListener { onAction() }

        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    private fun onAction() {
        when (ShizukuClient.status(this)) {
            ShizukuClient.Status.NEEDS_PERMISSION -> ShizukuClient.requestPermission()
            else -> ShizukuClient.launchIntent(this)?.let { startActivity(it) }
        }
    }

    private fun refresh() {
        val level = FontStore.currentLevel(this)
        tvLevel.text = getString(R.string.level_fmt, level, FontScale.MAX_LEVEL)

        val status = ShizukuClient.status(this)
        tvStatus.setText(
            when (status) {
                ShizukuClient.Status.READY -> R.string.shizuku_ready
                ShizukuClient.Status.NEEDS_PERMISSION -> R.string.shizuku_needs
                ShizukuClient.Status.PERMISSION_BLOCKED -> R.string.shizuku_blocked
                ShizukuClient.Status.NOT_RUNNING -> R.string.shizuku_stopped
                ShizukuClient.Status.NOT_INSTALLED -> R.string.shizuku_missing
            }
        )
        val installed = ShizukuClient.isInstalled(this)
        when {
            status == ShizukuClient.Status.NEEDS_PERMISSION -> {
                btnAction.setText(R.string.btn_authorize)
                btnAction.visibility = View.VISIBLE
            }
            status != ShizukuClient.Status.READY && installed -> {
                btnAction.setText(R.string.btn_open_shizuku)
                btnAction.visibility = View.VISIBLE
            }
            else -> btnAction.visibility = View.GONE
        }

        val fb = FontStore.recentFeedback(this)
        tvFeedback.text = fb.orEmpty()
        tvFeedback.visibility = if (fb == null) View.GONE else View.VISIBLE
    }
}

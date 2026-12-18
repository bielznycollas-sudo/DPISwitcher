package com.dpiswitcher

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var tvCurrent: TextView
    private lateinit var tvFeedback: TextView
    private lateinit var tvDensity: TextView
    private lateinit var btnLow: MaterialButton
    private lateinit var btnHigh: MaterialButton
    private lateinit var inputLayout: TextInputLayout
    private lateinit var input: TextInputEditText
    private lateinit var btnApply: MaterialButton
    private lateinit var btnRestore: MaterialButton
    private lateinit var ivShizuku: ImageView
    private lateinit var tvShizukuTitle: TextView
    private lateinit var tvShizukuDesc: TextView
    private lateinit var btnShizuku: MaterialButton

    private var shownDpi = -1
    private var busy = false

    private val binderReceived = Shizuku.OnBinderReceivedListener { runOnUiThread { refreshUi() } }
    private val binderDead = Shizuku.OnBinderDeadListener { runOnUiThread { refreshUi() } }
    private val permissionResult =
        Shizuku.OnRequestPermissionResultListener { _, _ -> runOnUiThread { refreshUi() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        tvCurrent = findViewById(R.id.current_dpi)
        tvFeedback = findViewById(R.id.feedback)
        tvDensity = findViewById(R.id.current_density)
        btnLow = findViewById(R.id.btn_low)
        btnHigh = findViewById(R.id.btn_high)
        inputLayout = findViewById(R.id.input_layout)
        input = findViewById(R.id.input_dpi)
        btnApply = findViewById(R.id.btn_apply)
        btnRestore = findViewById(R.id.btn_restore)
        ivShizuku = findViewById(R.id.shizuku_icon)
        tvShizukuTitle = findViewById(R.id.shizuku_title)
        tvShizukuDesc = findViewById(R.id.shizuku_desc)
        btnShizuku = findViewById(R.id.btn_shizuku)

        btnLow.text = DpiRules.PRESET_LOW.toString()
        btnHigh.text = DpiRules.PRESET_HIGH.toString()
        btnLow.setOnClickListener { runAction { DpiController.setSmallestWidth(applicationContext, DpiRules.PRESET_LOW) } }
        btnHigh.setOnClickListener { runAction { DpiController.setSmallestWidth(applicationContext, DpiRules.PRESET_HIGH) } }
        btnApply.setOnClickListener { applyCustom() }
        btnRestore.setOnClickListener { runAction { DpiController.restoreOriginal(applicationContext) } }
        btnShizuku.setOnClickListener { onShizukuButton() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyCustom()
                true
            } else false
        }

        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)

        animateEntrance()
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    override fun onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permissionResult)
        super.onDestroy()
    }

    // ---------------------------------------------------------------- ações

    private fun applyCustom() {
        val range = DpiRules.swRange(ScreenInfo.shortSidePx(this))
        val sw = DpiRules.parseSw(input.text?.toString(), ScreenInfo.shortSidePx(this))
        if (sw == null) {
            inputLayout.error = getString(R.string.err_invalid, range.first, range.last)
            return
        }
        inputLayout.error = null
        hideKeyboard()
        runAction { DpiController.setSmallestWidth(applicationContext, sw) }
    }

    /** Executa a alteração fora da thread principal; o resultado fica salvo em DpiStore e é exibido por refreshUi(). */
    private fun runAction(action: () -> DpiController.Result) {
        if (busy) return
        busy = true
        setControlsEnabled(false)
        Thread {
            action()
            runOnUiThread {
                // A troca de densidade recria a tela; a nova instância lê o feedback salvo.
                if (!isDestroyed) {
                    busy = false
                    setControlsEnabled(true)
                    refreshUi()
                }
            }
        }.start()
    }

    private fun onShizukuButton() {
        when (ShizukuClient.status(this)) {
            ShizukuClient.Status.NEEDS_PERMISSION -> ShizukuClient.requestPermission()
            else -> ShizukuClient.launchIntent(this)?.let { startActivity(it) }
        }
    }

    // ---------------------------------------------------------------- UI

    private fun setControlsEnabled(enabled: Boolean) {
        btnLow.isEnabled = enabled
        btnHigh.isEnabled = enabled
        btnApply.isEnabled = enabled
        btnRestore.isEnabled = enabled
        btnLow.alpha = if (enabled) 1f else 0.6f
        btnHigh.alpha = if (enabled) 1f else 0.6f
    }

    private fun refreshUi() {
        val density = DpiStore.currentDpi(this)
        val current = ScreenInfo.swForDensity(this, density)
        showCurrent(current)
        tvDensity.text = getString(R.string.density_fmt, density)
        styleQuickButton(btnLow, DpiRules.PRESET_LOW, current)
        styleQuickButton(btnHigh, DpiRules.PRESET_HIGH, current)
        btnRestore.text = getString(R.string.restore_fmt, ScreenInfo.swForDensity(this, DpiStore.original(this)))
        renderFeedback()
        renderShizuku()
    }

    private fun showCurrent(current: Int) {
        if (shownDpi != -1 && shownDpi != current) {
            tvCurrent.animate().alpha(0f).setDuration(120).withEndAction {
                tvCurrent.text = current.toString()
                tvCurrent.animate().alpha(1f).setDuration(200).start()
            }.start()
        } else {
            tvCurrent.text = current.toString()
        }
        shownDpi = current
    }

    private fun styleQuickButton(button: MaterialButton, dpi: Int, current: Int) {
        val active = DpiRules.matchesPreset(current, dpi)
        button.backgroundTintList = ColorStateList.valueOf(
            getColor(if (active) R.color.accent else R.color.graphite_light)
        )
        button.setTextColor(getColor(if (active) R.color.on_accent else R.color.text_primary))
        button.text = if (active) "✓ $dpi" else dpi.toString()
    }

    private fun renderFeedback() {
        val fb = DpiStore.recentFeedback(this)
        if (fb == null) {
            tvFeedback.visibility = View.GONE
            return
        }
        tvFeedback.text = fb.message
        tvFeedback.setTextColor(getColor(if (fb.ok) R.color.ok else R.color.error))
        tvFeedback.visibility = View.VISIBLE
    }

    private fun renderShizuku() {
        val status = ShizukuClient.status(this)
        val installed = ShizukuClient.isInstalled(this)
        val (icon, color) = when (status) {
            ShizukuClient.Status.READY -> R.drawable.ic_check_circle to R.color.ok
            ShizukuClient.Status.NEEDS_PERMISSION -> R.drawable.ic_error to R.color.warn
            else -> R.drawable.ic_error to R.color.error
        }
        ivShizuku.setImageResource(icon)
        ivShizuku.imageTintList = ColorStateList.valueOf(getColor(color))

        val (title, desc) = when (status) {
            ShizukuClient.Status.READY -> R.string.shizuku_ready_title to R.string.shizuku_ready_desc
            ShizukuClient.Status.NEEDS_PERMISSION -> R.string.shizuku_needs_title to R.string.shizuku_needs_desc
            ShizukuClient.Status.PERMISSION_BLOCKED -> R.string.shizuku_blocked_title to R.string.shizuku_blocked_desc
            ShizukuClient.Status.NOT_RUNNING -> R.string.shizuku_stopped_title to R.string.shizuku_stopped_desc
            ShizukuClient.Status.NOT_INSTALLED -> R.string.shizuku_missing_title to R.string.shizuku_missing_desc
        }
        tvShizukuTitle.setText(title)
        tvShizukuDesc.setText(desc)

        when {
            status == ShizukuClient.Status.NEEDS_PERMISSION -> {
                btnShizuku.setText(R.string.shizuku_btn_authorize)
                btnShizuku.visibility = View.VISIBLE
            }
            status != ShizukuClient.Status.READY && installed -> {
                btnShizuku.setText(R.string.shizuku_btn_open)
                btnShizuku.visibility = View.VISIBLE
            }
            else -> btnShizuku.visibility = View.GONE
        }
    }

    private fun animateEntrance() {
        val ids = intArrayOf(R.id.card_current, R.id.card_quick, R.id.card_custom, R.id.card_restore, R.id.card_shizuku)
        val shift = resources.displayMetrics.density * 20f
        ids.forEachIndexed { index, id ->
            val card = findViewById<View>(id)
            card.alpha = 0f
            card.translationY = shift
            card.animate().alpha(1f).translationY(0f)
                .setStartDelay(60L * index).setDuration(260).start()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(input.windowToken, 0)
    }
}

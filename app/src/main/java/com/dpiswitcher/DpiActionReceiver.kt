package com.dpiswitcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/** Recebe os toques nos botões do widget e aplica a DPI sem abrir o app. */
class DpiActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DpiWidgetProvider.ACTION_SET_DPI) return
        val sw = intent.getIntExtra(DpiWidgetProvider.EXTRA_DPI, -1)
        val app = context.applicationContext
        val pending = goAsync()

        Thread {
            try {
                val result = DpiController.setSmallestWidth(app, sw)
                if (result is DpiController.Result.Failure) {
                    val text = DpiController.message(app, result)
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(app, text, Toast.LENGTH_LONG).show()
                    }
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}

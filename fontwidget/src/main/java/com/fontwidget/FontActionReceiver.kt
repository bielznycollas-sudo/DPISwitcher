package com.fontwidget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/** Recebe os toques do widget e altera a fonte sem abrir o app. */
class FontActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FontWidgetProvider.ACTION_STEP) return
        val delta = intent.getIntExtra(FontWidgetProvider.EXTRA_DELTA, 0)
        if (delta == 0) return
        val app = context.applicationContext
        val pending = goAsync()

        Thread {
            try {
                val result = FontController.step(app, delta)
                val text = FontController.message(app, result)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(app, text, Toast.LENGTH_LONG).show()
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}

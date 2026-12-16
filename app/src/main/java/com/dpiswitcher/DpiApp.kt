package com.dpiswitcher

import android.app.Application

class DpiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Executa também quando o processo nasce por causa do widget.
        DpiStore.ensureOriginalSaved(this)
    }
}

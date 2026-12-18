package com.dpiswitcher

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display

object ScreenInfo {
    /** Menor lado da tela em pixels reais (não muda quando a densidade muda). */
    @Suppress("DEPRECATION")
    fun shortSidePx(context: Context): Int {
        val dm = context.applicationContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val metrics = DisplayMetrics()
        dm.getDisplay(Display.DEFAULT_DISPLAY).getRealMetrics(metrics)
        return minOf(metrics.widthPixels, metrics.heightPixels)
    }

    /** Largura mínima (dp) correspondente a uma densidade. */
    fun swForDensity(context: Context, density: Int): Int =
        DpiRules.swForDensity(shortSidePx(context), density)
}

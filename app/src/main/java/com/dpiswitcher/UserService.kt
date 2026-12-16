package com.dpiswitcher

import android.content.Context
import androidx.annotation.Keep
import kotlin.system.exitProcess

/**
 * Roda no processo privilegiado do Shizuku (shell ou root), não no processo do app.
 * É instanciado pelo Shizuku por reflexão.
 */
class UserService() : IUserService.Stub() {

    // Construtor com Context: usado pelas versões recentes do Shizuku.
    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : this()

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        return try {
            val process = ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            "$code\n$output"
        } catch (t: Throwable) {
            "-1\n${t.message ?: t.javaClass.simpleName}"
        }
    }
}

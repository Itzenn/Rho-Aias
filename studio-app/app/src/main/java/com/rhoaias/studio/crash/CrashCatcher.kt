package com.rhoaias.studio.crash

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

/**
 * Captura cualquier excepción no controlada, guarda el informe en disco
 * y abre CrashActivity (en su propio proceso) para mostrarlo en pantalla.
 */
object CrashCatcher {

    private const val FILE_NAME = "ultimo_crash.txt"

    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val report = buildReport(app, thread, error)
                reportFile(app).writeText(report)
                val intent = Intent(app, CrashActivity::class.java).apply {
                    putExtra(CrashActivity.EXTRA_REPORT, report)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                app.startActivity(intent)
            } catch (_: Throwable) {
                // Si falla el capturador, dejar que el sistema maneje el crash
                previous?.uncaughtException(thread, error)
                return@setDefaultUncaughtExceptionHandler
            }
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }

    fun reportFile(context: Context): File = File(context.filesDir, FILE_NAME)

    private fun buildReport(context: Context, thread: Thread, error: Throwable): String {
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        val pkg = context.packageName
        val version = try {
            val info = context.packageManager.getPackageInfo(pkg, 0)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            "${info.versionName} ($code)"
        } catch (_: Throwable) { "?" }
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        val root = generateSequence(error) { it.cause }.last()
        return buildString {
            appendLine("=== Rho-Aias Studio: informe de error ===")
            appendLine("Fecha: $date")
            appendLine("App: $pkg $version")
            appendLine("Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Hilo: ${thread.name}")
            appendLine("Causa raíz: ${root.javaClass.name}: ${root.message}")
            appendLine()
            append(sw.toString())
        }
    }
}

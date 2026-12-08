package com.rhoaias.webview.crash

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Process
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.rhoaias.webview.MainActivity

/**
 * Pantalla que muestra el motivo del crash, con botones para copiarlo,
 * compartirlo o reiniciar la app. Se construye en código, sin layouts ni
 * temas propios, para que funcione aunque los recursos de la app fallen.
 * Corre en el proceso ":crash" (ver AndroidManifest).
 */
class CrashActivity : Activity() {

    companion object { const val EXTRA_REPORT = "rhoaias_crash_report" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = intent.getStringExtra(EXTRA_REPORT)
            ?: CrashCatcher.reportFile(this).takeIf { it.exists() }?.readText()
            ?: "No se encontró el informe de error."

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
            setBackgroundColor(Color.parseColor("#1C1B1F"))
        }
        root.addView(TextView(this).apply {
            text = "La app se cerró por un error"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Copia este informe y compártelo para poder arreglarlo."
            setTextColor(Color.parseColor("#CAC4D0"))
            setPadding(0, pad / 2, 0, pad)
        })

        val reportView = TextView(this).apply {
            text = report
            typeface = Typeface.MONOSPACE
            textSize = 12f
            setTextColor(Color.parseColor("#E6E1E5"))
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#2B2930"))
            setPadding(pad / 2, pad / 2, pad / 2, pad / 2)
            addView(HorizontalScrollView(this@CrashActivity).apply { addView(reportView) })
        }
        root.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, pad, 0, 0)
        }
        buttons.addView(Button(this).apply {
            text = "Copiar"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Informe de error Rho-Aias", report))
                Toast.makeText(this@CrashActivity, "Informe copiado", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        buttons.addView(Button(this).apply {
            text = "Compartir"
            setOnClickListener {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                startActivity(Intent.createChooser(send, "Compartir informe"))
            }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        buttons.addView(Button(this).apply {
            text = "Reiniciar"
            setOnClickListener {
                startActivity(Intent(this@CrashActivity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                finish()
                Process.killProcess(Process.myPid())
            }
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        root.addView(buttons)

        setContentView(root)
    }
}

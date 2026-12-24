package com.guia.lineas
import android.app.Activity; import android.content.Intent; import android.net.Uri; import android.os.Bundle; import android.provider.Settings; import android.widget.Button; import android.widget.LinearLayout
class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 120, 60, 60) }
        val btn = Button(this).apply { text = "ACTIVAR GUIA FLOTANTE" }
        btn.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else { startService(Intent(this, OverlayService::class.java)); finish() }
        }
        l.addView(btn); setContentView(l)
    }
}

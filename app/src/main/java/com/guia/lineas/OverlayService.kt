package com.guia.lineas

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.os.Process
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import kotlin.math.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var guia: GuiaView
    private lateinit var bar: LinearLayout
    private lateinit var pGuia: WindowManager.LayoutParams
    private lateinit var pBar: WindowManager.LayoutParams
    private var lock = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        guia = GuiaView(this)
        val t = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE

        pGuia = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        wm.addView(guia, pGuia)

        bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(210, 20, 20, 20))
            setPadding(4, 4, 4, 4)
        }

        fun crearBoton(texto: String, colorFondo: Int? = null): Button {
            return Button(this).apply {
                text = texto
                textSize = 11f
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                setPadding(18, 10, 18, 10)
                if (colorFondo != null) {
                    setTextColor(Color.WHITE)
                    setBackgroundColor(colorFondo)
                }
            }
        }

        val bLock = crearBoton("FIJAR")
        val bModo = crearBoton("TIRO")
        val bRayos = crearBoton("+LIN")
        val bBola = crearBoton("+BOLA")
        val bClose = crearBoton("X", Color.rgb(200, 30, 30))

        bLock.setOnClickListener {
            lock = !lock
            bLock.text = if (lock) "MOVER" else "FIJAR"
            pGuia.flags = if (lock) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            wm.updateViewLayout(guia, pGuia)
            guia.invalidate()
        }

        bModo.setOnClickListener {
            guia.modoAbanico = !guia.modoAbanico
            bModo.text = if (guia.modoAbanico) "ABANICO" else "TIRO"
            guia.invalidate()
        }

        bRayos.setOnClickListener {
            guia.cantidadRayos = if (guia.cantidadRayos >= 48) 12 else guia.cantidadRayos + 12
            guia.invalidate()
        }

        bBola.setOnClickListener {
            guia.radioBola = if (guia.radioBola >= 28f) 10f else guia.radioBola + 2f
            guia.invalidate()
        }

        bClose.setOnClickListener {
            cerrarAppCompleta()
        }

        bar.addView(bLock)
        bar.addView(bModo)
        bar.addView(bRayos)
        bar.addView(bBola)
        bar.addView(bClose)

        pBar = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 20
        }
        wm.addView(bar, pBar)
Usa el código con precaución.

Parte 2 (Pégala inmediatamente debajo de la Parte 1):

kotlin
        bar.setOnTouchListener(object : View.OnTouchListener {
            var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = pBar.x; initY = pBar.y
                        touchX = e.rawX; touchY = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        pBar.x = initX + (e.rawX - touchX).toInt()
                        pBar.y = initY + (e.rawY - touchY).toInt()
                        wm.updateViewLayout(bar, pBar)
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun cerrarAppCompleta() {
        try {
            if (::guia.isInitialized) wm.removeView(guia)
            if (::bar.isInitialized) wm.removeView(bar)
        } catch (_: Exception) {
        }
        stopSelf()
        Process.killProcess(Process.myPid())
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            if (::guia.isInitialized && guia.windowToken != null) wm.removeView(guia)
            if (::bar.isInitialized && bar.windowToken != null) wm.removeView(bar)
        } catch (_: Exception) {
        }
    }

    inner class GuiaView(ctx: Context) : View(ctx) {
        var mesaIzq = 150f
        var mesaArr = 180f
        var mesaDer = 850f
        var mesaAba = 580f
        var bx = 450f
        var by = 380f
        var ox = 650f
        var oy = 320f
        var radioBola = 16f
        var cantidadRayos = 24
        var rebotesMax = 3
        var modoAbanico = false
        private var objetoArrastrado = ""

        private val colores = intArrayOf(
            Color.CYAN, Color.MAGENTA, Color.YELLOW, Color.GREEN,
            Color.rgb(255, 85, 0), Color.rgb(0, 170, 255),
            Color.rgb(255, 0, 120), Color.rgb(170, 255, 0)
        )

        private val paintMarco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.CYAN
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val paintEsquina = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.FILL
        }
        private val paintLinea = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        private val paintBola = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        private val paintCentro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        private val paintObjetivo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawRect(mesaIzq, mesaArr, mesaDer, mesaAba, paintMarco)

            if (!lock) {
                canvas.drawCircle(mesaIzq, mesaArr, 16f, paintEsquina)
                canvas.drawCircle(mesaDer, mesaAba, 16f, paintEsquina)
            }

            bx = bx.coerceIn(mesaIzq + radioBola, mesaDer - radioBola)
            by = by.coerceIn(mesaArr + radioBola, mesaAba - radioBola)
            ox = ox.coerceIn(mesaIzq + radioBola, mesaDer - radioBola)
            oy = oy.coerceIn(mesaArr + radioBola, mesaAba - radioBola)

            if (modoAbanico) {
                val paso = (2.0 * PI) / cantidadRayos
                for (i in 0 until cantidadRayos) {
                    paintLinea.color = colores[i % colores.size]
                    dibujarTrayectoria(canvas, bx, by, i * paso, rebotesMax)
                }
            } else {
                paintLinea.color = Color.WHITE
                canvas.drawLine(bx, by, ox, oy, paintLinea)
                val anguloTiro = atan2((oy - by).toDouble(), (ox - bx).toDouble())

                paintLinea.color = Color.GREEN
                dibujarTrayectoria(canvas, ox, oy, anguloTiro, rebotesMax)

                paintLinea.color = Color.YELLOW
                dibujarTrayectoria(canvas, ox, oy, anguloTiro + PI / 2.0, 1)
                dibujarTrayectoria(canvas, ox, oy, anguloTiro - PI / 2.0, 1)

                canvas.drawCircle(ox, oy, radioBola, paintObjetivo)
                canvas.drawCircle(ox, oy, 8f, paintEsquina)
            }

            canvas.drawCircle(bx, by, radioBola, paintBola)
            canvas.drawCircle(bx, by, 8f, paintCentro)
        }

        private fun dibujarTrayectoria(canvas: Canvas, startX: Float, startY: Float, angulo: Double, rebotes: Int) {
            val minX = mesaIzq + radioBola
            val maxX = mesaDer - radioBola
            val minY = mesaArr + radioBola
            val maxY = mesaAba - radioBola
            var x = startX
            var y = startY
            var dx = cos(angulo).toFloat()
            var dy = sin(angulo).toFloat()

            for (r in 0 until rebotes) {
                var tx = Float.POSITIVE_INFINITY
                var ty = Float.POSITIVE_INFINITY
                if (dx > 1e-5f) tx = (maxX - x) / dx else if (dx < -1e-5f) tx = (minX - x) / dx
                if (dy > 1e-5f) ty = (maxY - y) / dy else if (dy < -1e-5f) ty = (minY - y) / dy

                val nx: Float
                val ny: Float
                if (tx < ty) {
                    nx = x + dx * tx
                    ny = y + dy * tx
                    dx = -dx
                } else {
                    nx = x + dx * ty
                    ny = y + dy * ty
                    dy = -dy
                }

                canvas.drawLine(x, y, nx, ny, paintLinea)
                x = nx
                y = ny
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (lock) return false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (!modoAbanico && hypot(e.x - ox, e.y - oy) <= radioBola + 40f) {
                        objetoArrastrado = "objetivo"
                        return true
                    }
                    if (hypot(e.x - bx, e.y - by) <= radioBola + 40f) {
                        objetoArrastrado = "blanca"
                        return true
                    }
                    if (hypot(e.x - mesaIzq, e.y - mesaArr) <= 50f) {
                        objetoArrastrado = "esq_tl"
                        return true
                    }
                    if (hypot(e.x - mesaDer, e.y - mesaAba) <= 50f) {
                        objetoArrastrado = "esq_br"
                        return true
                    }
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    when (objetoArrastrado) {
                        "blanca" -> { bx = e.x; by = e.y }
                        "objetivo" -> { ox = e.x; oy = e.y }
                        "esq_tl" -> { mesaIzq = e.x.coerceAtMost(mesaDer - 150f); mesaArr = e.y.coerceAtMost(mesaAba - 100f) }
                        "esq_br" -> { mesaDer = e.x.coerceAtLeast(mesaIzq + 150f); mesaAba = e.y.coerceAtLeast(mesaArr + 100f) }
                    }
                    if (objetoArrastrado.isNotEmpty()) invalidate()
                    return objetoArrastrado.isNotEmpty()
                }
                MotionEvent.ACTION_UP -> {
                    objetoArrastrado = ""
                    return true
                }
            }
            return false
        }
    }
}

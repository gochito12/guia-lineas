package com.guia.lineas

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.*
import android.view.*
import android.widget.*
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
            760, 420, t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 160
        }
        wm.addView(guia, pGuia)

        bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(200, 20, 20, 20))
        }

        val bLock = Button(this).apply { text = "Fijar" }
        val bSize = Button(this).apply { text = "+Tam" }
        val bRayos = Button(this).apply { text = "+Lin" }
        val bClose = Button(this).apply { text = "X" }

        bLock.setOnClickListener {
            lock = !lock
            bLock.text = if (lock) "Mover" else "Fijar"
            pGuia.flags = if (lock) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            }
            wm.updateViewLayout(guia, pGuia)
        }

        bSize.setOnClickListener {
            pGuia.width = if (pGuia.width > 950) 650 else pGuia.width + 80
            pGuia.height = (pGuia.width * 0.55).toInt()
            wm.updateViewLayout(guia, pGuia)
        }

        bRayos.setOnClickListener {
            guia.cantidadRayos = if (guia.cantidadRayos >= 48) 12 else guia.cantidadRayos + 12
            guia.invalidate()
        }

        bClose.setOnClickListener {
            stopSelf()
        }

        bar.addView(bLock)
        bar.addView(bSize)
        bar.addView(bRayos)
        bar.addView(bClose)

        pBar = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 80
            y = 40
        }
        wm.addView(bar, pBar)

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

    override fun onDestroy() {
        super.onDestroy()
        if (::guia.isInitialized) wm.removeView(guia)
        if (::bar.isInitialized) wm.removeView(bar)
    }

    inner class GuiaView(ctx: Context) : View(ctx) {
        var bx = 380f
        var by = 210f
        var radioBola = 16f
        var cantidadRayos = 24
        var rebotesMax = 3
        private var arrastrando = false
        private var initWinX = 0
        private var initWinY = 0
        private var initTouchX = 0f
        private var initTouchY = 0f

        private val colores = intArrayOf(
            Color.CYAN, Color.MAGENTA, Color.YELLOW, Color.GREEN,
            Color.rgb(255, 85, 0), Color.rgb(0, 170, 255),
            Color.rgb(255, 0, 120), Color.rgb(170, 255, 0)
        )

        private val paintMarco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.CYAN
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        private val paintLinea = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }

        private val paintBola = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        private val paintCentro = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0 || h <= 0) return

            canvas.drawRect(2f, 2f, w - 2f, h - 2f, paintMarco)

            bx = bx.coerceIn(radioBola + 4f, w - radioBola - 4f)
            by = by.coerceIn(radioBola + 4f, h - radioBola - 4f)

            val paso = (2.0 * PI) / cantidadRayos
            for (i in 0 until cantidadRayos) {
                paintLinea.color = colores[i % colores.size]
                dibujarTrayectoria(canvas, bx, by, i * paso, w, h)
            }

            canvas.drawCircle(bx, by, radioBola, paintBola)
            canvas.drawCircle(bx, by, 9f, paintCentro)
        }

        private fun dibujarTrayectoria(canvas: Canvas, startX: Float, startY: Float, angulo: Double, w: Float, h: Float) {
            val minX = radioBola + 4f
            val maxX = w - radioBola - 4f
            val minY = radioBola + 4f
            val maxY = h - radioBola - 4f

            var x = startX
            var y = startY
            var dx = cos(angulo).toFloat()
            var dy = sin(angulo).toFloat()

            for (r in 0 until rebotesMax) {
                var tx = Float.POSITIVE_INFINITY
                var ty = Float.POSITIVE_INFINITY

                if (dx > 1e-5f) tx = (maxX - x) / dx
                else if (dx < -1e-5f) tx = (minX - x) / dx

                if (dy > 1e-5f) ty = (maxY - y) / dy
                else if (dy < -1e-5f) ty = (minY - y) / dy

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
                    val dist = hypot(e.x - bx, e.y - by)
                    if (dist <= radioBola + 45f) {
                        arrastrando = true
                    } else {
                        arrastrando = false
                        initWinX = pGuia.x
                        initWinY = pGuia.y
                        initTouchX = e.rawX
                        initTouchY = e.rawY
                    }
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (arrastrando) {
                        bx = e.x
                        by = e.y
                        invalidate()
                    } else {
                        pGuia.x = initWinX + (e.rawX - initTouchX).toInt()
                        pGuia.y = initWinY + (e.rawY - initTouchY).toInt()
                        wm.updateViewLayout(this, pGuia)
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    arrastrando = false
                    return true
                }
            }
            return super.onTouchEvent(e)
        }
    }
}

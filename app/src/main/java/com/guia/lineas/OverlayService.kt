package com.guia.lineas

import android.app.Service
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.IBinder
import android.view.*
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
        val dm = resources.displayMetrics
        val initW = (dm.widthPixels * 0.85).toInt()
        val initH = (dm.heightPixels * 0.65).toInt()

        guia = GuiaView(this, initW, initH)
        val t = if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        pGuia = WindowManager.LayoutParams(
            initW, initH, t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (dm.widthPixels - initW) / 2
            y = (dm.heightPixels - initH) / 2
        }
        wm.addView(guia, pGuia)

        bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.argb(230, 18, 18, 22))
            setPadding(14, 8, 14, 8)
        }

        val bLock = Button(this).apply { text = "Fijar"; textSize = 15f }
        val bMenos = Button(this).apply { text = "-Bola"; textSize = 15f }
        val bMas = Button(this).apply { text = "+Bola"; textSize = 15f }
        val bClose = Button(this).apply { text = "X"; textSize = 15f }

        bLock.setOnClickListener {
            lock = !lock
            bLock.text = if (lock) "Editar" else "Fijar"
            pGuia.flags = if (lock)
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            else
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            wm.updateViewLayout(guia, pGuia)
            guia.invalidate()
        }

        bMenos.setOnClickListener { guia.cambiarRadio(-4f) }
        bMas.setOnClickListener { guia.cambiarRadio(4f) }
        bClose.setOnClickListener { stopSelf() }

        bar.addView(bLock)
        bar.addView(bMenos)
        bar.addView(bMas)
        bar.addView(bClose)

        pBar = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            t,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40; y = 40
        }
        wm.addView(bar, pBar)
    }

    override fun onDestroy() {
        super.onDestroy()
        wm.removeView(guia)
        wm.removeView(bar)
    }

    inner class GuiaView(c: android.content.Context, w0: Int, h0: Int) : View(c) {
        private var r = 36f
        private var bx = w0 * 0.28f; private var by = h0 * 0.5f
        private var tx = w0 * 0.68f; private var ty = h0 * 0.5f
        private var mx = w0 * 0.68f; private var my = h0 * 0.5f
        private var drag: String? = null
        private var startRawX = 0f; private var startRawY = 0f
        private var startWinX = 0; private var startWinY = 0
        private var startW = 0; private var startH = 0

        private val pB = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 8f }
        private val pHandle = Paint().apply { color = Color.CYAN; style = Paint.Style.FILL; isAntiAlias = true }
        private val pTxt = Paint().apply { color = Color.BLACK; textSize = 26f; isFakeBoldText = true; isAntiAlias = true }
        private val pY = Paint().apply { color = Color.YELLOW; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true }
        private val pC = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 6f; isAntiAlias = true }
        private val pW = Paint().apply { color = Color.WHITE; isAntiAlias = true }
        private val pR = Paint().apply { color = Color.RED; isAntiAlias = true }

        fun cambiarRadio(delta: Float) {
            r = (r + delta).coerceIn(14f, 90f)
            invalidate()
        }

        override fun onDraw(cv: Canvas) {
            cv.drawRect(0f, 0f, width.toFloat(), height.toFloat(), pB)

            if (!lock) {
                // Tirador grande esquina inferior derecha para estirar (Zoom libre)
                cv.drawCircle(width.toFloat(), height.toFloat(), 55f, pHandle)
                // Pestaña grande arriba izquierda para arrastrar todo el marco
                cv.drawRect(0f, 0f, 170f, 65f, pHandle)
                cv.drawText("MOVER", 26f, 42f, pTxt)
            }

            val a = atan2(my - by, mx - bx)
            val (pb, hit) = reb(bx, by, cos(a), sin(a), true)
            for (i in 0 until pb.size - 1) {
                cv.drawLine(pb[i].x, pb[i].y, pb[i + 1].x, pb[i + 1].y, pY)
            }
            if (hit != null) {
                val (pt, _) = reb(tx, ty, hit.x, hit.y, false)
                for (i in 0 until pt.size - 1) {
                    cv.drawLine(pt[i].x, pt[i].y, pt[i + 1].x, pt[i + 1].y, pC)
                }
            }
            cv.drawCircle(tx, ty, r, pR)
            cv.drawCircle(bx, by, r, pW)
            cv.drawCircle(mx, my, 22f, pY)
        }

        private fun reb(x0: Float, y0: Float, dx0: Float, dy0: Float, chk: Boolean): Pair<List<PointF>, PointF?> {
            var x = x0; var y = y0; var dx = dx0; var dy = dy0
            val pts = mutableListOf(PointF(x, y))
            var hit: PointF? = null
            for (i in 0 until 1800) {
                x += dx; y += dy
                if (x - r <= 0f) { x = r; dx = -dx; pts.add(PointF(x, y)) }
                else if (x + r >= width) { x = width - r; dx = -dx; pts.add(PointF(x, y)) }
                if (y - r <= 0f) { y = r; dy = -dy; pts.add(PointF(x, y)) }
                else if (y + r >= height) { y = height - r; dy = -dy; pts.add(PointF(x, y)) }
                if (chk) {
                    val d = hypot(x - tx, y - ty)
                    if (d <= 2 * r) {
                        pts.add(PointF(x, y))
                        if (d > 0f) hit = PointF((tx - x) / d, (ty - y) / d)
                        break
                    }
                }
            }
            if (hit == null) pts.add(PointF(x, y))
            return Pair(pts, hit)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRawX = e.rawX; startRawY = e.rawY
                    startWinX = pGuia.x; startWinY = pGuia.y
                    startW = pGuia.width; startH = pGuia.height

                    drag = when {
                        hypot(e.x - width, e.y - height) <= 95f -> "resize"
                        e.x <= 185f && e.y <= 80f -> "move_win"
                        hypot(e.x - bx, e.y - by) <= r + 35f -> "b"
                        hypot(e.x - tx, e.y - ty) <= r + 35f -> "t"
                        else -> { mx = e.x; my = e.y; invalidate(); "m" }
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - startRawX
                    val dy = e.rawY - startRawY
                    when (drag) {
                        "resize" -> {
                            pGuia.width = (startW + dx.toInt()).coerceIn(250, 3000)
                            pGuia.height = (startH + dy.toInt()).coerceIn(180, 2500)
                            wm.updateViewLayout(this, pGuia)
                        }
                        "move_win" -> {
                            pGuia.x = startWinX + dx.toInt()
                            pGuia.y = startWinY + dy.toInt()
                            wm.updateViewLayout(this, pGuia)
                        }
                        "b" -> { bx = e.x.coerceIn(r, width - r); by = e.y.coerceIn(r, height - r); invalidate() }
                        "t" -> { tx = e.x.coerceIn(r, width - r); ty = e.y.coerceIn(r, height - r); invalidate() }
                        "m" -> { mx = e.x; my = e.y; invalidate() }
                    }
                }
                MotionEvent.ACTION_UP -> drag = null
            }
            return true
        }
    }
}

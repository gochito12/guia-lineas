package com.guia.lineas
import android.app.Service; import android.content.Intent; import android.graphics.*; import android.os.*; import android.view.*; import android.widget.*; import kotlin.math.*
class OverlayService : Service() {
    private lateinit var wm: WindowManager; private lateinit var guia: GuiaView; private lateinit var bar: LinearLayout; private lateinit var pGuia: WindowManager.LayoutParams; private lateinit var pBar: WindowManager.LayoutParams; private var lock = false
    override fun onBind(i: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate(); wm = getSystemService(WINDOW_SERVICE) as WindowManager; guia = GuiaView(this)
        val t = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        pGuia = WindowManager.LayoutParams(760, 420, t, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 80; y = 160 }
        wm.addView(guia, pGuia)
        bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(Color.argb(200, 20, 20, 20)) }
        val bLock = Button(this).apply { text = "Fijar" }
        val bSize = Button(this).apply { text = "+Tam" }
        val bClose = Button(this).apply { text = "X" }
        bLock.setOnClickListener { lock = !lock; bLock.text = if (lock) "Mover" else "Fijar"; pGuia.flags = if (lock) WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE; wm.updateViewLayout(guia, pGuia) }
        bSize.setOnClickListener { pGuia.width = if (pGuia.width > 950) 650 else pGuia.width + 80; pGuia.height = (pGuia.width * 0.55).toInt(); wm.updateViewLayout(guia, pGuia) }
        bClose.setOnClickListener { stopSelf() }
        bar.addView(bLock); bar.addView(bSize); bar.addView(bClose)
        pBar = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, t, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = 80; y = 70 }
        wm.addView(bar, pBar)
    }
    override fun onDestroy() { super.onDestroy(); wm.removeView(guia); wm.removeView(bar) }
    inner class GuiaView(c: android.content.Context) : View(c) {
        private var r = 22f; private var bx = 200f; private var by = 210f; private var tx = 500f; private var ty = 210f; private var mx = 500f; private var my = 210f; private var drag: String? = null
        private val pB = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 5f }
        private val pY = Paint().apply { color = Color.YELLOW; style = Paint.Style.STROKE; strokeWidth = 4f; isAntiAlias = true }
        private val pC = Paint().apply { color = Color.CYAN; style = Paint.Style.STROKE; strokeWidth = 4f; isAntiAlias = true }
        private val pW = Paint().apply { color = Color.WHITE; isAntiAlias = true }; private val pR = Paint().apply { color = Color.RED; isAntiAlias = true }
        override fun onDraw(cv: Canvas) {
            cv.drawRect(0f, 0f, width.toFloat(), height.toFloat(), pB)
            val a = atan2(my - by, mx - bx); val (pb, hit) = reb(bx, by, cos(a), sin(a), true)
            for (i in 0 until pb.size - 1) cv.drawLine(pb[i].x, pb[i].y, pb[i+1].x, pb[i+1].y, pY)
            if (hit != null) { val (pt, _) = reb(tx, ty, hit.x, hit.y, false); for (i in 0 until pt.size - 1) cv.drawLine(pt[i].x, pt[i].y, pt[i+1].x, pt[i+1].y, pC) }
            cv.drawCircle(tx, ty, r, pR); cv.drawCircle(bx, by, r, pW); cv.drawCircle(mx, my, 14f, pY)
        }
        private fun reb(x0: Float, y0: Float, dx0: Float, dy0: Float, chk: Boolean): Pair<List<PointF>, PointF?> {
            var x = x0; var y = y0; var dx = dx0; var dy = dy0; val pts = mutableListOf(PointF(x, y)); var hit: PointF? = null
            for (i in 0 until 1400) {
                x += dx; y += dy
                if (x - r <= 0f) { x = r; dx = -dx; pts.add(PointF(x, y)) } else if (x + r >= width) { x = width - r; dx = -dx; pts.add(PointF(x, y)) }
                if (y - r <= 0f) { y = r; dy = -dy; pts.add(PointF(x, y)) } else if (y + r >= height) { y = height - r; dy = -dy; pts.add(PointF(x, y)) }
                if (chk) { val d = hypot(x - tx, y - ty); if (d <= 2 * r) { pts.add(PointF(x, y)); if (d > 0f) hit = PointF((tx - x) / d, (ty - y) / d); break } }
            }
            if (hit == null) pts.add(PointF(x, y)); return Pair(pts, hit)
        }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> drag = when { hypot(e.x - bx, e.y - by) <= r + 25 -> "b"; hypot(e.x - tx, e.y - ty) <= r + 25 -> "t"; else -> { mx = e.x; my = e.y; invalidate(); "m" } }
                MotionEvent.ACTION_MOVE -> { when (drag) { "b" -> { bx = e.x; by = e.y }; "t" -> { tx = e.x; ty = e.y }; "m" -> { mx = e.x; my = e.y } }; invalidate() }
                MotionEvent.ACTION_UP -> drag = null
            }; return true
        }
    }
}

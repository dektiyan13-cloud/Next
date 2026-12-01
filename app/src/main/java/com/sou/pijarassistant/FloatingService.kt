package com.sou.pijarassistant

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

/**
 * Orb mengambang yang bisa digeser. Ketuk sekali untuk membuka Pijar Assistant.
 * Tidak memakai foreground service: overlay tidak membutuhkannya, dan pada
 * Android 14+ (targetSdk 35) startForeground tanpa tipe layanan membuat aplikasi crash.
 */
class FloatingService : Service() {
    private var windowManager: WindowManager? = null
    private var orb: TextView? = null

    override fun onCreate() {
        super.onCreate()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val density = resources.displayMetrics.density
        val sizePx = (56 * density).toInt()
        val tapSlop = 8 * density

        val view = TextView(this).apply {
            text = "P"; textSize = 22f; gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF1677D2.toInt())
                setStroke((3 * density).toInt(), 0xFF43B7FF.toInt())
            }
            contentDescription = "Buka Pijar Assistant"
        }

        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(sizePx, sizePx, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START; x = (16 * density).toInt(); y = (160 * density).toInt()
        }

        var startX = 0; var startY = 0; var touchX = 0f; var touchY = 0f; var moved = false
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y; touchX = event.rawX; touchY = event.rawY; moved = false; true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX; val dy = event.rawY - touchY
                    if (abs(dx) > tapSlop || abs(dy) > tapSlop) moved = true
                    val maxX = (resources.displayMetrics.widthPixels - sizePx).coerceAtLeast(0)
                    val maxY = (resources.displayMetrics.heightPixels - sizePx).coerceAtLeast(0)
                    params.x = (startX + dx).toInt().coerceIn(0, maxX)
                    params.y = (startY + dy).toInt().coerceIn(0, maxY)
                    runCatching { wm.updateViewLayout(v, params) }; true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) openApp()
                    true
                }
                else -> false
            }
        }
        runCatching { wm.addView(view, params); orb = view }.onFailure { stopSelf() }
    }

    private fun openApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        startActivity(launch)
    }

    override fun onDestroy() {
        orb?.let { if (it.isAttachedToWindow) runCatching { windowManager?.removeView(it) } }
        orb = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

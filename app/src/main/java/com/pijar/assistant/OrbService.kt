package com.pijar.assistant

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast

class OrbService : Service() {
    private lateinit var wm: WindowManager
    private var view: View?=null
    override fun onBind(intent:Intent?)=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int { if(view==null) showOrb(); return START_NOT_STICKY }
    private fun showOrb() {
        wm=getSystemService(WINDOW_SERVICE) as WindowManager
        val root=FrameLayout(this)
        val orb=TextView(this).apply { text="✦"; textSize=27f; gravity=Gravity.CENTER; setTextColor(-1); background=GradientDrawable().apply { shape=GradientDrawable.OVAL; setColor(0xFF0A7AFF.toInt()); setStroke(4,0xFFFFA62B.toInt()) }; elevation=14f }
        root.addView(orb,FrameLayout.LayoutParams(60,60))
        val close=TextView(this).apply { text="×"; textSize=18f; gravity=Gravity.CENTER; setTextColor(-1); background=GradientDrawable().apply { shape=GradientDrawable.OVAL; setColor(0xFF26384F.toInt()) }; setOnClickListener { stopSelf() } }
        root.addView(close,FrameLayout.LayoutParams(24,24,Gravity.TOP or Gravity.END))
        val type=WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val lp=WindowManager.LayoutParams(68,68,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START; x=24; y=220 }
        var downX=0f; var downY=0f; var originX=0; var originY=0; var moved=false
        root.setOnTouchListener { _,e -> when(e.action) {
            MotionEvent.ACTION_DOWN -> { downX=e.rawX; downY=e.rawY; originX=lp.x; originY=lp.y; moved=false; true }
            MotionEvent.ACTION_MOVE -> { val dx=e.rawX-downX; val dy=e.rawY-downY; if(kotlin.math.abs(dx)>7 || kotlin.math.abs(dy)>7) moved=true; lp.x=(originX+dx).toInt().coerceIn(0,(resources.displayMetrics.widthPixels-68).coerceAtLeast(0)); lp.y=(originY+dy).toInt().coerceIn(0,(resources.displayMetrics.heightPixels-68).coerceAtLeast(0)); try{wm.updateViewLayout(root,lp)}catch(_:Exception){}; true }
            MotionEvent.ACTION_UP -> { if(!moved) { val i=Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP); startActivity(i) }; true }
            else -> true
        } }
        try { wm.addView(root,lp); view=root } catch(e:Exception) { Toast.makeText(this,"Orb gagal ditampilkan: ${e.localizedMessage}",Toast.LENGTH_LONG).show(); stopSelf() }
    }
    override fun onDestroy() { view?.let { try{wm.removeView(it)}catch(_:Exception){} }; view=null; super.onDestroy() }
}

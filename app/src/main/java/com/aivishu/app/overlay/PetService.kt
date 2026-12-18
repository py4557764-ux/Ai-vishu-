package com.aivishu.app.overlay
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.TextView
import android.graphics.drawable.GradientDrawable
import com.aivishu.app.MainActivity
import kotlin.math.abs

class PetService : Service() {
 private var pet: TextView? = null
 private lateinit var wm: WindowManager
 override fun onBind(intent: Intent?): IBinder? = null
 override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
 val nm = getSystemService(NotificationManager::class.java)
 nm.createNotificationChannel(NotificationChannel("pet","Floating pet",NotificationManager.IMPORTANCE_LOW))
 val open = PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
 startForeground(1,Notification.Builder(this,"pet").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("AI Vishu").setContentText("Floating pet active").setContentIntent(open).build())
 if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
 if (pet != null) return START_NOT_STICKY
 wm = getSystemService(WINDOW_SERVICE) as WindowManager
 val size = (72 * resources.displayMetrics.density).toInt()
 val p = WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START; x=30; y=180 }
 val v = TextView(this).apply { text="🤖"; textSize=32f; gravity=Gravity.CENTER; background=GradientDrawable().apply { setColor(0xDD18354A.toInt()); cornerRadius=size/2f } }
 var sx=0f; var sy=0f; var ox=0; var oy=0
 v.setOnTouchListener { _, e ->
 when(e.actionMasked) {
 MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; true }
 MotionEvent.ACTION_MOVE -> { p.x=ox+(e.rawX-sx).toInt(); p.y=oy+(e.rawY-sy).toInt(); wm.updateViewLayout(v,p); true }
 MotionEvent.ACTION_UP -> { if(abs(e.rawX-sx)<12 && abs(e.rawY-sy)<12) { v.text="😊"; v.postDelayed({v.text="🤖"},900) }; true }
 else -> true
 }
 }
 try { wm.addView(v,p); pet=v } catch(e: Exception) { stopSelf() }
 return START_NOT_STICKY
 }
 override fun onDestroy() { pet?.let { runCatching { wm.removeView(it) } }; pet=null; super.onDestroy() }
}

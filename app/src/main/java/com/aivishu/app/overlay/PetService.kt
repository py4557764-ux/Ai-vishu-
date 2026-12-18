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
import com.aivishu.app.pet.*

class PetService : Service() {
 private var registered=false
 private val ui=android.os.Handler(android.os.Looper.getMainLooper())
 private var speech:android.speech.tts.TextToSpeech?=null
 private var greetingVoiceReady=false
 private var lastGreetingAt:Long?=null
 private var pendingHi:Runnable?=null
 private val events=object:android.content.BroadcastReceiver(){
  override fun onReceive(context:android.content.Context?,intent:Intent?){
   val v=pet ?: return
   val prefs=PetPreferences(this@PetService)
   when(intent?.action){
    Intent.ACTION_SCREEN_ON -> greet(prefs)
    Intent.ACTION_SCREEN_OFF -> {
     pendingHi?.let(ui::removeCallbacks)
     pendingHi=null
     speech?.stop()
    }
    Intent.ACTION_USER_PRESENT, "com.aivishu.app.PET_NOTIFICATION" -> {
     val unlocked=intent.action==Intent.ACTION_USER_PRESENT
     v.text=if(unlocked) "👋" else "💬"
     // An unlock after a screen-on greeting must not play a second beep.
     if(!unlocked && prefs.sound) sounds.tap(prefs.kind)
     v.postDelayed({v.text=prefs.kind.face},1200)
    }
   }
  }
 }
 private fun prepareGreetingVoice(){
  if(speech!=null) return
  speech=android.speech.tts.TextToSpeech(applicationContext){status ->
   ui.post {
    val engine=speech ?: return@post
    if(status!=android.speech.tts.TextToSpeech.SUCCESS) return@post
    val offline=engine.voices.orEmpty().filter {
     !it.isNetworkConnectionRequired && it.locale.language=="en" &&
      "notInstalled" !in it.features.orEmpty()
    }.sortedWith(compareByDescending<android.speech.tts.Voice>{it.locale.country=="IN"}.thenByDescending{it.quality})
    greetingVoiceReady=offline.any { engine.setVoice(it)==android.speech.tts.TextToSpeech.SUCCESS }
   }
  }
 }
 private fun canPlayGreeting():Boolean {
  val audio=getSystemService(android.media.AudioManager::class.java)
  return audio.mode==android.media.AudioManager.MODE_NORMAL &&
   audio.ringerMode==android.media.AudioManager.RINGER_MODE_NORMAL &&
   audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)>0
 }
 private fun greet(prefs:PetPreferences){
  if(!prefs.sound || !canPlayGreeting()) return
  val now=android.os.SystemClock.elapsedRealtime()
  if(lastGreetingAt?.let{now-it<3500L}==true) return
  lastGreetingAt=now
  sounds.tap(prefs.kind)
  pendingHi?.let(ui::removeCallbacks)
  pendingHi=Runnable {
   pendingHi=null
   if(pet!=null && greetingVoiceReady && PetPreferences(this).sound && canPlayGreeting())
    speech?.speak("Hi",android.speech.tts.TextToSpeech.QUEUE_FLUSH,null,"aivishu-screen-on")
  }.also { ui.postDelayed(it,175) }
 }
 private val sounds by lazy { PetSounds() }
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
 val prefs=PetPreferences(this)
 val kind=prefs.kind
 val v = PetView(this,kind).apply { text=kind.face; contentDescription=kind.label }
 val gestures=GestureDetector(this,object:GestureDetector.SimpleOnGestureListener(){
 override fun onDown(e:MotionEvent)=true
 override fun onSingleTapConfirmed(e:MotionEvent):Boolean {
 v.text=kind.happy
 if(prefs.sound) sounds.tap(kind)
 v.animate().scaleX(1.15f).scaleY(1.15f).setDuration(120).withEndAction { v.animate().scaleX(1f).scaleY(1f).setDuration(180).start() }.start()
 v.postDelayed({v.text=kind.face},900)
 return true
 }
 override fun onDoubleTap(e:MotionEvent):Boolean {
 v.text="🎙️"
 runCatching { startActivity(Intent(this@PetService,com.aivishu.app.voice.VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
 v.postDelayed({v.text=kind.face},2000)
 return true
 }
 override fun onLongPress(e:MotionEvent){
 runCatching { startActivity(Intent(this@PetService,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
 }
 })
 var sx=0f; var sy=0f; var ox=0; var oy=0
 val slop=ViewConfiguration.get(this).scaledTouchSlop
 var dragging=false
 v.setOnTouchListener { _,e ->
 when(e.actionMasked){
 MotionEvent.ACTION_DOWN -> { sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;dragging=false }
 MotionEvent.ACTION_MOVE -> {
 if(!dragging && (abs(e.rawX-sx)>slop || abs(e.rawY-sy)>slop)){
 dragging=true
 val cancel=MotionEvent.obtain(e);cancel.action=MotionEvent.ACTION_CANCEL;gestures.onTouchEvent(cancel);cancel.recycle()
 }
 if(dragging){
 val bounds=if(android.os.Build.VERSION.SDK_INT>=30) wm.currentWindowMetrics.bounds else android.graphics.Rect(0,0,resources.displayMetrics.widthPixels,resources.displayMetrics.heightPixels)
 p.x=(ox+(e.rawX-sx).toInt()).coerceIn(0,(bounds.width()-size).coerceAtLeast(0))
 p.y=(oy+(e.rawY-sy).toInt()).coerceIn(0,(bounds.height()-size).coerceAtLeast(0))
 runCatching { wm.updateViewLayout(v,p) }
 }
 }
 }
 if(!dragging) gestures.onTouchEvent(e)
 true
 }
 try { wm.addView(v,p); pet=v; val filter=android.content.IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT); addAction("com.aivishu.app.PET_NOTIFICATION") }; if(android.os.Build.VERSION.SDK_INT>=33) registerReceiver(events,filter,android.content.Context.RECEIVER_NOT_EXPORTED) else registerReceiver(events,filter); registered=true; prepareGreetingVoice() } catch(e: Exception) { stopSelf() }
 return START_NOT_STICKY
 }
 override fun onDestroy() { if(registered) unregisterReceiver(events); ui.removeCallbacksAndMessages(null); pendingHi=null; speech?.stop(); speech?.shutdown(); speech=null; greetingVoiceReady=false; pet?.let { runCatching { wm.removeView(it) } }; pet=null; sounds.release(); super.onDestroy() }
}

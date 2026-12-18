package com.aivishu.app.overlay
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.TextView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.Toast
import android.graphics.drawable.GradientDrawable
import com.aivishu.app.MainActivity
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import com.aivishu.app.pet.*

class PetService : Service() {
 private var registered=false
 private val ui=android.os.Handler(android.os.Looper.getMainLooper())
 private var panel:LinearLayout?=null
 private val physics=PetMotionPhysics()
 private var fly:android.view.Choreographer.FrameCallback?=null
 private fun stopFlying(){
  fly?.let { Choreographer.getInstance().removeFrameCallback(it) }
  fly=null
 }
 private fun flick(view:PetView,p:WindowManager.LayoutParams,vx:Float,vy:Float){
  stopFlying()
  var previous=0L
  val bounds=if(android.os.Build.VERSION.SDK_INT>=30) wm.currentWindowMetrics.bounds else android.graphics.Rect(0,0,resources.displayMetrics.widthPixels,resources.displayMetrics.heightPixels)
  val bars=if(android.os.Build.VERSION.SDK_INT>=30)wm.currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()) else null
  val maxX=(bounds.width()-p.width-(bars?.left?:0)-(bars?.right?:0)).coerceAtLeast(0)
  val maxY=(bounds.height()-p.height-(bars?.top?:0)-(bars?.bottom?:0)).coerceAtLeast(0)
  val density=resources.displayMetrics.density
  physics.launch(p.x.toFloat(),p.y.toFloat(),vx,vy,maxX.toFloat(),maxY.toFloat(),density)
  android.util.Log.i("AI-Vishu-Test","pet fling")
  val callback=object:Choreographer.FrameCallback{
   override fun doFrame(t:Long){
    if(fly!==this || pet!==view)return
    val step=if(previous==0L)1f/60f else ((t-previous)/1e9f).coerceIn(.001f,.035f)
    previous=t
    val moved=physics.advance(step)
    p.x=physics.x.toInt();p.y=physics.y.toInt()
    if(runCatching{wm.updateViewLayout(view,p)}.isFailure){stopFlying();return}
    if(physics.impacted){view.playImpact();android.util.Log.i("AI-Vishu-Test","pet edge bounce")}
    if(moved)Choreographer.getInstance().postFrameCallback(this) else fly=null
   }
  }
  fly=callback
  Choreographer.getInstance().postFrameCallback(callback)
 }
 private val closeSoon=Runnable{closePanel()}
 private fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
 private fun closePanel(){
  ui.removeCallbacks(closeSoon)
  panel?.let { runCatching { wm.removeView(it) } }
  panel=null
 }
 private fun openPanel(v:PetView, p:WindowManager.LayoutParams, command:Boolean=false){
  closePanel()
  val box=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL
   setPadding(dp(8),dp(5),dp(8),dp(5))
   background=GradientDrawable().apply{setColor(0xF0182238.toInt());cornerRadius=dp(14).toFloat()}
  }
  fun line(vararg items:Pair<String,()->Unit>){
   box.addView(LinearLayout(this).apply{
    for((name,action) in items)addView(Button(this@PetService).apply{
     text=name;isAllCaps=false;textSize=12f;minWidth=0;minimumWidth=0
     setPadding(dp(3),0,dp(3),0)
     setOnClickListener{closePanel();action()}
    },LinearLayout.LayoutParams(0,dp(42),1f))
   })
  }
  val bounds=if(android.os.Build.VERSION.SDK_INT>=30)wm.currentWindowMetrics.bounds else android.graphics.Rect(0,0,resources.displayMetrics.widthPixels,resources.displayMetrics.heightPixels)
  val width=dp(260).coerceAtMost(bounds.width())
  val height=if(command)dp(160) else dp(150)
  val params=WindowManager.LayoutParams(width,WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or (if(command)0 else WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE),PixelFormat.TRANSLUCENT).apply{
   gravity=Gravity.TOP or Gravity.LEFT
   x=p.x.coerceIn(0,(bounds.width()-width).coerceAtLeast(0))
   y=if(p.y+p.height+height<bounds.height())p.y+p.height else (p.y-height).coerceAtLeast(0)
   softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
  }
  if(command){
   val input=EditText(this).apply{hint="कमांड लिखें";setSingleLine(true);textSize=15f}
   box.addView(input)
   line("Send" to {
    val text=input.text.toString().trim()
    if(text.isNotEmpty())openVoice(text) else Toast.makeText(this,"पहले कमांड लिखें",Toast.LENGTH_SHORT).show()
   },"Voice" to {openVoice()},"Close" to {})
  }else{
   val battery=getSystemService(android.os.BatteryManager::class.java).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
   box.addView(TextView(this).apply{
    text=if(battery in 0..100)"AI Vishu  •  फ़ोन बैटरी: ${battery}%" else "AI Vishu"
    setTextColor(android.graphics.Color.WHITE)
   })
   line("Dance" to {v.playMotion("dance","Dance!")},"Treat" to {v.playMotion("treat","Yum!")},"Nap" to {v.playMotion("nap","Zzz…")})
   line("Commands" to {openPanel(v,p,true)},"Settings" to { runCatching { startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } },"Hide" to {stopSelf()})
  }
  runCatching { wm.addView(box,params) }.onSuccess{
   panel=box
   if(!command)ui.postDelayed(closeSoon,9000)
  }
 }
 private fun openVoice(text:String?=null){
  val i=Intent(this,com.aivishu.app.voice.VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  if(text!=null)i.putExtra("pet_text_command",text.take(500))
  runCatching{startActivity(i)}
 }
 private val events=object:android.content.BroadcastReceiver(){
 override fun onReceive(context:android.content.Context?,intent:Intent?){
 val v=pet ?: return
 if(intent?.action=="com.aivishu.app.PET_STATUS"){
  val state=intent.getStringExtra("state").orEmpty()
  if(state=="Refresh") v.keepMoving=PetPreferences(this@PetService).motion
  if(state in setOf("Listening","Working","Done!","Try again","Waiting"))v.taskState(state)
  return
 }
 val prefs=PetPreferences(this@PetService)
 v.text=if(intent?.action==Intent.ACTION_USER_PRESENT) "👋" else "💬"
 if(prefs.sound) sounds.tap(prefs.kind)
 v.postDelayed({v.text=prefs.kind.face},1200)
 }
 }
 private val sounds by lazy { PetSounds() }
 private var pet: PetView? = null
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
 val p = WindowManager.LayoutParams(size,size,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.LEFT; x=30; y=180 }
 val prefs=PetPreferences(this)
 val kind=prefs.kind
 val v = PetView(this,kind).apply { text=kind.face; contentDescription=kind.label; keepMoving=prefs.motion }
 val gestures=GestureDetector(this,object:GestureDetector.SimpleOnGestureListener(){
 override fun onDown(e:MotionEvent)=true
 override fun onSingleTapConfirmed(e:MotionEvent):Boolean {
 v.text=kind.happy
 if(prefs.sound) sounds.tap(kind)
 v.playMotion("tap")
 v.postDelayed({v.text=kind.face},900)
 return true
 }
 override fun onDoubleTap(e:MotionEvent):Boolean {
 v.text="🎙️"
 openVoice()
 v.postDelayed({v.text=kind.face},2000)
 return true
 }
 override fun onLongPress(e:MotionEvent){
 openPanel(v,p)
 }
 })
 var sx=0f; var sy=0f; var ox=0; var oy=0
 val slop=ViewConfiguration.get(this).scaledTouchSlop
 var dragging=false
 var prevX=0f; var prevY=0f
 var prevHeading:Double?=null
 var turn=0.0
 var travel=0f
 var lastDy=0f
 var dragStart=0L
 var horizontalSign=0
 var reversals=0
 var horizontalTravel=0f
 var dragVx=0f; var dragVy=0f; var lastStepTime=0L; var shakeStarted=0L; var dizzyThisDrag=false
 val density=resources.displayMetrics.density
 v.setOnTouchListener { _,e ->
 when(e.actionMasked){
 MotionEvent.ACTION_DOWN -> { sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;dragging=false;prevX=sx;prevY=sy;prevHeading=null;turn=0.0;travel=0f;lastDy=0f;dragStart=e.eventTime;horizontalSign=0;reversals=0;horizontalTravel=0f;dragVx=0f;dragVy=0f;lastStepTime=e.eventTime;shakeStarted=e.eventTime;dizzyThisDrag=false;stopFlying();closePanel();v.keepMoving=prefs.motion }
 MotionEvent.ACTION_MOVE -> {
 if(!dragging && (abs(e.rawX-sx)>slop || abs(e.rawY-sy)>slop)){
 dragging=true
 val cancel=MotionEvent.obtain(e);cancel.action=MotionEvent.ACTION_CANCEL;gestures.onTouchEvent(cancel);cancel.recycle()
 }
 if(dragging){
 val dx=e.rawX-prevX
 val dy=e.rawY-prevY
 val step=hypot(dx,dy)
 if(step>=6f*density){
  val heading=atan2(dy.toDouble(),dx.toDouble())
  prevHeading?.let { old ->
   var delta=heading-old
   if(delta>Math.PI)delta-=2*Math.PI
   if(delta< -Math.PI)delta+=2*Math.PI
   if(abs(delta)<2.7)turn+=delta else turn=0.0
  }
  prevHeading=heading
  val dt=(e.eventTime-lastStepTime).coerceIn(8L,145L)/1000f
  dragVx=dragVx*.25f+(dx/dt)*.75f
  dragVy=dragVy*.25f+(dy/dt)*.75f
  lastStepTime=e.eventTime
  prevX=e.rawX;prevY=e.rawY;travel+=step;lastDy=dy
  if(kotlin.math.abs(dx)>7f*density && kotlin.math.abs(dx)>=kotlin.math.abs(dy)*.85f){
   if(e.eventTime-shakeStarted>850L){shakeStarted=e.eventTime;horizontalSign=0;reversals=0;horizontalTravel=0f}
   val sign=if(dx>0)1 else -1
   if(horizontalSign!=0 && sign!=horizontalSign)reversals++
   horizontalSign=sign
   horizontalTravel+=kotlin.math.abs(dx)
   if(reversals>=2 && horizontalTravel>=78f*density && !dizzyThisDrag){
    dizzyThisDrag=true
    v.showDizzy()
    android.util.Log.i("AI-Vishu-Test","pet dizzy")
   }
  }
  v.followDrag(dx,dy)
 }
 val bounds=if(android.os.Build.VERSION.SDK_INT>=30) wm.currentWindowMetrics.bounds else android.graphics.Rect(0,0,resources.displayMetrics.widthPixels,resources.displayMetrics.heightPixels)
 p.x=(ox+(e.rawX-sx).toInt()).coerceIn(0,(bounds.width()-size).coerceAtLeast(0))
 p.y=(oy+(e.rawY-sy).toInt()).coerceIn(0,(bounds.height()-size).coerceAtLeast(0))
 runCatching { wm.updateViewLayout(v,p) }
 }
 }
 MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if(dragging){
  val returning=e.actionMasked==MotionEvent.ACTION_UP && e.eventTime-dragStart<=3000 &&
   abs(turn)>=4.5 && travel>=65f*density && hypot(e.rawX-sx,e.rawY-sy)<=travel*.48f
  val landing=e.actionMasked==MotionEvent.ACTION_UP && e.rawY-sy>=45f*density && lastDy>0f
  val shook=e.actionMasked==MotionEvent.ACTION_UP && dizzyThisDrag
  val fast=e.actionMasked==MotionEvent.ACTION_UP && e.eventTime-lastStepTime<=125L && hypot(dragVx,dragVy)>=480f*density
  if(returning||shook){
   v.playMotion("spin","चक्कर!");android.util.Log.i("AI-Vishu-Test","pet spin release")
  }else if(landing && !fast){
   v.playMotion("land");android.util.Log.i("AI-Vishu-Test","pet land")
  }else v.playMotion("")
  if(fast)flick(v,p,dragVx,dragVy)
 }
 }
 if(!dragging) gestures.onTouchEvent(e)
 true
 }
 try { wm.addView(v,p); pet=v; val filter=android.content.IntentFilter().apply { addAction(Intent.ACTION_USER_PRESENT); addAction("com.aivishu.app.PET_NOTIFICATION"); addAction("com.aivishu.app.PET_STATUS") }; if(android.os.Build.VERSION.SDK_INT>=33) registerReceiver(events,filter,android.content.Context.RECEIVER_NOT_EXPORTED) else registerReceiver(events,filter); registered=true } catch(e: Exception) { stopSelf() }
 return START_NOT_STICKY
 }
 override fun onDestroy() { stopFlying(); closePanel(); if(registered) unregisterReceiver(events); pet?.let { runCatching { wm.removeView(it) } }; pet=null; sounds.release(); super.onDestroy() }
}

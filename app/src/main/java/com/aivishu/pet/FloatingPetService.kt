package com.aivishu.pet

import android.app.*
import android.content.*
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.provider.Settings
import android.view.*
import android.widget.*
import ai.antigem.ui.components.pet.*
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.*

class FloatingPetService: Service() {
 private val density get() = resources.displayMetrics.density
 private fun dp(n:Int)=(n*density).roundToInt()
 private val wm by lazy { getSystemService(WindowManager::class.java) }
 private val handler=Handler(Looper.getMainLooper())
 private lateinit var sim:PetSim
 private lateinit var body:View
 private lateinit var bodyParams:WindowManager.LayoutParams
 private var badge:TextView?=null
 private var badgeParams:WindowManager.LayoutParams?=null
 private var menu:LinearLayout?=null
 private var frameTime=0L
 private var priorMood=Mood.NORMAL
 private var registered=false
 private var live=false
 private var reaction:Reaction?=null
 private var reactionUntil=0L
 private var percent=-1
 private var wasCharging:Boolean?=null
 private var wasLow=false
 private var waitingForUnlock=false
 private var lastGreeting=-30_000L
 private var voice:MediaPlayer?=null
 private var touchPool:SoundPool?=null
 private val samples=mutableMapOf<Int,Int>()
 private val readySamples=mutableSetOf<Int>()
 private var sizePct=100
 private fun petDp(n:Int)=dp(n*sizePct/100)
 private var lastTouchSound=-1000L
 private lateinit var detector:GestureDetector
 private var tracker:VelocityTracker?=null
 private var dragging=false
 private var startX=0f
 private var startY=0f
 private var lastX=0f
 private var lastY=0f
 private var lastMotionAt=0L
 private var sampleVX=0f
 private var sampleVY=0f
 private var outsideBounds=android.graphics.Rect()
 private val prefs by lazy { prefs() }
 private val closeMenuLater=Runnable{closeMenu()}
 private val checkBattery=Runnable{readBattery(registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED)))}

 override fun onBind(intent:Intent?):IBinder?=null
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  val nm=getSystemService(NotificationManager::class.java)
  nm.createNotificationChannel(NotificationChannel("pet","Floating pet",NotificationManager.IMPORTANCE_LOW))
  val settingsIntent=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
  val notice=Notification.Builder(this,"pet").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Vishu Pet").setContentText("पेट होम स्क्रीन पर सक्रिय है").setContentIntent(settingsIntent).setOngoing(true).build()
  startForeground(12,notice)
  if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
  if(live)return START_NOT_STICKY
  sim=PetSim(density)
  sim.greet=true
  prepareTouchSound()
  applyAppearance()
  bodyParams=overlay(petDp(88),petDp(100),false)
  body=PetDrawing(this)
  body.contentDescription="Floating pet"
  body.setOnTouchListener { _, e -> handleTouch(e) }
  layoutBounds()
  sim.x=dp(96).toFloat()
  sim.y=dp(165).toFloat()
  bodyParams.x=outsideBounds.left+sim.x.toInt()-bodyParams.width/2
  bodyParams.y=outsideBounds.top+sim.y.toInt()-bodyParams.height/2
  detector=GestureDetector(this,object:GestureDetector.SimpleOnGestureListener(){
   override fun onDown(e:MotionEvent)=true
   override fun onSingleTapConfirmed(e:MotionEvent):Boolean { sim.onTap();playTouchSound();return true }
   override fun onDoubleTap(e:MotionEvent):Boolean { sim.onDoubleTap();playTouchSound();return true }
   override fun onLongPress(e:MotionEvent){ sim.onLongPress();showMenu() }
  })
  if(runCatching{wm.addView(body,bodyParams)}.isFailure){stopSelf();return START_NOT_STICKY}
  live=true
  Events.pet={showReaction(it)}
  Events.appearance={applyAppearance()}
  val filter=IntentFilter().apply{
   addAction(Intent.ACTION_BATTERY_CHANGED)
   addAction(Intent.ACTION_BATTERY_LOW)
   addAction(Intent.ACTION_POWER_CONNECTED)
   addAction(Intent.ACTION_POWER_DISCONNECTED)
   addAction(Intent.ACTION_SCREEN_OFF)
   addAction(Intent.ACTION_USER_PRESENT)
  }
  val sticky=if(Build.VERSION.SDK_INT>=33)registerReceiver(battery,filter,Context.RECEIVER_EXPORTED) else registerReceiver(battery,filter)
  registered=true
  readBattery(sticky)
  Choreographer.getInstance().postFrameCallback(frame)
  android.util.Log.i("VishuPet","overlay started")
  return START_NOT_STICKY
 }
 private fun overlay(w:Int,h:Int,untouchable:Boolean)=WindowManager.LayoutParams(
  w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
  WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
  (if(untouchable)WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0),PixelFormat.TRANSLUCENT
 ).apply{gravity=Gravity.TOP or Gravity.LEFT}
 private fun layoutBounds(){
  val m=wm.currentWindowMetrics
  val b=m.bounds
  val i=m.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
  outsideBounds=android.graphics.Rect(b.left+i.left,b.top+i.top,b.right-i.right,b.bottom-i.bottom)
  sim.boundsW=outsideBounds.width().toFloat()
  sim.boundsH=outsideBounds.height().toFloat()
 }
 override fun onConfigurationChanged(config:android.content.res.Configuration){
  super.onConfigurationChanged(config)
  if(!live)return
  closeMenu();layoutBounds()
  sim.x=sim.x.coerceIn(min(dp(42).toFloat(),sim.boundsW/2),max(sim.boundsW-dp(42),sim.boundsW/2))
  sim.y=sim.y.coerceIn(min(dp(46).toFloat(),sim.boundsH/2),max(sim.boundsH-dp(46),sim.boundsH/2))
 }
 private fun applyAppearance(){
  val color=prefs.getInt("palette",0).coerceIn(0,3)
  val i=prefs.getInt("pet_kind",1).coerceIn(kinds.indices)
  sizePct=prefs.getInt("size_pct",100).takeIf{it in listOf(78,100,128)}?:100
  val d=density*sizePct/100f
  sim.d=d
  if(::body.isInitialized){
   closeMenu()
   bodyParams.width=petDp(88)
   bodyParams.height=petDp(100)
   sim.x=sim.x.coerceIn(min(bodyParams.width/2f,sim.boundsW/2),max(sim.boundsW-bodyParams.width/2f,sim.boundsW/2))
   sim.y=sim.y.coerceIn(min(bodyParams.height/2f,sim.boundsH/2),max(sim.boundsH-bodyParams.height/2f,sim.boundsH/2))
   bodyParams.x=outsideBounds.left+sim.x.toInt()-bodyParams.width/2
   bodyParams.y=outsideBounds.top+sim.y.toInt()-bodyParams.height/2
   runCatching{wm.updateViewLayout(body,bodyParams)}
   android.util.Log.i("VishuPet","pet size="+sizePct)
  }
  sim.art=when(i){0->GemmyArt(d,color);1->BeepArt(d,color);2->KitsuArt(d,color,tails=3);3->FrostArt(d,color,axe=true);4->MochiArt(d,color,bell=true);5->CinderArt(d,color);6->MistArt(d,color);else->LotlArt(d,color)}
  sim.lines=PetLines(kinds[i])
  sim.poke()
 }
 private val frame=object:Choreographer.FrameCallback{
  override fun doFrame(t:Long){
   if(!live)return
   var dt=if(frameTime==0L)1f/60f else ((t-frameTime)/1e9f).coerceIn(0f,.10f)
   frameTime=t
   while(dt>.0005f){val n=min(dt,1f/60f);sim.step(n);dt-=n}
   val mood=sim.mood()
   if(mood==Mood.DIZZY && priorMood!=mood){android.util.Log.i("VishuPet","pet dizzy");playCue(R.raw.pet_gesture,"dizzy")}
   priorMood=mood
   val x=outsideBounds.left+sim.x.toInt()-bodyParams.width/2
   val y=outsideBounds.top+sim.y.toInt()-bodyParams.height/2
   if(x!=bodyParams.x||y!=bodyParams.y){bodyParams.x=x;bodyParams.y=y;runCatching{wm.updateViewLayout(body,bodyParams)}}
   updateBadge()
   body.invalidate()
   if(sim.hideRequested){stopSelf();return}
   val fps=sim.targetFps()
   if(fps in 1..59)Choreographer.getInstance().postFrameCallbackDelayed(this,(1000L/fps-12L).coerceAtLeast(0L))
   else Choreographer.getInstance().postFrameCallback(this)
  }
 }
 private fun handleTouch(e:MotionEvent):Boolean {
  val x=e.rawX
  val y=e.rawY
  if(e.actionMasked==MotionEvent.ACTION_DOWN){
   closeMenu()
   startX=x;startY=y;lastX=x;lastY=y;dragging=false;lastMotionAt=e.eventTime;sampleVX=0f;sampleVY=0f
   tracker?.recycle()
   tracker=VelocityTracker.obtain()
  }
  val screenEvent=MotionEvent.obtain(e)
  screenEvent.offsetLocation(x-e.x,y-e.y)
  tracker?.addMovement(screenEvent)
  screenEvent.recycle()
  when(e.actionMasked){
   MotionEvent.ACTION_MOVE->{
    if(!dragging && hypot(x-startX,y-startY)>ViewConfiguration.get(this).scaledTouchSlop){
     dragging=true
     val cancel=MotionEvent.obtain(e);cancel.action=MotionEvent.ACTION_CANCEL;detector.onTouchEvent(cancel);cancel.recycle()
     sim.onDragStart()
     android.util.Log.i("VishuPet","pet drag")
    }
    if(dragging){
     val dx=x-lastX;val dy=y-lastY
     val ms=(e.eventTime-lastMotionAt).coerceIn(4L,170L)
     if(dx!=0f||dy!=0f){
      sampleVX=sampleVX*.25f+dx*750f/ms
      sampleVY=sampleVY*.25f+dy*750f/ms
     }
     sim.onDrag(dx,dy)
    }
    lastX=x;lastY=y;lastMotionAt=e.eventTime
   }
   MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{
    if(dragging){
     tracker?.computeCurrentVelocity(1000)
     val trackingX=tracker?.xVelocity?:0f
     val trackingY=tracker?.yVelocity?:0f
     val fresh=e.eventTime-lastMotionAt<=125L && e.actionMasked==MotionEvent.ACTION_UP
     val preferSample=hypot(trackingX,trackingY)<hypot(sampleVX,sampleVY)*.65f
     val vx=if(fresh){if(preferSample)sampleVX else trackingX}else 0f
     val vy=if(fresh){if(preferSample)sampleVY else trackingY}else 0f
     sim.onDragEnd(vx,vy)
     android.util.Log.i("VishuPet","pet release speed="+hypot(vx,vy).toInt()+" action="+e.actionMasked)
     if(hypot(vx,vy)>500f*density){android.util.Log.i("VishuPet","pet fling");playCue(R.raw.pet_gesture,"fling")}
    }
    tracker?.recycle();tracker=null
   }
  }
  if(!dragging)detector.onTouchEvent(e)
  return true
 }
 private val battery=object:BroadcastReceiver(){
  override fun onReceive(c:Context?,i:Intent?){
   when(i?.action){
    Intent.ACTION_SCREEN_OFF -> {waitingForUnlock=true}
    Intent.ACTION_USER_PRESENT -> {
     val now=SystemClock.elapsedRealtime()
     if(waitingForUnlock && now-lastGreeting>=8000 && prefs.getBoolean("unlock",true)){
      lastGreeting=now
      showReaction(Reaction.HELLO)
     }
     waitingForUnlock=false
    }
    Intent.ACTION_BATTERY_CHANGED -> readBattery(i)
    else -> {handler.removeCallbacks(checkBattery);handler.postDelayed(checkBattery,150L)}
   }
  }
 }
 private fun readBattery(i:Intent?){
   if(i==null)return
   val level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
   val scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100)
   if(level<0||scale<=0)return
   val previousPercent=percent
   percent=100*level/scale
   val charging=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0
   val low=percent<=15
   android.util.Log.i("VishuPet","battery state "+percent+" charging="+charging)
   when {
    !charging && low && !wasLow && prefs.getBoolean("low",true) -> showReaction(Reaction.LOW)
    charging && wasCharging==false && prefs.getBoolean("charge",true) -> showReaction(Reaction.CHARGE)
    charging && wasCharging==true && previousPercent in 0..99 && percent>=100 && prefs.getBoolean("full",true) -> showReaction(Reaction.FULL)
    !charging && wasCharging==true && prefs.getBoolean("unplug",true) -> showReaction(Reaction.UNPLUG)
   }
   wasCharging=charging
   wasLow=low && !charging
 }
 private fun showReaction(r:Reaction){
  if(!live)return
  reaction=r
  reactionUntil=SystemClock.uptimeMillis()+3200L
  when(r){
   Reaction.LOW->{sim.setMood(Mood.SLEEP,2.6f);sim.burst(P_Z,3);playCue(R.raw.pet_low,r.name)}
   Reaction.CHARGE->{sim.celebrate();playCue(R.raw.pet_charge,r.name)}
   Reaction.WHATSAPP->{sim.setMood(Mood.HAPPY,2.4f);sim.jump(195f);playCue(R.raw.pet_whatsapp,r.name)}
   Reaction.INSTAGRAM->{sim.setMood(Mood.LOVE,2.4f);sim.jump(145f);sim.burst(P_HEART,6);playCue(R.raw.pet_instagram,r.name)}
   Reaction.HELLO->{sim.waveHello();playGreeting()}
   Reaction.FULL->{sim.dance();sim.burst(P_SPARKLE,8);playCue(R.raw.pet_full,r.name)}
   Reaction.UNPLUG->{sim.waveHello();playCue(R.raw.pet_unplug,r.name)}
  }
  android.util.Log.i("VishuPet","reaction "+r.name)
 }
 private fun soundAllowed():Boolean{
  val audio=getSystemService(AudioManager::class.java)
  if(audio.ringerMode!=AudioManager.RINGER_MODE_NORMAL)return false
  val filter=getSystemService(NotificationManager::class.java).currentInterruptionFilter
  return filter==NotificationManager.INTERRUPTION_FILTER_ALL || filter==NotificationManager.INTERRUPTION_FILTER_UNKNOWN
 }
 private fun prepareTouchSound(){
  val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
   .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
  touchPool=SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attrs).build().apply{
   setOnLoadCompleteListener{pool,id,status->
    if(touchPool===pool && status==0)readySamples.add(id)
   }
   for(res in listOf(R.raw.pet_plip,R.raw.pet_low,R.raw.pet_charge,R.raw.pet_full,R.raw.pet_unplug,R.raw.pet_whatsapp,R.raw.pet_instagram,R.raw.pet_gesture)){
    samples[res]=load(this@FloatingPetService,res,1)
   }
  }
 }
 private fun playTouchSound(){playCue(R.raw.pet_plip,"tap")}
 private fun playCue(res:Int,label:String){
  val sample=samples[res]?:return
  if(sample !in readySamples || !prefs.getBoolean("touch_sound",true) || !soundAllowed() || voice?.isPlaying==true)return
  val now=SystemClock.elapsedRealtime()
  if(now-lastTouchSound<320L)return
  if((touchPool?.play(sample,.32f,.32f,1,0,1f)?:0)!=0){
   lastTouchSound=now
   android.util.Log.i("VishuPet",if(label=="tap")"touch sound started" else "reaction sound "+label)
  }
 }
 private fun playGreeting(){
  if(!prefs.getBoolean("unlock_sound",true) || !soundAllowed())return
  voice?.release();voice=null
  runCatching {
   val attrs=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
   val p=MediaPlayer.create(this,R.raw.pet_greeting,attrs,0) ?: return
   voice=p
   p.setVolume(.55f,.55f)
   p.setOnCompletionListener{if(voice===it){it.release();voice=null}}
   p.start()
   android.util.Log.i("VishuPet","greeting audio started")
  }.onFailure {voice?.release();voice=null;android.util.Log.w("VishuPet","greeting audio failed",it)}
 }
 private fun updateBadge(){
  val r=reaction?.takeIf{SystemClock.uptimeMillis()<reactionUntil}
  val words=when(r){
   Reaction.LOW->"▱  Low battery · ${percent}%"
   Reaction.CHARGE->"⚡  Charging!"
   Reaction.WHATSAPP->"✓✓  WhatsApp message"
   Reaction.INSTAGRAM->"✦  Instagram DM"
   Reaction.HELLO->"👋  Hi!"
   Reaction.FULL->"⚡  100% charged!"
   Reaction.UNPLUG->"🔌  Charger unplugged"
   null->if(sim.speechVisible)sim.speechText else ""
  }
  if(words.isBlank()){
   badge?.let{runCatching{wm.removeView(it)}}
   badge=null;badgeParams=null
   return
  }
  val tint=when(r){
   Reaction.LOW->0xFF9D222F.toInt()
   Reaction.CHARGE->0xFF48551B.toInt()
   Reaction.WHATSAPP->0xFF096248.toInt()
   Reaction.INSTAGRAM->0xFF842363.toInt()
   Reaction.HELLO->0xFF284F99.toInt()
   Reaction.FULL->0xFF197349.toInt()
   Reaction.UNPLUG->0xFF4A3688.toInt()
   null->0xFF222A3E.toInt()
  }
  val size=dp(226).coerceAtMost(outsideBounds.width().coerceAtLeast(dp(60)))
  val x=(outsideBounds.left+sim.x.toInt()-size/2).coerceIn(outsideBounds.left,(outsideBounds.right-size).coerceAtLeast(outsideBounds.left))
  val above=outsideBounds.top+sim.y.toInt()-bodyParams.height/2-dp(44)
  val y=if(above<outsideBounds.top)outsideBounds.top+sim.y.toInt()+bodyParams.height/2+dp(4) else above
  if(badge==null){
   val b=TextView(this).apply { textSize=15f;gravity=Gravity.CENTER;setTextColor(0xFFFAFCFF.toInt());setTypeface(typeface,Typeface.BOLD);setPadding(dp(8),0,dp(8),0);maxLines=2 }
   val w=overlay(size,dp(38),true).apply{this.x=x;this.y=y}
   if(runCatching{wm.addView(b,w)}.isFailure)return
   badge=b;badgeParams=w
  }
  val b=badge?:return
  if(b.text.toString()!=words){
   b.text=words
   val accent=when(r){
    Reaction.LOW->0xFFFFA3A8.toInt()
    Reaction.CHARGE,Reaction.FULL->0xFFBBEF83.toInt()
    Reaction.WHATSAPP->0xFFA1F2C0.toInt()
    Reaction.INSTAGRAM->0xFFF8A7E2.toInt()
    Reaction.HELLO->0xFFB3DBFF.toInt()
    Reaction.UNPLUG->0xFFD8B8FF.toInt()
    null->0xFFA9C7FF.toInt()
   }
   b.background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(tint,0xFF192239.toInt())).apply{cornerRadius=dp(17).toFloat();setStroke(dp(2),accent)}
  }
  badgeParams?.let{if(it.x!=x||it.y!=y){it.x=x;it.y=y;runCatching{wm.updateViewLayout(b,it)}}}
 }
 private fun showMenu(){
  closeMenu()
  val box=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL
   background=GradientDrawable().apply{setColor(Color.WHITE);cornerRadius=dp(15).toFloat();setStroke(dp(1),0xFFAAAFC0.toInt())}
   setPadding(dp(6),dp(6),dp(6),dp(6))
  }
  fun row(vararg options:Pair<String,()->Unit>){
   val r=LinearLayout(this)
   for((label,act) in options)r.addView(Button(this).apply{
    text=label;textSize=12f;isAllCaps=false;setPadding(0,0,0,0);minWidth=0;minimumWidth=0
    setOnClickListener{closeMenu();playCue(R.raw.pet_gesture,"menu");act()}
   },LinearLayout.LayoutParams(0,dp(44),1f))
   box.addView(r)
  }
  row("Dance" to {sim.dance()},"Special" to {sim.special()},"Treat" to {sim.treat()})
  row("Nap" to {sim.nap()},"Settings" to {
   startActivity(Intent(this,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  },"Hide" to {sim.hide()})
  val width=dp(280).coerceAtMost(outsideBounds.width())
  val w=overlay(width,WindowManager.LayoutParams.WRAP_CONTENT,false).apply{
   x=(bodyParams.x).coerceIn(outsideBounds.left,(outsideBounds.right-width).coerceAtLeast(outsideBounds.left))
   val next=bodyParams.y+bodyParams.height
   y=if(next+dp(112)>outsideBounds.bottom)(bodyParams.y-dp(112)).coerceAtLeast(outsideBounds.top) else next
  }
  if(runCatching{wm.addView(box,w)}.isSuccess){menu=box;handler.postDelayed(closeMenuLater,8000L)}
 }
 private fun closeMenu(){handler.removeCallbacks(closeMenuLater);menu?.let{runCatching{wm.removeView(it)}};menu=null}
 private inner class PetDrawing(c:Context):View(c){
  private val scope=CanvasDrawScope()
  override fun onDraw(canvas:AndroidCanvas){
   val art=sim.art?:return
   scope.draw(Density(density),LayoutDirection.Ltr,Canvas(canvas),Size(width.toFloat(),height.toFloat())){drawPet(sim,art)}
  }
 }
 override fun onDestroy(){
  live=false
  samples.clear();readySamples.clear();touchPool?.release();touchPool=null
  voice?.release();voice=null
  Events.pet=null;Events.appearance=null
  Choreographer.getInstance().removeFrameCallback(frame)
  closeMenu()
  badge?.let{runCatching{wm.removeView(it)}}
  if(::body.isInitialized)runCatching{wm.removeView(body)}
  if(::sim.isInitialized)sim.art=null
  handler.removeCallbacks(checkBattery)
  if(registered)unregisterReceiver(battery)
  tracker?.recycle();tracker=null
  super.onDestroy()
 }
}

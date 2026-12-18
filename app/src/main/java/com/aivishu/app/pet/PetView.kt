package com.aivishu.app.pet
import android.content.Context
import android.graphics.*
import android.widget.TextView
import kotlin.math.sin
class PetView(context:Context,private val kind:PetKind):TextView(context){
 private val p=Paint(3)
 private var lookX=0f
 private var lookY=0f
 private var held=false
 private var motionStart=-1000L
 private var motion=""
 private var flavor=""
 private var dizzyUntil=0L
 private var impactAt=-1000L
 fun showDizzy(){dizzyUntil=android.os.SystemClock.uptimeMillis()+2000L;invalidate()}
 fun playImpact(){impactAt=android.os.SystemClock.uptimeMillis();invalidate()}
 private var afterMotion=0L
 private var task=""
 private var taskUntil=0L
 var keepMoving=true
  set(value){field=value;invalidate()}
 fun taskState(state:String){
  task=state
  taskUntil=android.os.SystemClock.uptimeMillis()+when(state){"Listening"->12000L;"Working"->60000L;else->2500L}
  invalidate()
 }
 fun followDrag(dx:Float,dy:Float){
  held=true
  motion=""
  lookX=(dx/6f).coerceIn(-4f,4f)
  lookY=(dy/6f).coerceIn(-3f,3f)
  invalidate()
 }
 fun playMotion(next:String, note:String=""){
  held=false
  lookX=0f
  lookY=0f
  motion=next
  flavor=note
  afterMotion=if(next=="nap")5000L else if(next=="dance")1800L else 1050L
  motionStart=android.os.SystemClock.uptimeMillis()
  invalidate()
 }
 private fun color(c:String){p.color=Color.parseColor(c)}
 private fun oval(c:Canvas,x:Float,y:Float,w:Float,h:Float,col:String){color(col);c.drawOval(x,y,x+w,y+h,p)}
 private fun round(c:Canvas,x:Float,y:Float,w:Float,h:Float,r:Float,col:String){color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p)}
 private fun triangle(c:Canvas,x:Float,y:Float,x2:Float,y2:Float,x3:Float,y3:Float,col:String){color(col);c.drawPath(Path().apply{moveTo(x,y);lineTo(x2,y2);lineTo(x3,y3);close()},p)}
 override fun onDraw(c:Canvas){
 c.save();c.scale(width/100f,height/100f)
 val active=text.toString()!=kind.face
 val t=android.os.SystemClock.uptimeMillis()
 val elapsed=t-motionStart
 val phase=(elapsed/(if(motion=="dance")1500f else if(motion=="spin")760f else 540f)).coerceIn(0f,1f)
 val asleep=motion=="nap" && elapsed<afterMotion
 val showingTask=task.isNotEmpty() && t<taskUntil
 val dizzy=t<dizzyUntil || (motion=="spin" && elapsed<1250L)
 val impact=(1f-(t-impactAt)/230f).coerceIn(0f,1f)
 val label=when{
  elapsed<afterMotion && flavor.isNotEmpty()->flavor
  dizzy->"चक्कर!"
  elapsed<afterMotion && motion=="spin"->"Spinning!"
  elapsed<650L && motion=="land"->"Boing!"
  showingTask->task
  else->""
 }
 if(!held && keepMoving && !asleep && phase>=1f)c.translate((sin(t/1500.0)*2).toFloat(),(sin(t/650.0)*2.5).toFloat())
 c.save()
 if(held) c.rotate(lookX*2.5f,50f,50f)
 if(impact>0f)c.scale(1f+impact*.16f,1f-impact*.18f,50f,82f)
 if(phase<1f){
  val bounce=sin(phase*Math.PI).toFloat()
  if(motion=="spin"){
   c.scale(.72f,.72f,50f,50f)
   c.rotate(bounce*32f*sin(phase*Math.PI*5).toFloat()+phase*360f,50f,50f)
  } else if(motion=="land"){
   val squash=sin(phase*2*Math.PI).toFloat()*(1f-phase)
   c.scale(1f+.18f*squash,1f-.24f*squash,50f,84f)
   c.translate(0f,-7f*bounce)
  } else if(motion=="dance"){
   c.rotate(sin(phase*Math.PI*8).toFloat()*17f*bounce,50f,62f)
   c.translate(0f,-8f*kotlin.math.abs(sin(phase*Math.PI*5).toFloat()))
  } else if(motion=="tap" || motion=="treat"){
   c.translate(0f,-8f*bounce)
   c.scale(1f+.08f*bounce,1f+.08f*bounce,50f,50f)
  }
 }
 oval(c,24f,86f,52f,8f,"#33000000")
 when(kind){
 PetKind.ROBOT->{round(c,24f,52f,52f,35f,14f,"#90CAF9");round(c,12f,19f,76f,52f,17f,"#CFD8DC");round(c,19f,26f,62f,37f,12f,"#163447");round(c,47f,8f,6f,15f,3f,"#90CAF9");oval(c,44f,5f,12f,12f,"#FFCA28")}
 PetKind.ORB->{oval(c,8f,12f,84f,78f,"#6658D3");oval(c,16f,20f,68f,62f,"#9D8DFF");oval(c,24f,25f,18f,10f,"#D9D2FF")}
 PetKind.CAT->{triangle(c,15f,37f,19f,8f,43f,31f,"#E9A15B");triangle(c,57f,31f,81f,8f,85f,37f,"#E9A15B");oval(c,18f,53f,64f,35f,"#E9A15B");oval(c,10f,25f,80f,49f,"#FFD29A")}
 PetKind.GHOST->{round(c,15f,12f,70f,73f,34f,"#E7F4FF");for(i in 0..2)oval(c,15f+i*23f,68f,24f,22f,"#E7F4FF")}
 PetKind.DRAGON->{triangle(c,12f,60f,1f,29f,35f,48f,"#80CBC4");triangle(c,65f,48f,99f,29f,88f,60f,"#80CBC4");oval(c,20f,49f,60f,40f,"#42B883");oval(c,13f,20f,74f,53f,"#8BE0A4");triangle(c,33f,24f,39f,8f,47f,24f,"#FFD166");triangle(c,53f,24f,61f,8f,67f,24f,"#FFD166")}
 PetKind.ASTRONAUT->{round(c,23f,53f,54f,35f,15f,"#ECEFF1");oval(c,9f,10f,82f,68f,"#ECEFF1");oval(c,17f,18f,66f,51f,"#344B73");round(c,43f,74f,14f,8f,3f,"#FF9800")}
 PetKind.ALIEN->{oval(c,27f,52f,46f,35f,"#62BFA0");oval(c,10f,12f,80f,64f,"#A3E6B5");round(c,47f,3f,6f,15f,3f,"#62BFA0");oval(c,43f,2f,14f,10f,"#F7D774")}
 }
 val eye=if(kind==PetKind.ROBOT||kind==PetKind.ASTRONAUT)"#83F9FF" else "#25354A"
 val blink=asleep || t%4200<130
 for(x in listOf(30f,58f)){
  if(dizzy){
   color(eye);p.strokeWidth=2.7f
   c.drawLine(x,40f,x+12f,52f,p)
   c.drawLine(x+12f,40f,x,52f,p)
  }else oval(c,x+lookX,39f+lookY,12f,if(blink)3f else if(held)16f else 13f,eye)
 }
 oval(c,44f,56f,12f,if(active)10f else 4f,eye)
 if(active){oval(c,22f,53f,10f,5f,"#F5A0A0");oval(c,68f,53f,10f,5f,"#F5A0A0")}
 c.restore()
 if(label.isNotEmpty()){
  round(c,12f,77f,76f,20f,9f,"#EE132037")
  p.color=Color.WHITE
  p.textAlign=Paint.Align.CENTER
  p.textSize=if(label.length>10)10f else 12f
  c.drawText(label,50f,91f,p)
 }
 c.restore()
 if(isShown){ if(phase<1f||impact>0f)postInvalidateOnAnimation() else postInvalidateDelayed(if(keepMoving||showingTask||label.isNotEmpty())50 else 250) }
 }
}

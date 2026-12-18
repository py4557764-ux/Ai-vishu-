package com.aivishu.app.pet
import android.content.Context
import android.graphics.*
import android.widget.TextView
import kotlin.math.sin
class PetView(context:Context,private val kind:PetKind):TextView(context){
 private val p=Paint(3)
 private fun color(c:String){p.color=Color.parseColor(c)}
 private fun oval(c:Canvas,x:Float,y:Float,w:Float,h:Float,col:String){color(col);c.drawOval(x,y,x+w,y+h,p)}
 private fun round(c:Canvas,x:Float,y:Float,w:Float,h:Float,r:Float,col:String){color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p)}
 private fun triangle(c:Canvas,x:Float,y:Float,x2:Float,y2:Float,x3:Float,y3:Float,col:String){color(col);c.drawPath(Path().apply{moveTo(x,y);lineTo(x2,y2);lineTo(x3,y3);close()},p)}
 override fun onDraw(c:Canvas){
 c.save();c.scale(width/100f,height/100f)
 val active=text.toString()!=kind.face
 val t=android.os.SystemClock.uptimeMillis()
 c.translate(0f,(sin(t/650.0)*2).toFloat())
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
 val blink=t%4200<130
 for(x in listOf(30f,58f))oval(c,x,39f,12f,if(blink)3f else 13f,eye)
 oval(c,44f,56f,12f,if(active)10f else 4f,eye)
 if(active){oval(c,22f,53f,10f,5f,"#F5A0A0");oval(c,68f,53f,10f,5f,"#F5A0A0")}
 c.restore()
 if(isShown)postInvalidateDelayed(50)
 }
}

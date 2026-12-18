package com.aivishu.app.overlay

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

/** Short, damped momentum after a flick. Inputs and positions are screen pixels. */
internal class PetMotionPhysics {
 var x=0f
  private set
 var y=0f
  private set
 var impacted=false
  private set
 private var vx=0f
 private var vy=0f
 private var endX=0f
 private var endY=0f
 private var scale=1f
 private var age=0f
 fun launch(x0:Float,y0:Float,dx:Float,dy:Float,maxX:Float,maxY:Float,density:Float){
  scale=density.coerceAtLeast(.1f)
  endX=maxX.coerceAtLeast(0f)
  endY=maxY.coerceAtLeast(0f)
  x=x0.coerceIn(0f,endX)
  y=y0.coerceIn(0f,endY)
  val limit=2450f*scale
  vx=dx.coerceIn(-limit,limit)
  vy=dy.coerceIn(-limit,limit)
  age=0f
  impacted=false
 }
 fun advance(dt:Float):Boolean{
  impacted=false
  age+=dt
  val drag=exp(-2.9f*dt)
  vx*=drag
  vy*=drag
  x+=vx*dt
  y+=vy*dt
  if(x<0f || x>endX){
   x=x.coerceIn(0f,endX)
   impacted=abs(vx)>110f*scale
   vx=if(endX==0f)0f else -vx*.55f
  }
  if(y<0f || y>endY){
   y=y.coerceIn(0f,endY)
   impacted=impacted || abs(vy)>110f*scale
   vy=if(endY==0f)0f else -vy*.5f
  }
  return age<1.7f && hypot(vx,vy)>42f*scale
 }
}

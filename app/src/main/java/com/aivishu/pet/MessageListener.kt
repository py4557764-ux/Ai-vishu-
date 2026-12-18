package com.aivishu.pet

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MessageListener:NotificationListenerService() {
 private val main=Handler(Looper.getMainLooper())
 private val seen=LinkedHashMap<String,Long>()
 override fun onNotificationPosted(sbn:StatusBarNotification) {
  val target=when(sbn.packageName){
   "com.whatsapp","com.whatsapp.w4b"-> Reaction.WHATSAPP
   "com.instagram.android"-> Reaction.INSTAGRAM
   else->return
  }
  val n=sbn.notification ?: return
  if(n.flags and Notification.FLAG_GROUP_SUMMARY!=0 || n.flags and Notification.FLAG_ONGOING_EVENT!=0)return
  val isMessage=n.category==Notification.CATEGORY_MESSAGE ||
   n.extras?.getString(Notification.EXTRA_TEMPLATE)=="android.app.Notification\$MessagingStyle"
  if(!isMessage)return
  main.post {
   val enabled=prefs().getBoolean(if(target==Reaction.WHATSAPP)"wa" else "ig",true)
   if(!enabled)return@post
   val now=SystemClock.elapsedRealtime()
   val k=sbn.key
   if(seen[k]?.let{now-it<2500L}==true)return@post
   seen[k]=now
   if(seen.size>96)seen.remove(seen.keys.first())
   Events.pet?.invoke(target)
  }
 }
}

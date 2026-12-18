package com.aivishu.app.notifications
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.content.Intent
class PetNotificationListener:NotificationListenerService(){
 override fun onNotificationPosted(sbn:StatusBarNotification){
 if(sbn.packageName !in setOf("com.whatsapp","com.instagram.android","com.google.android.gm","com.google.android.apps.messaging","com.google.android.dialer","com.phonepe.app","net.one97.paytm","com.google.android.apps.nbu.paisa.user")) return
 sendBroadcast(Intent("com.aivishu.app.PET_NOTIFICATION").setPackage(packageName))
 }
}

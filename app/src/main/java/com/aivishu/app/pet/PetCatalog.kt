package com.aivishu.app.pet
import android.content.Context
enum class PetKind(val label:String,val face:String,val happy:String,val tone:Int) {
 ROBOT("Cute Robot","🤖","😊",0), ORB("AI Orb","🔮","✨",1), CAT("Cute Cat","🐱","😻",2), GHOST("Ghost","👻","😄",3), DRAGON("Mini Dragon","🐲","🔥",4), ASTRONAUT("Astronaut","👨‍🚀","⭐",5), ALIEN("Mini Alien","👽","💚",6)
}
class PetPreferences(context:Context) {
 private val prefs=context.getSharedPreferences("pet_settings",Context.MODE_PRIVATE)
 var kind:PetKind
 get()=runCatching { PetKind.valueOf(prefs.getString("kind","ROBOT")!!) }.getOrDefault(PetKind.ROBOT)
 set(value){prefs.edit().putString("kind",value.name).apply()}
 var motion:Boolean
 get()=prefs.getBoolean("idle_motion",true)
 set(value){prefs.edit().putBoolean("idle_motion",value).apply()}
 var sound:Boolean
 get()=prefs.getBoolean("sound",true)
 set(value){prefs.edit().putBoolean("sound",value).apply()}
}

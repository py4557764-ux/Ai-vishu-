package com.aivishu.pet

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*

internal val kinds = listOf("Gemmy","Beep","Kitsu","Frost","Mochi","Cinder","Mist","Lotl")
internal enum class Reaction { LOW, CHARGE, WHATSAPP, INSTAGRAM }
internal object Events {
 var pet: ((Reaction)->Unit)? = null
 var appearance: (() -> Unit)? = null
}
internal fun android.content.Context.prefs() = getSharedPreferences("pet",android.content.Context.MODE_PRIVATE)

class MainActivity : Activity() {
 private var pending=false
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  pending=savedInstanceState?.getBoolean("pending")==true
  val form=LinearLayout(this).apply {
   orientation=LinearLayout.VERTICAL
   setPadding(28,24,28,32)
  }
  fun button(name:String, action:()->Unit) { form.addView(Button(this).apply { text=name;isAllCaps=false;setOnClickListener{action()} }) }
  val preferences=prefs()
  form.addView(TextView(this).apply { text="Vishu Pet"; textSize=30f })
  form.addView(TextView(this).apply { text="AntiGem पेट • पकड़ो, खिसकाओ, हिलाओ। मेनू के लिए देर तक दबाओ।";textSize=16f })
  button("Enable floating pet") {
   if(Settings.canDrawOverlays(this))startPet() else {
    pending=true
    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
   }
  }
  button("Hide pet"){stopService(Intent(this,FloatingPetService::class.java))}
  form.addView(Spinner(this).apply {
   adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,kinds)
   setSelection(preferences.getInt("pet_kind",1).coerceIn(kinds.indices))
   onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
    override fun onNothingSelected(parent:AdapterView<*>?){}
    override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) {
     if(preferences.getInt("pet_kind",1)!=position){preferences.edit().putInt("pet_kind",position).apply();Events.appearance?.invoke()}
    }
   }
  })
  form.addView(Spinner(this).apply {
   adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("रंग 1","रंग 2","रंग 3","रंग 4"))
   setSelection(preferences.getInt("palette",0).coerceIn(0,3))
   onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
    override fun onNothingSelected(parent:AdapterView<*>?){}
    override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) {
     if(preferences.getInt("palette",0)!=position){preferences.edit().putInt("palette",position).apply();Events.appearance?.invoke()}
    }
   }
  })
  fun toggle(title:String,key:String,default:Boolean) {
   form.addView(Switch(this).apply{text=title;isChecked=preferences.getBoolean(key,default);setOnCheckedChangeListener{_,on->preferences.edit().putBoolean(key,on).apply()}})
  }
  toggle("कम बैटरी का रिएक्शन","low",true)
  toggle("चार्जिंग का रिएक्शन","charge",true)
  toggle("WhatsApp मैसेज का रिएक्शन","wa",true)
  toggle("Instagram DM का रिएक्शन","ig",true)
  button("Notification access"){startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))}
  form.addView(TextView(this).apply { text="मैसेज रिएक्शन के लिए Notification access वैकल्पिक है। ऐप सिर्फ़ ऐप का नाम और नोटिफिकेशन का प्रकार पहचानता है; मैसेज का टेक्स्ट नहीं पढ़ता।" })
  val scroll=ScrollView(this).apply{isFillViewport=true;addView(form)}
  scroll.setOnApplyWindowInsetsListener { v,ins->
   val b=ins.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
   v.setPadding(b.left,b.top,b.right,b.bottom); ins
  }
  setContentView(scroll)
 }
 override fun onSaveInstanceState(out:Bundle){out.putBoolean("pending",pending);super.onSaveInstanceState(out)}
 override fun onResume(){super.onResume();if(pending){pending=false;if(Settings.canDrawOverlays(this))startPet()}}
 private fun startPet(){startForegroundService(Intent(this,FloatingPetService::class.java))}
}

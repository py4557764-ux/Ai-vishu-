package com.aivishu.pet

import android.app.Activity
import android.app.NotificationManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout.LayoutParams
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.*

internal val kinds = listOf("Gemmy","Beep","Kitsu","Frost","Mochi","Cinder","Mist","Lotl")
internal enum class Reaction { LOW, CHARGE, WHATSAPP, INSTAGRAM, HELLO, FULL, UNPLUG }
internal object Events {
 var pet: ((Reaction)->Unit)? = null
 var appearance: (() -> Unit)? = null
}
internal fun android.content.Context.prefs() = getSharedPreferences("pet",android.content.Context.MODE_PRIVATE)

class MainActivity : Activity() {
 private var pending=false
 private lateinit var permissionLabel:TextView
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  pending=savedInstanceState?.getBoolean("pending")==true
  fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
  val form=LinearLayout(this).apply {
   orientation=LinearLayout.VERTICAL
   setPadding(dp(20),dp(16),dp(20),dp(28))
   setBackgroundColor(0xFFF2F5FC.toInt())
  }
  var section=form
  fun card(title:String) {
   section=LinearLayout(this).apply{
    orientation=LinearLayout.VERTICAL
    setPadding(dp(14),dp(12),dp(14),dp(12))
    background=GradientDrawable().apply{setColor(Color.WHITE);cornerRadius=dp(16).toFloat()}
   }
   form.addView(section,LayoutParams(-1,-2).apply{topMargin=dp(12)})
   section.addView(TextView(this).apply{text=title;textSize=18f;setTextColor(0xFF172445.toInt());setTypeface(null,Typeface.BOLD);setPadding(0,0,0,dp(6))})
  }
  fun button(name:String, action:()->Unit) { section.addView(Button(this).apply { text=name;isAllCaps=false;setOnClickListener{action()} }) }
  val preferences=prefs()
  form.addView(TextView(this).apply { text="Vishu Pet"; textSize=30f })
  form.addView(TextView(this).apply { text="पकड़ो, खिसकाओ, हिलाओ। मेनू के लिए देर तक दबाओ।";textSize=16f })
  card("होम स्क्रीन")
  button("Enable floating pet") {
   if(Settings.canDrawOverlays(this))startPet() else {
    pending=true
    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
   }
  }
  button("Hide pet"){stopService(Intent(this,FloatingPetService::class.java))}
  card("पेट, रंग और साइज़")
  section.addView(TextView(this).apply{text="पेट चुनें"})
  section.addView(Spinner(this).apply {
   adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,kinds)
   setSelection(preferences.getInt("pet_kind",1).coerceIn(kinds.indices))
   onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
    override fun onNothingSelected(parent:AdapterView<*>?){}
    override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) {
     if(preferences.getInt("pet_kind",1)!=position){preferences.edit().putInt("pet_kind",position).apply();Events.appearance?.invoke()}
    }
   }
  })
  section.addView(TextView(this).apply{text="रंग चुनें"})
  section.addView(Spinner(this).apply {
   adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("रंग 1","रंग 2","रंग 3","रंग 4"))
   setSelection(preferences.getInt("palette",0).coerceIn(0,3))
   onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
    override fun onNothingSelected(parent:AdapterView<*>?){}
    override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) {
     if(preferences.getInt("palette",0)!=position){preferences.edit().putInt("palette",position).apply();Events.appearance?.invoke()}
    }
   }
  })
  section.addView(TextView(this).apply{text="पेट का साइज़"})
  section.addView(Spinner(this).apply {
   contentDescription="पेट का साइज़"
   val sizes=listOf(78,100,128)
   adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("छोटा","सामान्य","बड़ा"))
   setSelection(sizes.indexOf(preferences.getInt("size_pct",100)).takeIf{it>=0}?:1)
   onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
    override fun onNothingSelected(parent:AdapterView<*>?){}
    override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long){
     val size=sizes[position]
     if(preferences.getInt("size_pct",100)!=size){preferences.edit().putInt("size_pct",size).apply();Events.appearance?.invoke()}
    }
   }
  })
  fun toggle(title:String,key:String,default:Boolean) {
   section.addView(Switch(this).apply{text=title;minimumHeight=dp(42);isChecked=preferences.getBoolean(key,default);setOnCheckedChangeListener{_,on->preferences.edit().putBoolean(key,on).apply()}})
  }
  fun preview(r:Reaction){
   val target=Events.pet
   if(target!=null)target(r) else Toast.makeText(this,"पहले floating pet चालू करो।",Toast.LENGTH_SHORT).show()
  }
  card("पेट की आवाज़")
  toggle("टच और रिएक्शन की हल्की आवाज़","touch_sound",true)
  card("अनलॉक ग्रीटिंग")
  toggle("अनलॉक पर पेट का हाय","unlock",true)
  toggle("बीप और आवाज़","unlock_sound",true)
  button("ग्रीटिंग सुनो"){preview(Reaction.HELLO)}
  card("बैटरी रिएक्शन")
  toggle("कम बैटरी का रिएक्शन","low",true)
  toggle("चार्जिंग का रिएक्शन","charge",true)
  toggle("100% चार्ज","full",true)
  toggle("चार्जर हटाया","unplug",true)
  card("मैसेज रिएक्शन")
  toggle("WhatsApp मैसेज का रिएक्शन","wa",true)
  toggle("Instagram DM का रिएक्शन","ig",true)
  button("Notification access"){startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))}
  permissionLabel=TextView(this).apply { textSize=14f;setPadding(0,dp(3),0,dp(5)) }
  section.addView(permissionLabel)
  section.addView(TextView(this).apply { text="मैसेज रिएक्शन के लिए Notification access वैकल्पिक है। ऐप सिर्फ़ ऐप का नाम और नोटिफिकेशन का प्रकार पहचानता है; मैसेज का टेक्स्ट नहीं पढ़ता।" })
  val scroll=ScrollView(this).apply{isFillViewport=true;addView(form)}
  scroll.setOnApplyWindowInsetsListener { v,ins->
   val b=ins.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
   v.setPadding(b.left,b.top,b.right,b.bottom); ins
  }
  setContentView(scroll)
 }
 override fun onSaveInstanceState(out:Bundle){out.putBoolean("pending",pending);super.onSaveInstanceState(out)}
 override fun onResume(){
  super.onResume()
  val granted=getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(android.content.ComponentName(this,MessageListener::class.java))
  permissionLabel.text=if(granted)"Notification access चालू है" else "Notification access बंद है"
  if(pending){pending=false;if(Settings.canDrawOverlays(this))startPet()}
 }
 private fun startPet(){startForegroundService(Intent(this,FloatingPetService::class.java))}
}

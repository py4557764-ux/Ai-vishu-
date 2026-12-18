package com.aivishu.app
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.*
import com.aivishu.app.pet.*
import com.aivishu.app.overlay.PetService

class MainActivity : Activity() {
 private fun dp(n:Int)=(n*resources.displayMetrics.density+0.5f).toInt()
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20),dp(24),dp(20),dp(24)); setBackgroundColor(0xFF101827.toInt()) }
 layout.addView(TextView(this).apply { text = "AI Vishu"; textSize = 34f })
 layout.addView(TextView(this).apply { text = "Your personal floating companion"; textSize = 16f; setTextColor(0xFFB7C8DE.toInt()) })
 layout.addView(Button(this).apply { text = "Enable floating pet"; setOnClickListener {
 if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
 else startForegroundService(Intent(this@MainActivity, PetService::class.java))
 } })
 layout.addView(Button(this).apply { text = "Hide pet"; setOnClickListener { stopService(Intent(this@MainActivity, PetService::class.java)) } })
 val prefs=PetPreferences(this)
 val picker=Spinner(this)
 picker.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,PetKind.values().map { it.face+" "+it.label })
 picker.setSelection(prefs.kind.ordinal)
 picker.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
 override fun onNothingSelected(parent:AdapterView<*>?) {}
 override fun onItemSelected(parent:AdapterView<*>?,view:android.view.View?,position:Int,id:Long) { prefs.kind=PetKind.values()[position] }
 }
 val preview=PetView(this,prefs.kind).apply { text=prefs.kind.face }
 layout.addView(preview,LinearLayout.LayoutParams(dp(120),dp(120)).apply { gravity=android.view.Gravity.CENTER_HORIZONTAL })
 layout.addView(picker)
 picker.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
 override fun onNothingSelected(parent:AdapterView<*>?) {}
 override fun onItemSelected(parent:AdapterView<*>?,view:android.view.View?,position:Int,id:Long) {
 prefs.kind=PetKind.values()[position]
 val index=layout.indexOfChild(picker)-1
 if(index>=0){layout.removeViewAt(index);layout.addView(PetView(this@MainActivity,prefs.kind).apply { text=prefs.kind.face },index,LinearLayout.LayoutParams(dp(120),dp(120)).apply { gravity=android.view.Gravity.CENTER_HORIZONTAL })}
 }
 }
 layout.addView(Switch(this).apply { text="Pet sounds"; isChecked=prefs.sound; setOnCheckedChangeListener { _,checked -> prefs.sound=checked } })
 layout.addView(Switch(this).apply { text="Idle pet motion"; isChecked=prefs.motion; setOnCheckedChangeListener { _,checked -> prefs.motion=checked; sendBroadcast(Intent("com.aivishu.app.PET_STATUS").setPackage(packageName).putExtra("state","Refresh")) } })
 layout.addView(TextView(this).apply { text="Pet menu: hold the pet. Drag in a circle or shake it, then release. For a different pet, hide and enable it again." })
 layout.addView(Button(this).apply { text="Enable torch permission"; setOnClickListener { requestPermissions(arrayOf(android.Manifest.permission.CAMERA),10) } })
 layout.addView(Button(this).apply { text="Voice commands"; setOnClickListener { startActivity(Intent(this@MainActivity,com.aivishu.app.voice.VoiceActivity::class.java)) } })
 layout.addView(Button(this).apply { text="Notification access"; setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } })
 layout.addView(Button(this).apply { text="Gemini settings"; setOnClickListener {
 val settings=com.aivishu.app.voice.KeyStoreSettings(this@MainActivity)
 val fields=LinearLayout(this@MainActivity).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(24),dp(12),dp(24),dp(12)) }
 val key=EditText(this@MainActivity).apply { hint="Gemini API key"; inputType=129; setText(settings.read()) }
 val model=EditText(this@MainActivity).apply { hint="Model ID"; setText(settings.model) }
 fields.addView(key);fields.addView(model)
 android.app.AlertDialog.Builder(this@MainActivity).setTitle("Gemini • online AI").setMessage("Unrecognized voice commands will be sent to Gemini when a key is saved. Clear the key to disable.").setView(fields).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_-> runCatching { settings.save(key.text.toString().trim());settings.model=model.text.toString().trim() }.onFailure { Toast.makeText(this@MainActivity,"Unable to save settings",Toast.LENGTH_SHORT).show() } }.show()
 } })
 for(i in 0 until layout.childCount){
 val child=layout.getChildAt(i)
 if(child is Button){child.minHeight=dp(48);child.isAllCaps=false;child.setTextColor(0xFFEAF2FF.toInt());child.background=android.graphics.drawable.GradientDrawable().apply{setColor(0xFF263B58.toInt());cornerRadius=dp(14).toFloat()};val lp=child.layoutParams as LinearLayout.LayoutParams;lp.topMargin=dp(8);lp.bottomMargin=dp(4);child.layoutParams=lp}
 }
 val scroll=ScrollView(this).apply { isFillViewport=true;addView(layout) }
 scroll.setOnApplyWindowInsetsListener { v,insets ->
 val bars=if(android.os.Build.VERSION.SDK_INT>=30) insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout()) else null
 if(bars!=null)v.setPadding(bars.left,bars.top,bars.right,bars.bottom) else v.setPadding(insets.systemWindowInsetLeft,insets.systemWindowInsetTop,insets.systemWindowInsetRight,insets.systemWindowInsetBottom)
 insets
 }
 setContentView(scroll)
 }
}

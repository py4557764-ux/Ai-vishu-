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
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48,64,48,48) }
 layout.addView(TextView(this).apply { text = "AI Vishu"; textSize = 34f })
 layout.addView(TextView(this).apply { text = "Your floating companion • Early prototype"; textSize = 16f })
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
 layout.addView(picker)
 layout.addView(Switch(this).apply { text="Pet sounds"; isChecked=prefs.sound; setOnCheckedChangeListener { _,checked -> prefs.sound=checked } })
 layout.addView(TextView(this).apply { text="Hide and enable the pet again to apply selection." })
 layout.addView(Button(this).apply { text="Enable torch permission"; setOnClickListener { requestPermissions(arrayOf(android.Manifest.permission.CAMERA),10) } })
 layout.addView(Button(this).apply { text="Voice commands"; setOnClickListener { startActivity(Intent(this@MainActivity,com.aivishu.app.voice.VoiceActivity::class.java)) } })
 layout.addView(Button(this).apply { text="Notification access"; setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } })
 layout.addView(Button(this).apply { text="Gemini settings"; setOnClickListener {
 val settings=com.aivishu.app.voice.KeyStoreSettings(this@MainActivity)
 val fields=LinearLayout(this@MainActivity).apply { orientation=LinearLayout.VERTICAL; setPadding(24,12,24,12) }
 val key=EditText(this@MainActivity).apply { hint="Gemini API key"; inputType=129; setText(settings.read()) }
 val model=EditText(this@MainActivity).apply { hint="Model ID"; setText(settings.model) }
 fields.addView(key);fields.addView(model)
 android.app.AlertDialog.Builder(this@MainActivity).setTitle("Gemini • online AI").setMessage("Unrecognized voice commands will be sent to Gemini when a key is saved. Clear the key to disable.").setView(fields).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_-> runCatching { settings.save(key.text.toString().trim());settings.model=model.text.toString().trim() }.onFailure { Toast.makeText(this@MainActivity,"Unable to save settings",Toast.LENGTH_SHORT).show() } }.show()
 } })
 setContentView(ScrollView(this).apply { addView(layout) })
 }
}

package com.aivishu.app.voice
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraCharacteristics
import android.media.AudioManager
import android.provider.Settings
import android.widget.Toast
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import java.util.Locale

class VoiceActivity: Activity() {
 private var tts:TextToSpeech?=null
 private var ready=false
 override fun onCreate(savedInstanceState:Bundle?) {
 super.onCreate(savedInstanceState)
 tts=TextToSpeech(this){ status -> ready=status==TextToSpeech.SUCCESS; if(ready) tts?.language=Locale("hi","IN") }
 setContentView(LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; addView(Button(this@VoiceActivity).apply { text="Speak again"; setOnClickListener { listen() } }); addView(Button(this@VoiceActivity).apply { text="Close"; setOnClickListener { finish() } }) })
 if(savedInstanceState==null) listen()
 }
 private fun listen(){
 try { startActivityForResult(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"hi-IN").putExtra(RecognizerIntent.EXTRA_PROMPT,"AI Vishu is listening"),42) } catch(e:Exception){ reply("Speech recognition unavailable") }
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
 super.onActivityResult(requestCode,resultCode,data)
 if(requestCode==42 && resultCode==RESULT_OK) execute(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty())
 }
 private fun execute(raw:String){
 val s=raw.lowercase(Locale.ROOT)
 try {
 when {
 listOf("torch","flashlight","टॉर्च","फ्लैशलाइट").any{s.contains(it)} -> {
 val cm=getSystemService(CameraManager::class.java)
 val id=cm.cameraIdList.firstOrNull{cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)==true} ?: error("No flash")
 val off=listOf("off","बंद","ऑफ","band").any{s.contains(it)}
 cm.setTorchMode(id,!off); reply(if(off) "टॉर्च बंद" else "टॉर्च चालू")
 }
 listOf("volume","वॉल्यूम","आवाज","आवाज़").any{s.contains(it)} -> {
 val am=getSystemService(AudioManager::class.java)
 val down=listOf("down","कम","घटा").any{s.contains(it)}
 am.adjustStreamVolume(AudioManager.STREAM_MUSIC,if(down) AudioManager.ADJUST_LOWER else AudioManager.ADJUST_RAISE,AudioManager.FLAG_SHOW_UI); reply("वॉल्यूम बदल दिया")
 }
 listOf("wifi","wi-fi","वाईफाई","वाई फाई").any{s.contains(it)} -> startActivity(Intent(Settings.Panel.ACTION_WIFI))
 listOf("youtube","यूट्यूब").any{s.contains(it)} -> launch("com.google.android.youtube")
 listOf("whatsapp","व्हाट्सएप","व्हाट्सऐप").any{s.contains(it)} -> launch("com.whatsapp")
 listOf("instagram","इंस्टाग्राम").any{s.contains(it)} -> launch("com.instagram.android")
 else -> askAI(raw)
 }
 } catch(e:Exception){reply("यह काम नहीं हो पाया")}
 }
 private fun askAI(raw:String){
 val settings=KeyStoreSettings(this)
 val key=settings.read()
 if(key.isBlank()){reply("Gemini settings में API key जोड़ें");return}
 if(raw.isBlank())return
 Toast.makeText(this,"Gemini is thinking…",Toast.LENGTH_SHORT).show()
 Thread {
 val result=runCatching { GeminiClient().ask(key,settings.model,"You are AI Vishu. Reply briefly in the user's language. Do not claim to execute phone commands. User: "+raw) }.getOrElse { "Gemini से जवाब नहीं मिला। API key, model और इंटरनेट जांचें।" }
 runOnUiThread { if(!isFinishing && !isDestroyed) reply(result) }
 }.start()
 }
 private fun launch(pkg:String){ val i=packageManager.getLaunchIntentForPackage(pkg); if(i!=null) startActivity(i) else reply("ऐप उपलब्ध नहीं है") }
 private fun reply(s:String){Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); if(ready) tts?.speak(s,TextToSpeech.QUEUE_FLUSH,null,"reply")}
 override fun onDestroy(){tts?.shutdown();super.onDestroy()}
}

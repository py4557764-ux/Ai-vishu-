package com.aivishu.app
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.*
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
 setContentView(layout)
 }
}

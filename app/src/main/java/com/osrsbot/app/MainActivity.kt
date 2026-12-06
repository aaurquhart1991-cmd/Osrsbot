package com.osrsbot.app
import android.app.Activity
import android.os.Bundle
import android.os.SystemClock
import android.widget.*
class MainActivity : Activity() {
 private var started = 0L
 private var elapsed = 0L
 private var count = 0
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,64,32,32) }
  val skills = Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Woodcutting","Mining","Fishing","Combat","Agility")) }
  val status = TextView(this).apply { text = "Ready • Resources: 0"; textSize = 20f }
  val timer = Chronometer(this)
  layout.addView(TextView(this).apply { text = "OSRS Task Assistant"; textSize = 26f })
  layout.addView(skills); layout.addView(status); layout.addView(timer)
  fun button(label: String, action: () -> Unit) { layout.addView(Button(this).apply { text = label; setOnClickListener { action() } }) }
  button("Start / resume") { if(started == 0L) { started = SystemClock.elapsedRealtime(); timer.base = started - elapsed; timer.start(); skills.isEnabled = false; status.text = "Active • Resources: $count" } }
  button("Pause") { if(started != 0L) { elapsed += SystemClock.elapsedRealtime() - started; started = 0L; timer.stop(); status.text = "Paused • Resources: $count" } }
  button("Record resource") { if(started != 0L) { count++; status.text = "Active • Resources: $count" } }
  button("Stop / reset") { started = 0L; elapsed = 0L; count = 0; timer.stop(); timer.base = SystemClock.elapsedRealtime(); skills.isEnabled = true; status.text = "Ready • Resources: 0" }
  button("Enable floating controls") { startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + packageName))) }
  button("Start screen capture") { startActivityForResult(getSystemService(android.media.projection.MediaProjectionManager::class.java).createScreenCaptureIntent(), 42) }
  button("Stop screen capture") { stopService(android.content.Intent(this,CaptureService::class.java)) }
  setContentView(ScrollView(this).apply { addView(layout) })
 }
 override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode == 42 && resultCode == RESULT_OK && data != null) startForegroundService(android.content.Intent(this,CaptureService::class.java).putExtra("result",resultCode).putExtra("data",data))
 }
}

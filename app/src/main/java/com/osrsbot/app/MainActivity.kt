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
  button("Import axe reference") { importReference(51) }
  button("Import logs reference") { importReference(52) }
  button("Import standing tree reference") { importReference(53) }
  button("Import second log reference") { importReference(55) }
  button("Import stump reference") { importReference(54) }
  button("Reference image status") {
   val names=listOf("axe","logs","logs2","tree","stump")
   val message=names.joinToString("\n") { name -> "$name: " + if(java.io.File(filesDir,"$name.png").exists()) "Imported" else "Missing" }
   android.app.AlertDialog.Builder(this).setTitle("Reference checklist").setMessage(message + "\n\nUse tightly cropped images from your landscape game screen. Restart capture after importing.").setPositiveButton("OK",null).show()
  }
  button("Select tree species") {
   val species=arrayOf("Normal","Oak","Willow","Maple","Yew","Magic","Redwood","Teak","Mahogany")
   val prefs=getSharedPreferences("tree_targets",MODE_PRIVATE)
   val selected=species.indexOf(prefs.getString("species","Normal")).coerceAtLeast(0)
   android.app.AlertDialog.Builder(this).setTitle("Woodcutting tree species").setSingleChoiceItems(species,selected) { dialog, which ->
    prefs.edit().putString("species",species[which]).apply()
    Toast.makeText(this,"Selected: "+species[which],Toast.LENGTH_SHORT).show()
    dialog.dismiss()
   }.setNegativeButton("Cancel",null).show()
  }
  button("Manage tree targets") {
   val prefs=getSharedPreferences("tree_targets",MODE_PRIVATE)
   val targets=prefs.getString("names","")!!.split("\n").filter { it.isNotBlank() }.toMutableList()
   val field=EditText(this).apply { hint="Tree label or landmark" }
   val panel=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; addView(field) }
   val list=TextView(this).apply { text=targets.joinToString("\n").ifBlank { "No saved targets" } }
   panel.addView(list)
   val add=Button(this).apply { text="Add target"; setOnClickListener {
    val name=field.text.toString().trim().replace("\n"," ").take(80)
    if(name.isNotBlank() && name !in targets && targets.size<20) { targets.add(name); prefs.edit().putString("names",targets.joinToString("\n")).apply(); list.text=targets.joinToString("\n"); field.text.clear() }
   } }
   panel.addView(add)
   val remove=Button(this).apply { text="Remove target"; setOnClickListener {
    if(targets.isNotEmpty()) android.app.AlertDialog.Builder(this@MainActivity).setItems(targets.toTypedArray()) { _, index -> targets.removeAt(index); prefs.edit().putString("names",targets.joinToString("\n")).apply(); list.text=targets.joinToString("\n").ifBlank { "No saved targets" } }.show()
   } }
   panel.addView(remove)
   var index=0
   panel.addView(Button(this).apply { text="Next target"; setOnClickListener { if(targets.isNotEmpty()) { index%=targets.size; Toast.makeText(this@MainActivity,targets[index],Toast.LENGTH_SHORT).show(); index++ } } })
   android.app.AlertDialog.Builder(this).setTitle("Manual tree targets").setView(panel).setPositiveButton("Done",null).show()
  }
  setContentView(ScrollView(this).apply { addView(layout) })
 }
 private fun importReference(code:Int) {
  startActivityForResult(android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).apply { type="image/*"; addCategory(android.content.Intent.CATEGORY_OPENABLE) },code)
 }
 override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
  super.onActivityResult(requestCode,resultCode,data)
  if(requestCode in 51..55 && resultCode == RESULT_OK) {
   val uri=data?.data ?: return
   val name=when(requestCode){51 -> "axe"; 52 -> "logs"; 53 -> "tree"; 55 -> "logs2"; else -> "stump"}
   val ok=runCatching {
    val bitmap=contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) } ?: error("Invalid image")
    try {
     require(bitmap.width in 1..256 && bitmap.height in 1..256)
     openFileOutput("$name.png",MODE_PRIVATE).use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)) }
    } finally { bitmap.recycle() }
   }.isSuccess
   Toast.makeText(this,if(ok) "Reference saved. Restart capture." else "Use a cropped image up to 256 pixels.",Toast.LENGTH_LONG).show()
   return
  }
  if(requestCode == 42 && resultCode == RESULT_OK && data != null) startForegroundService(android.content.Intent(this,CaptureService::class.java).putExtra("result",resultCode).putExtra("data",data))
 }
}

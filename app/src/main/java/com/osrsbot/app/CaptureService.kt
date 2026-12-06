package com.osrsbot.app
import android.app.*
import android.content.*
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
class CaptureService : Service() {
 private var projection: MediaProjection? = null
 private var display: VirtualDisplay? = null
 private var reader: ImageReader? = null
 private var overlay: LinearLayout? = null
 private var frames = 0L
 @Volatile private var paused = false
 @Volatile private var stopping = false
 private val worker = HandlerThread("CaptureAnalysis").apply { start() }
 private val analysisHandler = Handler(worker.looper)
 @Volatile private var inventoryMode = false
 private val references = mutableListOf<ItemRecognizer.Reference>()
 private var lastScan = 0L
 @Volatile private var sensitivity = 0.92f
 @Volatile private var scanInterval = 3000L
 @Volatile private var worldMode = false
 private val worldReferences = mutableMapOf<String,android.graphics.Bitmap>()
 private val tracker = SessionTracker()
 private fun scanItems(image: android.media.Image): String {
  if(references.isEmpty() && !worldMode) return "No reference images installed"
  val plane = image.planes[0]
  if(plane.pixelStride != 4) return "Unsupported capture format"
  val padded = android.graphics.Bitmap.createBitmap(plane.rowStride/4,image.height,android.graphics.Bitmap.Config.ARGB_8888)
  try {
   plane.buffer.rewind()
   padded.copyPixelsFromBuffer(plane.buffer)
   val frame = android.graphics.Bitmap.createBitmap(padded,0,0,image.width,image.height)
   try {
    if(worldMode) { val observations = ResourceRecognizer.inspect(frame,worldReferences["tree"],worldReferences["stump"],sensitivity); return if(worldReferences.isEmpty()) "Import tree references first" else if(observations.isEmpty()) "No confident resource match" else observations.joinToString("\n") { it.label + ": " + (it.similarity*100).toInt() + "%" } }
    val slots = ItemRecognizer.recognize(frame,references,sensitivity)
    if(slots.size != 28) return "Inventory scan requires landscape capture"
    val progress = tracker.update(slots,"logs")
    return ItemRecognizer.counts(slots).entries.joinToString("\n") { it.key + ": " + it.value } + "\nMatched slots: " + progress.recognized + "/28\nUnverified slots: " + progress.unknown + "\nObserved log increases: " + progress.observedIncreases + "\nSession: " + progress.seconds + "s\n" + if(progress.recognized == 28) "All 28 slots matched — verify manually" else "Unverified slots may be empty or other items"
   } finally { if(frame !== padded) frame.recycle() }
  } finally { padded.recycle() }
 }

 private var label: TextView? = null
 private val handler = Handler(Looper.getMainLooper())
 override fun onBind(intent: Intent?) = null
 override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
  if(intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
  if(projection != null) return START_NOT_STICKY
  scanInterval = getSharedPreferences("assistant",MODE_PRIVATE).getLong("scanInterval",3000L).coerceIn(3000L,10000L)
  val manager = getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("capture","Screen capture",NotificationManager.IMPORTANCE_LOW))
  val stop = PendingIntent.getService(this,1,Intent(this,CaptureService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
  startForeground(1,Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("OSRS Task Assistant").setContentText("Screen capture active locally").addAction(Notification.Action.Builder(null,"Stop",stop).build()).build())
  val data = intent?.getParcelableExtra<Intent>("data")
  if(data == null) { stopSelf(); return START_NOT_STICKY }
  try {
   for(name in listOf("axe","logs","logs2")) {
    runCatching { (if(java.io.File(filesDir,"$name.png").exists()) openFileInput("$name.png") else assets.open("references/$name.png")).use { stream -> android.graphics.BitmapFactory.decodeStream(stream)?.let { references.add(ItemRecognizer.Reference(if(name=="logs2") "logs" else name,it)) } } }
   }
   for(name in listOf("tree","stump")) { runCatching { openFileInput("$name.png").use { stream -> android.graphics.BitmapFactory.decodeStream(stream)?.let { worldReferences[name]=it } } } }
   projection = getSystemService(MediaProjectionManager::class.java).getMediaProjection(intent.getIntExtra("result",0),data)
   projection?.registerCallback(object: MediaProjection.Callback(){ override fun onStop(){ stopSelf() } },handler)
   val wm = getSystemService(WindowManager::class.java)
   val metrics = android.util.DisplayMetrics()
   wm.defaultDisplay.getRealMetrics(metrics)
   reader = ImageReader.newInstance(metrics.widthPixels,metrics.heightPixels,PixelFormat.RGBA_8888,2)
   reader?.setOnImageAvailableListener({ source ->
    if(!stopping) runCatching {
     source.acquireLatestImage()?.use { image ->
      val now = SystemClock.elapsedRealtime()
      if(!paused && now-lastScan>=scanInterval) {
       lastScan=now
       frames++
       val summary=FrameAnalyzer.analyze(image)
       val result=if(inventoryMode || worldMode) runCatching { scanItems(image) }.getOrDefault("Recognition unavailable") else ""
       val message="Scan: $frames\nGreen: ${summary.greenPercent}%\nGray: ${summary.grayPercent}%\nBlue: ${summary.bluePercent}%\n$result"
       handler.post { if(!stopping && !paused) label?.text=message }
      }
     }
    }
   },analysisHandler)
   display = projection?.createVirtualDisplay("Local capture",metrics.widthPixels,metrics.heightPixels,metrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,handler)
   if(Settings.canDrawOverlays(this)) {
    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(0xdd222222.toInt()) }
    label = TextView(this).apply { text = "Capture active"; setTextColor(-1) }
    panel.addView(label)
    panel.addView(Button(this).apply { text = "World scan off"; setOnClickListener { worldMode = !worldMode; text = if(worldMode) "World scan on" else "World scan off" } })
    panel.addView(Button(this).apply { text = "Inventory off"; setOnClickListener { inventoryMode = !inventoryMode; analysisHandler.post { tracker.resetBaseline() }; text = if(inventoryMode) "Inventory on" else "Inventory off" } })
    panel.addView(Button(this).apply { text = "Pause"; setOnClickListener { paused = !paused; analysisHandler.post { tracker.resetBaseline() }; text = if(paused) "Resume" else "Pause"; label?.text = if(paused) "Paused" else "Capture active" } })
    panel.addView(Button(this).apply { text = "Stop"; setOnClickListener { stopSelf() } })
    val params = WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END; x = metrics.widthPixels / 2; y = 8 }
    val header = TextView(this).apply { text = "Assistant · Drag"; setTextColor(-1); setPadding(12,16,12,16) }
    panel.addView(header,0)
    val interval = Button(this).apply { text = "Scan: " + scanInterval/1000 + "s"; setOnClickListener { scanInterval = when(scanInterval) { 3000L -> 5000L; 5000L -> 10000L; else -> 3000L }; getSharedPreferences("assistant",MODE_PRIVATE).edit().putLong("scanInterval",scanInterval).apply(); text = "Scan: " + scanInterval/1000 + "s" } }
    panel.addView(interval)
    panel.addView(Button(this).apply { text = "Match: 92%"; setOnClickListener { sensitivity = when(sensitivity) { 0.92f -> 0.96f; 0.96f -> 0.88f; else -> 0.92f }; text = "Match: " + kotlin.math.round(sensitivity*100).toInt() + "%"; analysisHandler.post { tracker.resetBaseline() } } })
    val collapse = Button(this).apply { text = "Collapse" }
    panel.addView(collapse,1)
    collapse.setOnClickListener {
     val hide = collapse.text == "Collapse"
     for(i in 2 until panel.childCount) panel.getChildAt(i).visibility = if(hide) View.GONE else View.VISIBLE
     collapse.text = if(hide) "Expand" else "Collapse"
    }
    var initialX=0; var initialY=0; var touchX=0f; var touchY=0f
    header.setOnTouchListener { _, event ->
     when(event.actionMasked) {
      MotionEvent.ACTION_DOWN -> { initialX=params.x; initialY=params.y; touchX=event.rawX; touchY=event.rawY; true }
      MotionEvent.ACTION_MOVE -> { params.x=(initialX-(event.rawX-touchX).toInt()).coerceIn(0,maxOf(0,metrics.widthPixels-panel.width)); params.y=(initialY+(event.rawY-touchY).toInt()).coerceIn(0,maxOf(0,metrics.heightPixels-panel.height)); wm.updateViewLayout(panel,params); true }
      MotionEvent.ACTION_UP -> true
      else -> false
     }
    }
    val density = resources.displayMetrics.density
    fun dp(n:Int) = (n*density).toInt()
    params.width = dp(150)
    for(i in 0 until panel.childCount) {
     val child = panel.getChildAt(i)
     if(child is TextView) { child.textSize = 11f; child.setPadding(dp(3),dp(2),dp(3),dp(2)) }
     if(child is Button) {
      child.isAllCaps = false
      child.minimumHeight = 0
      child.minHeight = 0
      child.minimumWidth = 0
      child.minWidth = 0
      child.layoutParams = LinearLayout.LayoutParams(-1,dp(32))
     }
    }
    panel.setPadding(dp(3),dp(3),dp(3),dp(3))
    wm.addView(panel,params); overlay = panel
   }
  } catch(e: Exception) { stopSelf() }
  return START_NOT_STICKY
 }
 override fun onDestroy() {
  stopping = true
  reader?.setOnImageAvailableListener(null,null)
  overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }; overlay = null
  display?.release(); projection?.stop(); projection = null
  analysisHandler.post { reader?.close(); worldReferences.values.forEach { it.recycle() }; worldReferences.clear(); references.forEach { it.bitmap.recycle() }; references.clear(); worker.quitSafely() }
  super.onDestroy()
 }
}

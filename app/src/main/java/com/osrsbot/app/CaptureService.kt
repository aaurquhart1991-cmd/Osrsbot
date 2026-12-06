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
 private var paused = false
 private var inventoryMode = false
 private var label: TextView? = null
 private val handler = Handler(Looper.getMainLooper())
 override fun onBind(intent: Intent?) = null
 override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
  if(intent?.action == "stop") { stopSelf(); return START_NOT_STICKY }
  if(projection != null) return START_NOT_STICKY
  val manager = getSystemService(NotificationManager::class.java)
  manager.createNotificationChannel(NotificationChannel("capture","Screen capture",NotificationManager.IMPORTANCE_LOW))
  val stop = PendingIntent.getService(this,1,Intent(this,CaptureService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE)
  startForeground(1,Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("OSRS Task Assistant").setContentText("Screen capture active locally").addAction(Notification.Action.Builder(null,"Stop",stop).build()).build())
  val data = intent?.getParcelableExtra<Intent>("data")
  if(data == null) { stopSelf(); return START_NOT_STICKY }
  try {
   projection = getSystemService(MediaProjectionManager::class.java).getMediaProjection(intent.getIntExtra("result",0),data)
   projection?.registerCallback(object: MediaProjection.Callback(){ override fun onStop(){ stopSelf() } },handler)
   val wm = getSystemService(WindowManager::class.java)
   val metrics = android.util.DisplayMetrics()
   wm.defaultDisplay.getRealMetrics(metrics)
   reader = ImageReader.newInstance(metrics.widthPixels,metrics.heightPixels,PixelFormat.RGBA_8888,2)
   reader?.setOnImageAvailableListener({ source -> source.acquireLatestImage()?.use { if(!paused) { frames++; if(frames % 30L == 1L) { val summary = FrameAnalyzer.analyze(it); val slots = if(inventoryMode) InventoryAnalyzer.sample(it) else emptyList(); label?.text = "Frames: $frames\nGreen: ${summary.greenPercent}%\nGray: ${summary.grayPercent}%\nBlue: ${summary.bluePercent}%" + if(inventoryMode) "\nSlots sampled: ${slots.size}\nMean contrast: ${slots.map { s -> s.contrast }.average().toInt()}" else "" } } } },handler)
   display = projection?.createVirtualDisplay("Local capture",metrics.widthPixels,metrics.heightPixels,metrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,handler)
   if(Settings.canDrawOverlays(this)) {
    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8,8,8,8); setBackgroundColor(0xdd222222.toInt()) }
    label = TextView(this).apply { text = "Capture active"; setTextColor(-1) }
    panel.addView(label)
    panel.addView(Button(this).apply { text = "Inventory scan off"; setOnClickListener { inventoryMode = !inventoryMode; text = if(inventoryMode) "Inventory scan on" else "Inventory scan off" } })
    panel.addView(Button(this).apply { text = "Pause"; setOnClickListener { paused = !paused; text = if(paused) "Resume" else "Pause"; label?.text = if(paused) "Paused" else "Capture active" } })
    panel.addView(Button(this).apply { text = "Stop"; setOnClickListener { stopSelf() } })
    val params = WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END; y = 100 }
    wm.addView(panel,params); overlay = panel
   }
  } catch(e: Exception) { stopSelf() }
  return START_NOT_STICKY
 }
 override fun onDestroy() {
  overlay?.let { getSystemService(WindowManager::class.java).removeView(it) }; overlay = null
  display?.release(); reader?.close(); projection?.stop(); projection = null
  super.onDestroy()
 }
}

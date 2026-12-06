package com.osrsbot.app
import android.media.Image
object FrameAnalyzer {
 data class Summary(val greenPercent: Int, val grayPercent: Int, val bluePercent: Int)
 fun analyze(image: Image): Summary {
  val plane = image.planes[0]
  val buffer = plane.buffer
  var green = 0; var gray = 0; var blue = 0; var total = 0
  for(y in image.height/8 until image.height*7/8 step 16) {
   for(x in image.width/8 until image.width*7/8 step 16) {
    val i = y*plane.rowStride + x*plane.pixelStride
    if(i+2 >= buffer.limit()) continue
    val r = buffer.get(i).toInt() and 255
    val g = buffer.get(i+1).toInt() and 255
    val b = buffer.get(i+2).toInt() and 255
    if(g > r+18 && g > b+18) green++
    if(maxOf(r,g,b)-minOf(r,g,b)<20 && r in 55..210) gray++
    if(b > r+20 && b > g+12) blue++
    total++
   }
  }
  return Summary(green*100/maxOf(total,1),gray*100/maxOf(total,1),blue*100/maxOf(total,1))
 }
}

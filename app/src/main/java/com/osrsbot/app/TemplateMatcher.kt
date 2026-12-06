package com.osrsbot.app
import android.graphics.Bitmap
import android.graphics.Rect
object TemplateMatcher {
 data class Match(val bounds: Rect, val similarity: Float)
 fun find(frame: Bitmap, template: Bitmap, region: Rect = Rect(0,0,frame.width,frame.height), threshold: Float = 0.85f): Match? {
  val w = template.width; val h = template.height
  val area = Rect(region)
  if(!area.intersect(0,0,frame.width,frame.height) || w > area.width() || h > area.height()) return null
  val step = maxOf(1,minOf(w,h)/8)
  val sample = maxOf(1,minOf(w,h)/12)
  val stride = area.width()
  val pixels = IntArray(stride*area.height())
  frame.getPixels(pixels,0,stride,area.left,area.top,stride,area.height())
  val reference = IntArray(w*h)
  template.getPixels(reference,0,w,0,0,w,h)
  var best: Match? = null
  for(y in area.top..(area.bottom-h) step step) {
   for(x in area.left..(area.right-w) step step) {
    var error = 0L; var count = 0
    for(ty in 0 until h step sample) for(tx in 0 until w step sample) {
     val a = reference[ty*w+tx]
     if((a ushr 24)<128) continue
     val b = pixels[(y+ty-area.top)*stride+x+tx-area.left]
     error += kotlin.math.abs((a shr 16 and 255)-(b shr 16 and 255)) + kotlin.math.abs((a shr 8 and 255)-(b shr 8 and 255)) + kotlin.math.abs((a and 255)-(b and 255))
     count++
    }
    if(count < 8) continue
    val score = 1f-error.toFloat()/(count*765f)
    if(score >= threshold && score > (best?.similarity ?: -1f)) best = Match(Rect(x,y,x+w,y+h),score)
   }
  }
  return best
 }
}

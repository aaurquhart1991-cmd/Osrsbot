package com.osrsbot.app
import android.graphics.Rect
import android.graphics.Point
object MobileLayout {
 const val referenceWidth = 1536
 const val referenceHeight = 709
 private fun rect(w:Int,h:Int,l:Int,t:Int,r:Int,b:Int) = Rect(l*w/referenceWidth,t*h/referenceHeight,r*w/referenceWidth,b*h/referenceHeight)
 fun inventory(w:Int,h:Int) = rect(w,h,1115,322,1394,700)
 fun minimap(w:Int,h:Int) = rect(w,h,1280,12,1515,250)
 fun chat(w:Int,h:Int) = rect(w,h,135,15,770,215)
 fun worldSample(w:Int,h:Int) = rect(w,h,440,215,1100,690)
 fun slot(w:Int,h:Int,index:Int): Point {
  require(index in 0..27)
  return Point(((1167+(index%4)*58.5)*w/referenceWidth).toInt(),((365+(index/4)*50.5)*h/referenceHeight).toInt())
 }
}

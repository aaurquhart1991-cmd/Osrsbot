package com.osrsbot.app
import android.graphics.Bitmap
import android.graphics.Rect
object ItemRecognizer {
 data class Reference(val name:String,val bitmap:Bitmap)
 data class Slot(val index:Int,val name:String?,val similarity:Float)
 fun recognize(frame:Bitmap,references:List<Reference>,threshold:Float=0.92f):List<Slot> {
  if(frame.width<=frame.height) return emptyList()
  return (0..27).map { index ->
   val p=MobileLayout.slot(frame.width,frame.height,index)
   val rx=maxOf(1,frame.width*28/1536)
   val ry=maxOf(1,frame.height*24/709)
   val region=Rect(p.x-rx,p.y-ry,p.x+rx,p.y+ry)
   var name:String?=null
   var score=0f
   for(ref in references) {
    val w=maxOf(1,ref.bitmap.width*frame.width/1536)
    val h=maxOf(1,ref.bitmap.height*frame.height/709)
    val scaled=Bitmap.createScaledBitmap(ref.bitmap,w,h,true)
    val match=try { TemplateMatcher.find(frame,scaled,region,threshold) } finally { if(scaled!==ref.bitmap) scaled.recycle() }
    if(match!=null && match.similarity>score) { name=ref.name; score=match.similarity }
   }
   Slot(index,name,score)
  }
 }
 fun counts(slots:List<Slot>):Map<String,Int> = slots.mapNotNull { it.name }.groupingBy { it }.eachCount()
}

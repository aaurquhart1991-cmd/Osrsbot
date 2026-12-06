package com.osrsbot.app
import android.graphics.Bitmap
object ResourceRecognizer {
 data class Observation(val label:String,val similarity:Float)
 fun inspect(frame:Bitmap,standing:Bitmap?,stump:Bitmap?,threshold:Float=0.92f):List<Observation> {
  if(frame.width<=frame.height) return emptyList()
  val region=MobileLayout.worldSample(frame.width,frame.height)
  return listOf("Standing tree" to standing,"Tree stump" to stump).mapNotNull { (name,reference) ->
   if(reference==null) return@mapNotNull null
   val scaled=Bitmap.createScaledBitmap(reference,maxOf(1,reference.width*frame.width/1536),maxOf(1,reference.height*frame.height/709),true)
   try { TemplateMatcher.find(frame,scaled,region,threshold)?.let { Observation(name,it.similarity) } }
   finally { if(scaled!==reference) scaled.recycle() }
  }
 }
}

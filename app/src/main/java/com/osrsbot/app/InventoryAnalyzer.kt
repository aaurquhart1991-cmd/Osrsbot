package com.osrsbot.app
import android.media.Image
object InventoryAnalyzer {
 data class SlotSample(val index:Int,val contrast:Float)
 fun sample(image:Image): List<SlotSample> {
  if(image.width <= image.height) return emptyList()
  val plane=image.planes[0]; val buffer=plane.buffer
  val radius=maxOf(2,image.width*12/1536)
  return (0..27).map { index ->
   val p=MobileLayout.slot(image.width,image.height,index)
   var sum=0.0; var squared=0.0; var n=0
   for(y in maxOf(0,p.y-radius)..minOf(image.height-1,p.y+radius) step 2)
    for(x in maxOf(0,p.x-radius)..minOf(image.width-1,p.x+radius) step 2) {
     val offset=y*plane.rowStride+x*plane.pixelStride
     if(offset+2>=buffer.limit()) continue
     val v=((buffer.get(offset).toInt() and 255)+(buffer.get(offset+1).toInt() and 255)+(buffer.get(offset+2).toInt() and 255))/3.0
     sum+=v; squared+=v*v; n++
    }
   val mean=sum/maxOf(n,1)
   SlotSample(index,kotlin.math.sqrt(maxOf(0.0,squared/maxOf(n,1)-mean*mean)).toFloat())
  }
 }
}

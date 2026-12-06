package com.osrsbot.app
import android.os.SystemClock
class SessionTracker {
 private val started = SystemClock.elapsedRealtime()
 private var previous: Int? = null
 private var increases = 0
 data class Progress(val seconds:Long,val observedIncreases:Int,val recognized:Int,val unknown:Int)
 fun update(slots:List<ItemRecognizer.Slot>,resource:String):Progress {
  val current=slots.count { it.name==resource }
  val old=previous
  if(old!=null && current>old) increases+=current-old
  previous=current
  return Progress((SystemClock.elapsedRealtime()-started)/1000,increases,slots.count { it.name!=null },slots.count { it.name==null })
 }
 fun resetBaseline(){ previous=null }
}

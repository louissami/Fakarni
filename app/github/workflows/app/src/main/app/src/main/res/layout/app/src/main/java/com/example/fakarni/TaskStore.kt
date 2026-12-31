package com.example.fakarni
import android.app.*
import android.content.*
import org.json.*
import java.util.*

data class Task(val id:Int,val title:String,val time:Long,val repeat:Boolean)

object TaskStore {
    fun save(ctx:Context,tasks:List<Task>){
        val arr=JSONArray()
        tasks.forEach{ arr.put(JSONObject().put("id",it.id).put("title",it.title).put("time",it.time).put("repeat",it.repeat)) }
        ctx.getSharedPreferences("tasks",0).edit().putString("data",arr.toString()).apply()
    }
    fun load(ctx:Context):MutableList<Task>{
        val s=ctx.getSharedPreferences("tasks",0).getString("data","[]")!!
        val arr=JSONArray(s); val list=mutableListOf<Task>()
        for(i in 0 until arr.length()){ val o=arr.getJSONObject(i)
            list.add(Task(o.getInt("id"),o.getString("title"),o.getLong("time"),o.getBoolean("repeat"))) }
        return list
    }
    fun schedule(ctx:Context,t:Task){
        val am=ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent=Intent(ctx,AlarmReceiver::class.java)
            .putExtra("title",t.title).putExtra("id",t.id).putExtra("repeat",t.repeat)
        val pi=PendingIntent.getBroadcast(ctx,t.id,intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t.time,pi)
    }
    fun cancel(ctx:Context,id:Int){
        val am=ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi=PendingIntent.getBroadcast(ctx,id,Intent(ctx,AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
    }
    fun getToneUri(ctx:Context):android.net.Uri{
        val tone=ctx.getSharedPreferences("settings",0).getString("tone","alarm")
        return when(tone){
            "ringtone" -> android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
            "notification" -> android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            else -> android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
        }
    }
    fun parse(text:String):Pair<Long,Boolean>{
        var s=text.replace(Regex("[٠-٩]")){ "٠١٢٣٤٥٦٧٨٩".indexOf(it.value).toString() }
        val cal=Calendar.getInstance(); val repeat=s.contains("كل يوم")
        Regex("بعد (\\d+) (دقيقة|دقائق|دقايق)").find(s)?.let{
            return System.currentTimeMillis()+it.groupValues[1].toLong()*60000 to false }
        Regex("بعد (\\d+) (ساعة|ساعات)").find(s)?.let{
            return System.currentTimeMillis()+it.groupValues[1].toLong()*3600000 to false }
        if(s.contains("بعد بكرة")) cal.add(Calendar.DAY_OF_YEAR,2)
        else if(s.contains("بكرة")||s.contains("غدا")) cal.add(Calendar.DAY_OF_YEAR,1)
        val m=Regex("الساعة (\\d+)").find(s)
        if(m!=null){
            var h=m.groupValues[1].toInt()
            val min=if(s.contains("ونص"))30 else 0
            if(Regex("العصر|المغرب|بالليل|مساء").containsMatchIn(s) && h<12) h+=12
            cal.set(Calendar.HOUR_OF_DAY,h); cal.set(Calendar.MINUTE,min); cal.set(Calendar.SECOND,0)
            if(cal.timeInMillis<System.currentTimeMillis() && !s.contains("بكرة")) cal.add(Calendar.DAY_OF_YEAR,1)
        } else cal.add(Calendar.MINUTE,1)
        return cal.timeInMillis to repeat
    }
    fun clean(s:String)=s.replace(Regex("فكرني|كل يوم|بكرة|النهاردة|اليوم|بعد \\d+ (دقيقة|دقائق|ساعة|ساعات)|الساعة \\d+( ونص)?( الصبح| العصر| بالليل)?"),"").trim().ifEmpty{s}
}

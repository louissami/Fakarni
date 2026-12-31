package com.example.fakarni
import android.app.*
import android.content.*
import android.media.*
import android.os.*
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import java.util.*

class AlarmReceiver:BroadcastReceiver(){
    override fun onReceive(ctx:Context,intent:Intent){
        val title=intent.getStringExtra("title")?:"مهمة"
        val id=intent.getIntExtra("id",0)
        val repeat=intent.getBooleanExtra("repeat",false)

        if(intent.action=="SNOOZE"){
            TaskStore.schedule(ctx,Task(id,title,System.currentTimeMillis()+5*60000,false))
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(id)
            return
        }
        val snoozePi=PendingIntent.getBroadcast(ctx,id+9999,
            Intent(ctx,AlarmReceiver::class.java).apply{action="SNOOZE";putExtra("title",title);putExtra("id",id)},
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val nm=ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(
            NotificationChannel("alarm","Alarms",NotificationManager.IMPORTANCE_HIGH))
        nm.notify(id,NotificationCompat.Builder(ctx,"alarm")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("⏰ فكرني").setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true)
            .addAction(android.R.drawable.ic_lock_idle_alarm,"غفوة 5 دقائق",snoozePi)
            .build())

        val player=MediaPlayer().apply{
            setDataSource(ctx,TaskStore.getToneUri(ctx))
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
            prepare(); start()
        }
        Handler(Looper.getMainLooper()).postDelayed({ try{player.stop()}catch(e:Exception){} },8000)

        var tts:TextToSpeech?=null
        tts=TextToSpeech(ctx){ if(it==TextToSpeech.SUCCESS){
            tts?.language=Locale("ar","EG")
            tts?.speak("تذكير: $title",TextToSpeech.QUEUE_FLUSH,null,"1") } }

        if(repeat) TaskStore.load(ctx).find{it.id==id}?.let{
            TaskStore.schedule(ctx,it.copy(time=it.time+86400000)) }
    }
}
class BootReceiver:BroadcastReceiver(){
    override fun onReceive(ctx:Context,i:Intent){
        TaskStore.load(ctx).filter{it.time>System.currentTimeMillis()}
            .forEach{ TaskStore.schedule(ctx,it) }
    }
}

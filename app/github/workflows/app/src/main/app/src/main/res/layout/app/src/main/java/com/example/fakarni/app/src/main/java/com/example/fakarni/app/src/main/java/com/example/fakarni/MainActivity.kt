package com.example.fakarni
import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.media.RingtoneManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class MainActivity:AppCompatActivity(){
    lateinit var input:EditText
    lateinit var listView:ListView
    var tasks=mutableListOf<Task>()

    override fun onCreate(b:Bundle?){ super.onCreate(b); setContentView(R.layout.activity_main)
        input=findViewById(R.id.input); listView=findViewById(R.id.listView)
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO,Manifest.permission.POST_NOTIFICATIONS),1)

        val tones=arrayOf("جرس كلاسيكي - Alarm","منبه صباحي - Ringtone","نغمة هادئة - Notification")
        val keys=arrayOf("alarm","ringtone","notification")
        val spinner=findViewById<Spinner>(R.id.toneSpinner)
        spinner.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,tones)
        val prefs=getSharedPreferences("settings",0)
        spinner.setSelection(keys.indexOf(prefs.getString("tone","alarm")).coerceAtLeast(0))
        spinner.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(p:AdapterView<*>?,v:View?,pos:Int,id:Long){
                prefs.edit().putString("tone",keys[pos]).apply() }
            override fun onNothingSelected(p:AdapterView<*>?){}
        }
        findViewById<Button>(R.id.testToneBtn).setOnClickListener{
            RingtoneManager.getRingtone(this,TaskStore.getToneUri(this)).play() }

        findViewById<Button>(R.id.voiceBtn).setOnClickListener{
            val i=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ar-EG") }
            startActivityForResult(i,100)
        }
        findViewById<Button>(R.id.addBtn).setOnClickListener{ addTask() }

        listView.setOnItemLongClickListener{ _,_,pos,_ ->
            val task=tasks[pos]
            AlertDialog.Builder(this).setTitle("حذف المهمة؟").setMessage(task.title)
                .setPositiveButton("احذف"){_,_->
                    TaskStore.cancel(this,task.id)
                    tasks.removeAt(pos); TaskStore.save(this,tasks); render() }
                .setNegativeButton("إلغاء",null).show()
            true
        }
        render()
    }
    fun addTask(){
        val txt=input.text.toString().trim(); if(txt.isEmpty()) return
        val (time,repeat)=TaskStore.parse(txt)
        val task=Task((System.currentTimeMillis()%100000).toInt(),TaskStore.clean(txt),time,repeat)
        tasks=TaskStore.load(this); tasks.add(task); TaskStore.save(this,tasks)
        TaskStore.schedule(this,task)
        Toast.makeText(this,"اتحفظت: ${task.title}",Toast.LENGTH_LONG).show()
        input.text.clear(); render()
    }
    fun render(){
        tasks=TaskStore.load(this).sortedBy{it.time}.toMutableList()
        val fmt=SimpleDateFormat("dd/MM hh:mm a",Locale("ar","EG"))
        val items=tasks.map{"${it.title}\n${fmt.format(Date(it.time))} ${if(it.repeat)"- كل يوم" else ""}\n(اضغط مطولاً للحذف)"}
        listView.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,items)
    }
    override fun onActivityResult(req:Int,res:Int,data:Intent?){
        super.onActivityResult(req,res,data)
        if(req==100 && res==RESULT_OK){
            input.setText(data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0))
            addTask()
        }
    }
}

package com.spectech.aura;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import java.util.*;

public class AuraService extends Service {
    SpeechRecognizer sr; TextToSpeech tts; boolean awaiting=false, ready=false;
    Handler h=new Handler(Looper.getMainLooper());

    public IBinder onBind(Intent i){return null;}

    public void onCreate(){
        super.onCreate();
        NotificationChannel ch=new NotificationChannel("aura","Aura",NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n=new Notification.Builder(this,"aura")
            .setContentTitle("Aura").setContentText("Listening...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).build();
        if(Build.VERSION.SDK_INT>=29) startForeground(1,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        else startForeground(1,n);
        tts=new TextToSpeech(this,s->{ready=s==TextToSpeech.SUCCESS; if(ready)tts.setLanguage(Locale.US);});
        sr=SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(new RecognitionListener(){
            public void onResults(Bundle b){handle(b); restart(300);}
            public void onError(int e){restart(600);}
            public void onReadyForSpeech(Bundle b){}
            public void onBeginningOfSpeech(){}
            public void onRmsChanged(float v){}
            public void onBufferReceived(byte[] b){}
            public void onEndOfSpeech(){} public void onPartialResults(Bundle b){}           public void onPartialResults(Bundle b){}
            public void onEvent(int t,Bundle b){}
        });
        listen();
    }
    void listen(){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-KE");
        try{sr.startListening(i);}catch(Exception e){restart(1000);}
    }
    void restart(long d){h.postDelayed(()->{try{sr.cancel();}catch(Exception e){} listen();},d);}
    void handle(Bundle b){
        ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if(r==null||r.isEmpty())return;
        String s=r.get(0).toLowerCase().trim();
        if(awaiting){awaiting=false; command(s); return;}
        int p=s.indexOf("aura");
        if(p<0)return;
        String rest=s.substring(p+4).trim().replaceAll("^[, ]+","");
        if(rest.isEmpty()){awaiting=true; say("Yes?");}
        else command(rest);
    }
    void command(String s){
        if(s.contains("play music")){
            say("Playing music"); openApp("music"); return;
        }
        if(s.startsWith("open ")){openApp(s.substring(5).trim()); return;}
        if(s.contains("time")){
            say("It is "+new java.text.SimpleDateFormat("h:mm a").format(new Date()));
            return;
        }
        if(s.contains("hello")||s.contains("habari")){say("Habari"); return;}
        say("Sawa");
    }
    void openApp(String name){
        PackageManager pm=getPackageManager();
        Intent main=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for(ResolveInfo ri:pm.queryIntentActivities(main,0)){
            String label=ri.loadLabel(pm).toString().toLowerCase();
            if(label.contains(name)||name.contains(label)){
                say("Opening "+ri.loadLabel(pm));
                Intent i=pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);}
                return;
            }
        }
        say("I cannot find "+name);
    }
    void say(String s){if(ready)tts.speak(s,TextToSpeech.QUEUE_FLUSH,null,"aura");}
    public int onStartCommand(Intent i,int f,int id){return START_STICKY;}
    public void onDestroy(){
        try{sr.destroy(); tts.shutdown();}catch(Exception e){}
        super.onDestroy();
    }
}

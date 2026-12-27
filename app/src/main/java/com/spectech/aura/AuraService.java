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
            public void onEndOfSpeech(){}
            public void on

package com.spectech.aura;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private TextView youText, auraText, statusText;
    private Button talkBtn;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean listening = false, wantListening = false;
    private final Handler handler = new Handler();
    private final Map<String,String> apps = new HashMap<>();

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent overlay = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(overlay);
        } else {
            startService(new Intent(this, BubbleService.class));
        }
        apps.put("whatsapp","com.whatsapp");
        apps.put("tiktok","com.zhiliaoapp.musically");
        apps.put("tik tok","com.zhiliaoapp.musically");
        apps.put("google","com.google.android.googlequicksearchbox");
        apps.put("chrome","com.android.chrome");
        apps.put("youtube","com.google.android.youtube");
        apps.put("facebook","com.facebook.katana");
        apps.put("instagram","com.instagram.android");
        apps.put("telegram","org.telegram.messenger");
        apps.put("maps","com.google.android.apps.maps");
        apps.put("gmail","com.google.android.gm");
        apps.put("play store","com.android.vending");
        apps.put("settings","com.android.settings");
        apps.put("camera","com.android.camera");
        apps.put("photos","com.google.android.apps.photos");
        apps.put("gallery","com.google.android.apps.photos");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.rgb(5,10,25));
        root.setPadding(50,50,50,50);

        TextView title = new TextView(this);
        title.setText("AURA");
        title.setTextColor(Color.CYAN);
        title.setTextSize(36);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        statusText = makeText("Tap orb, then speak");
        youText = makeText("You: ");
        auraText = makeText("Aura: I am ready");
        root.addView(statusText);
        root.addView(youText);
        root.addView(auraText);

        talkBtn = new Button(this);
        talkBtn.setText("🎙 TAP TO TALK");
        talkBtn.setTextSize(20);
        talkBtn.setOnClickListener(v -> {
            wantListening = true;
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            } else startListening();
        });
        root.addView(talkBtn);
        setContentView(root);
        tts = new TextToSpeech(this, this);
    }

    private TextView makeText(String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(18);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0,25,0,25);
        return tv;
    }

    @Override public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US);
    }

    private void speak(String text) {
        auraText.setText("Aura: " + text);
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aura");
    }

    private void startListening() {
        if (listening) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("Speech recognition is not available on this phone");
            return;
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) { statusText.setText("Listening... speak now"); }
                public void onResults(Bundle b) {
                    listening = false;
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (r != null && !r.isEmpty()) handle(r.get(0));
                    restart();
                }
                public void onError(int e) {
                    listening = false;
                    statusText.setText("Did not hear you, listening again...");
                    restart();
                }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() { statusText.setText("Thinking..."); }
                public void onPartialResults(Bundle b) {}
                public void onEvent(int t, Bundle p) {}
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        try { recognizer.startListening(i); listening = true; }
        catch (Exception e) { listening = false; restart(); }
    }

    private void restart() {
        if (wantListening) handler.postDelayed(this::startListening, 800);
    }

    private void handle(String spoken) {
        youText.setText("You: " + spoken);
        String cmd = spoken.toLowerCase(Locale.US).replace("aura","").trim();
        if (cmd.contains("hello") || cmd.contains("hi")) { speak("Hello, I am Aura. Say open WhatsApp"); return; }
        if (cmd.contains("time")) { speak("It is " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date())); return; }
        if (cmd.contains("date") || cmd.contains("today")) { speak("Today is " + new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).format(new Date())); return; }
        if (cmd.startsWith("open ")) { openApp(cmd.substring(5).trim()); return; }
        for (String name : apps.keySet()) if (cmd.contains(name)) { openApp(name); return; }
        speak("I heard you say " + spoken + ". Try  m  speak("Sorry, I did not catch that properly. Say it again?");
    }

    private void openApp(String name) {
        String pkg = apps.get(name);
        PackageManager pm = getPackageManager();
        if (pkg == null) {
            for (android.content.pm.ApplicationInfo a : pm.getInstalledApplications(0)) {
                String label = pm.getApplicationLabel(a).toString().toLowerCase(Locale.US);
                if (label.equals(name) || label.contains(name)) { pkg = a.packageName; break; }
            }
        }
        if (pkg != null) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch != null) {
                speak("Opening " + name);
                startActivity(launch);
                return;
            }
        }
        speak("I cannot find " + name + " installed on this phone");
    }

    @Override protected void onDestroy() {
        wantListening = false;
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}

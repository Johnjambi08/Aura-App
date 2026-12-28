package com.spectech.aura;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AuraService extends AccessibilityService implements TextToSpeech.OnInitListener {
    public static AuraService instance;
    public static boolean isRunning = false;
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean listening = false;
    private final Map<String, String> apps = new HashMap<>();

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        isRunning = true;
        tts = new TextToSpeech(this, this);
        apps.put("whatsapp", "com.whatsapp");
        apps.put("tiktok", "com.zhiliaoapp.musically");
        apps.put("tik tok", "com.zhiliaoapp.musically");
        apps.put("google", "com.google.android.googlequicksearchbox");
        apps.put("chrome", "com.android.chrome");
        apps.put("youtube", "com.google.android.youtube");
        apps.put("facebook", "com.facebook.katana");
        apps.put("instagram", "com.instagram.android");
        apps.put("telegram", "org.telegram.messenger");
        apps.put("maps", "com.google.android.apps.maps");
        apps.put("gmail", "com.google.android.gm");
        apps.put("play store", "com.android.vending");
        apps.put("settings", "com.android.settings");
        apps.put("camera", "com.android.camera");
        apps.put("photos", "com.google.android.apps.photos");
        apps.put("gallery", "com.google.android.apps.photos");
        startListening();
        Toast.makeText(this, "Aura active", Toast.LENGTH_SHORT).show();
    }

    @Override public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) tts.setLanguage(Locale.US);
    }

    private void speak(String text) {
        Toast.makeText(this, "Aura: " + text, Toast.LENGTH_SHORT).show();
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aura");
    }

    private void startListening() {
        if (listening || !SpeechRecognizer.isRecognitionAvailable(this)) return;
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onResults(Bundle b) {
                    listening = false;
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (r != null && !r.isEmpty()) handle(r.get(0).toLowerCase(Locale.US));
                    startListening();
                }
                public void onError(int e) { listening = false; startListening(); }
                public void onReadyForSpeech(Bundle p) {}
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onPartialResults(Bundle b) {}
                public void onEvent(int t, Bundle p) {}
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        try { recognizer.startListening(i); listening = true; } catch (Exception e) { listening = false; }
    }

    private void handle(String cmd) {
        cmd = cmd.replace("aura", "").trim();
        if (cmd.contains("time")) {
            speak("It is " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
            return;
        }
        if (cmd.startsWith("open ")) {
            openApp(cmd.substring(5).trim());
            return;
        }
        for (String name : apps.keySet()) {
            if (cmd.contains(name)) { openApp(name); return; }
        }
    }

    public boolean openApp(String name) {
        name = name.toLowerCase(Locale.US).trim();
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
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                speak("Opening " + name);
                return true;
            }
        }
        speak("I cannot find " + name + " on this phone");
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override public void onDestroy() {
        isRunning = false;
        instance = null;
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}

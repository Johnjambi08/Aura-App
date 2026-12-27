package com.spectech.aura;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.os.*;
import android.speech.*;
import android.speech.tts.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class AuraService extends Service implements RecognitionListener, TextToSpeech.OnInitListener {
    SpeechRecognizer sr;
    TextToSpeech tts;
    Handler h = new Handler(Looper.getMainLooper());
    boolean awake = true, speaking = false, ready = false;
    public IBinder onBind(Intent i) { return null; }
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel("aura", "Aura", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "aura")
            .setContentTitle("Aura is listening")
            .setContentText("Say Aura to wake her")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).build();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        else startForeground(1, n);
        tts = new TextToSpeech(this, this);
        sr = SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(this);
        h.postDelayed(this::listen, 800);
    }
    public int onStartCommand(Intent i, int f, int id) { awake = true; return START_STICKY; }
    public void onInit(int s) {
        ready = s == TextToSpeech.SUCCESS;
        if (ready) {
            tts.setLanguage(Locale.US);
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                public void onStart(String id) {}
                public void onError(String id) { done(); }
                public void onDone(String id) { done(); }
                void done() { speaking = false; awake = false; send("status", "Say Aura"); h.postDelayed(() -> listen(), 400); }
            });
        }
    }
    void listen() {
        if (speaking || sr == null) return;
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try { sr.startListening(i); } catch (Exception e) { h.postDelayed(this::listen, 1000); }
    }
    void send(String k, String v) {
        Intent i = new Intent("AURA_UPDATE"); i.setPackage(getPackageName());
        i.putExtra(k, v); sendBroadcast(i);
    }
    void wakeScreen() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        PowerManager.WakeLock wl = pm.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "Aura:Wake");
        wl.acquire(6000);
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 2, open,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "aura")
            .setContentTitle("Aura").setContentText("Listening")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setFullScreenIntent(pi, true).setContentIntent(pi).build();
        getSystemService(NotificationManager.class).notify(2, n);
        try { startActivity(open); } catch (Exception e) {}
    }
    public void onPartialResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r != null && !r.isEmpty() && (awake || r.get(0).toLowerCase().contains("aura")))
            send("you", r.get(0));
    }
    public void onResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty()) { h.postDelayed(this::listen, 300); return; }
        String said = r.get(0).trim();
        String s = said.toLowerCase(Locale.US);
        if (!awake && !s.contains("aura") && !s.contains("ora")) {
            h.postDelayed(this::listen, 300); return;
        }
        awake = true; wakeScreen(); send("you", said); send("status", "Aura");
        String cmd = s.replace("aura", "").replace("ora", "").trim();
        if (cmd.length() < 2) { say("Yes, I am here. What do you need?"); return; }
        reply(cmd, said);
    }
    void reply(String s, String said) {
        if (s.contains("hello") || s.equals("hi")) say("Hello, good to hear you. How can I help?");
        else if (s.contains("time")) say("It is " +
            new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
        else if (s.contains("date") || s.contains("what day")) say("Today is " +
            new SimpleDateFormat("EEEE, d MMMM", Locale.US).format(new Date()));
        else if (s.contains("turn on") || s.contains("wake")) say("I am awake now. What next?");
        else if (s.contains("who are you") || s.contains("your name")) say("I am Aura, your smart assistant.");
        else if (s.contains("thank")) say("You are welcome.");
        else if (s.contains("bye") || s.contains("sleep")) say("Okay, I will wait quietly. Call Aura when you need me.");
        else if (s.contains("whatsapp")) openApp("com.whatsapp", "WhatsApp");
        else if (s.contains("tiktok")) openApp("com.zhiliaoapp.musically", "TikTok");
        else if (s.contains("youtube")) openApp("com.google.android.youtube", "YouTube");
        else if (s.contains("chrome")) openApp("com.android.chrome", "Chrome");
        else if (s.contains("camera")) openApp("com.android.camera", "Camera");
        else if (s.contains("music") || s.contains("boomplay")) openApp("com.afmobi.boomplayer", "Boomplay");
        else if (s.contains("settings")) openApp("com.android.settings", "Settings");
        else askOnline(said);
    }
    void askOnline(String question) {
        speaking = true;
        send("status", "Thinking");
        send("aura", "Thinking...");
        try { sr.stopListening(); } catch (Exception e) {}
        new Thread(() -> {
            String answer;
            try {
                String prompt = "You are Aura, a friendly voice assistant in Kenya. "
                    + "Answer in 2 to 3 short spoken sentences. No lists, no markdown. Question: " + question;
                URL url = new URL("https://text.pollinations.ai/"
                    + URLEncoder.encode(prompt, "UTF-8") + "?model=openai");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(20000); c.setReadTimeout(30000);
                BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = br.readLine()) != null) sb.append(line).append(" ");
                answer = sb.toString().replace("*", "").replace("#", "").trim();
                if (answer.length() > 700) answer = answer.substring(0, 700);
                if (answer.isEmpty()) answer = "I could not get an answer. Try asking again.";
            } catch (Exception e) {
                answer = "I need internet for that question. Check your data or WiFi, then ask again.";
            }
            String a = answer;
            h.post(() -> say(a));
        }).start();
    }
    void openApp(String pkg, String name) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null && pkg.equals("com.whatsapp"))
            i = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
        if (i == null) { say(name + " is not installed on this phone."); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                final Intent launch = i;
        say("Opening " + name + " now.");
        h.postDelayed(() -> { try { startActivity(launch); } catch (Exception e) {} }, 1200);
    }
    void say(String text) {
        speaking = true; send("aura", text); send("status", "Aura speaking");
        try { sr.stopListening(); } catch (Exception e) {}
        if (ready) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aura1");
        else { speaking = false; h.postDelayed(this::listen, 500); }
    }
    public void onRmsChanged(float rms) {
        Intent i = new Intent("AURA_UPDATE"); i.setPackage(getPackageName());
        i.putExtra("level", Math.max(0f, Math.min(1f, (rms + 2f) / 10f)));
        sendBroadcast(i);
    }
    public void onError(int e) { if (!speaking) h.postDelayed(this::listen, 700); }
    public void onReadyForSpeech(Bundle b) { send("status", awake ? "Listening" : "Say Aura"); }
    public void onBeginningOfSpeech() {}
    public void onBufferReceived(byte[] b) {}
    public void onEndOfSpeech() {}
    public void onEvent(int e, Bundle b) {}
    public void onDestroy() {
        if (sr != null) sr.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}

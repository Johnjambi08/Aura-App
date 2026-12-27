package com.spectech.aura;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    TextView status;
    TextToSpeech tts;

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.BLACK);
        layout.setPadding(60, 60, 60, 60);

        TextView title = new TextView(this);
        title.setText("A");
        title.setTextSize(90);
        title.setTextColor(Color.rgb(255, 140, 0));
        title.setGravity(Gravity.CENTER);

        TextView name = new TextView(this);
        name.setText("Aura");
        name.setTextSize(36);
        name.setTextColor(Color.WHITE);
        name.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setText("Habari, I'm Aura.\nTap Talk and speak.");
        status.setTextSize(20);
        status.setTextColor(Color.LTGRAY);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 50, 0, 50);

        Button talk = new Button(this);
        talk.setText("🎤  Talk to Aura");
        talk.setTextSize(22);
        talk.setOnClickListener(v -> listen());

        layout.addView(title);
        layout.addView(name);
        layout.addView(status);
        layout.addView(talk);
        setContentView(layout);

        tts = new TextToSpeech(this, s -> {
            if (s == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                speak("Habari, I'm Aura, your SpecTech assistant. How may I help you?");
            }
        });

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE}, 1);
        }
    }

    void listen() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Aura");
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
        try { startActivityForResult(i, 100); }
        catch (Exception e) { status.setText("Speech not available on this phone."); }
    }

    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 100 && res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) handle(r.get(0).toLowerCase());
        }
    }

    void speak(String text) {
        status.setText(text);
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aura");
    }

    void openApp(String pkg, String label) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i != null) { speak("Sawa, opening " + label + " now."); startActivity(i); }
        else speak("Sorry, " + label + " is not installed.");
    }

    void openAnyApp(String cmd) {
        String name = cmd.replace("open", "").replace("launch", "")
            .replace("start", "").replace("app", "").trim();
        if (name.isEmpty()) { speak("Open which app?"); return; }
        if (name.contains("sim")) { openApp("com.android.stk", "SIM Toolkit"); return; }
        List<ApplicationInfo> apps = getPackageManager().getInstalledApplications(0);
        for (ApplicationInfo info : apps) {
            String label = getPackageManager().getApplicationLabel(info).toString().toLowerCase();
            if (label.equals(name) || label.contains(name) || name.contains(label)) {
                Intent i = getPackageManager().getLaunchIntentForPackage(info.packageName);
                if (i != null) {
                    speak("Sawa, opening " + label + " now.");
                    startActivity(i);
                    return;
                }
            }
        }
        speak("Sorry, I cannot find " + name + " on this phone.");
    }

    void handle(String cmd) {
        status.setText("You: " + cmd);
        if (cmd.contains("record") || cmd.contains("video")) { speak("Sawa, recording video."); startActivity(new Intent(MediaStore.ACTION_VIDEO_CAPTURE)); }
        else if (cmd.contains("photo") || cmd.contains("picture")) { speak("Sawa, opening camera."); startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)); }
        else if (cmd.contains("bluetooth")) { speak("Sawa, Bluetooth settings."); startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); }
        else if (cmd.contains("wi-fi") || cmd.contains("wifi")) { speak("Sawa, WiFi settings."); startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        else if (cmd.contains("direction") || cmd.contains("navigate") || cmd.contains("take me to")) {
            String place = cmd.replace("directions to","").replace("direction to","")
                .replace("navigate to","").replace("take me to","").trim();
            speak("Sawa, directions to " + place);
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))));
        }
        else if (cmd.contains("play")) {
            String song = cmd.replace("play","").replace("music","").trim();
            speak("Sawa, playing " + (song.isEmpty() ? "music" : song) + " now.");
            Intent i = new Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
            i.putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*");
            i.putExtra("query", song);
            try { startActivity(i); }
            catch (Exception e) { status.setText("No music app found offline."); }
        }
        else if (cmd.contains("call")) {
            speak("Sawa, opening the dialer.");
            startActivity(new Intent(Intent.ACTION_DIAL));
        }
        else if (cmd.contains("time")) {
            speak("It is " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
        }
        else if (cmd.contains("open") || cmd.contains("launch") || cmd.contains("start")) openAnyApp(cmd);
        else if (cmd.contains("spectech") || cmd.contains("spec tech")) {
            speak("SpecTech is smart glasses from Nakuru. Attend meetings, join online classes, and use your phone without touching it. See it. Say it. Done.");
        }
        else if (cmd.contains("hello") || cmd.contains("habari") || cmd.contains("hi")) {
            speak("Habari! I'm here. Say open WhatsApp, open SIM toolkit, play music, or take photo.");
        }
        else if (cmd.contains("your name")) speak("I'm Aura, your SpecTech assistant.");
        else if (cmd.contains("thank")) speak("Karibu sana.");
        else speak("Sawa, I heard: " + cmd + ". Try open WhatsApp, open SIM toolkit, or play music.");
    }

    protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}

package com.spectech.aura;
import android.app.Notification;
import android.content.Context;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;
import android.telecom.TelecomManager;
import java.util.Locale;

public class AuraNotificationService extends NotificationListenerService
        implements TextToSpeech.OnInitListener {
    TextToSpeech tts;
    boolean ready = false;
    String last = "";

    public void onCreate() {
        super.onCreate();
        tts = new TextToSpeech(this, this);
    }
    public void onInit(int s) {
        ready = s == TextToSpeech.SUCCESS;
        if (ready) tts.setLanguage(Locale.US);
    }
    public void onNotificationPosted(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg.equals(getPackageName())) return;
        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle e = n.extras;
        String title = e.getString(Notification.EXTRA_TITLE, "");
        CharSequence textCs = e.getCharSequence(Notification.EXTRA_TEXT);
        String text = textCs == null ? "" : textCs.toString();
        if (title.isEmpty() && text.isEmpty()) return;

        String app = appName(pkg);
        String speak;
        if (Notification.CATEGORY_CALL.equals(n.category)) {
            speak = "Incoming call from " + title + ". Say Aura, pick the call.";
        } else if (pkg.contains("whatsapp") || pkg.contains("messaging")
                || pkg.contains("telegram") || pkg.contains("instagram")) {
            speak = app + " message from " + title + ". " + text;
        } else return;

        if (speak.equals(last)) return;
        last = speak;
        if (ready) tts.speak(speak, TextToSpeech.QUEUE_ADD, null, "auraNote");
    }
    String appName(String pkg) {
        if (pkg.contains("whatsapp")) return "WhatsApp";
        if (pkg.contains("telegram")) return "Telegram";
        if (pkg.contains("instagram")) return "Instagram";
        return "Message";
    }
    public static boolean answerCall(Context c) {
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            tm.acceptRingingCall();
            return true;
        } catch (Exception e) { return false; }
    }
    public void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}

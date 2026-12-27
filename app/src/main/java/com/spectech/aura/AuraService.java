package com.spectech.aura;
import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
public class MainActivity extends Activity {
    TextView status, chat;
    ScrollView scroll;
    Cloud cloud;
    String lastYou = "", lastAura = "";
    BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (i.hasExtra("status")) status.setText(i.getStringExtra("status"));
            if (i.hasExtra("you")) {
                String v = i.getStringExtra("you");
                if (!v.equals(lastYou)) { lastYou = v; add("You: " + v); }
            }
            if (i.hasExtra("aura")) {
                String v = i.getStringExtra("aura");
                if (!v.equals(lastAura)) { lastAura = v; add("Aura: " + v); }
            }
            cloud.level = i.getFloatExtra("level", 0f);
        }
    };
    void add(String s) {
        chat.append(s + "\n\n");
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(50, 60, 50, 40);
        root.setBackgroundColor(Color.rgb(5, 8, 20));
        status = new TextView(this);
        status.setText("Aura"); status.setTextSize(28);
        status.setTextColor(Color.WHITE); status.setGravity(Gravity.CENTER);
        cloud = new Cloud(this);
        chat = new TextView(this);
        chat.setTextSize(19); chat.setTextColor(Color.rgb(220, 235, 255));
        chat.setPadding(20, 20, 20, 20);
        scroll = new ScrollView(this);
        scroll.addView(chat);
        root.addView(status);
        root.addView(cloud, new LinearLayout.LayoutParams(-1, 620));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        String[] p = Build.VERSION.SDK_INT >= 33
            ? new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS}
            : new String[]{Manifest.permission.RECORD_AUDIO};
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(p, 1);
        else startAura();
    }
    void startAura() {
        Intent i = new Intent(this, AuraService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + getPackageName()))); } catch (Exception e) {}
        }
    }
    public void onRequestPermissionsResult(int r, String[] p, int[] g) {
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) startAura();
    }
    protected void onResume() {
        super.onResume();
        IntentFilter f = new IntentFilter("AURA_UPDATE");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, f);
    }
    protected void onPause() { super.onPause(); try { unregisterReceiver(receiver); } catch (Exception e) {} }
    static class Cloud extends View {
        float level = 0;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Cloud(Context c) { super(c); setLayerType(LAYER_TYPE_SOFTWARE, null); }
        protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            double t = System.currentTimeMillis() / 550.0;
            level *= 0.92f;
            float base = Math.min(getWidth(), getHeight()) * 0.30f
                * (1 + level * 0.45f + 0.05f * (float) Math.sin(t));
            int[] colors = {Color.rgb(0,180,255), Color.rgb(140,80,255),
                            Color.rgb(255,80,200), Color.rgb(0,255,220)};
            paint.setMaskFilter(new BlurMaskFilter(base * 0.55f, BlurMaskFilter.Blur.NORMAL));
            for (int i = 0; i < 4; i++) {
                double a = t + i * Math.PI / 2;
                paint.setColor(colors[i]); paint.setAlpha(150);
                cv.drawCircle(cx + (float)Math.cos(a) * base * 0.55f,
                    cy + (float)Math.sin(a) * base * 0.35f + (float)Math.sin(t) * 18,
                    base * (0.75f + 0.12f * (float)Math.sin(t + i)), paint);
            }
            paint.setColor(Color.WHITE); paint.setAlpha(210);
            cv.drawCircle(cx, cy + (float)Math.sin(t) * 18, base * 0.38f, paint);
            postInvalidateDelayed(33);
        }
    }
}

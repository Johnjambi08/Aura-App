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
    TextView status, you, aura;
    Cloud cloud;
    BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            if (i.hasExtra("status")) status.setText(i.getStringExtra("status"));
            if (i.hasExtra("you")) you.setText("You: " + i.getStringExtra("you"));
            if (i.hasExtra("aura")) aura.setText("Aura: " + i.getStringExtra("aura"));
            cloud.level = i.getFloatExtra("level", 0f);
        }
    };
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(60, 80, 60, 60);
        root.setBackgroundColor(Color.rgb(5, 8, 20));
        status = text("Aura", 28, Color.WHITE);
        cloud = new Cloud(this);
        you = text("You: ", 20, Color.rgb(170, 220, 255));
        aura = text("Aura: ", 20, Color.rgb(255, 190, 230));
        root.addView(status);
        root.addView(cloud, new LinearLayout.LayoutParams(-1, 850));
        root.addView(you);
        root.addView(aura);
        setContentView(root);
        String[] p = Build.VERSION.SDK_INT >= 33
            ? new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS}
            : new String[]{Manifest.permission.RECORD_AUDIO};
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(p, 1);
        else startAura();
    }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); t.setPadding(0, 25, 0, 25);
        return t;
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
            float base = Math.min(getWidth(), getHeight()) * 0.24f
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

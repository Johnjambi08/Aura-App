package com.spectech.aura;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class AuraService extends AccessibilityService {
    public static boolean isRunning = false;
    @Override public void onServiceConnected() { isRunning = true; }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override public void onDestroy() { isRunning = false; super.onDestroy(); }
}

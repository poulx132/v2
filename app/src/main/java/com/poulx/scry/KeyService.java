package com.poulx.scry;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Cadangan keyboard fisik jika Shizuku tidak aktif. Mouse hanya bisa lewat Shizuku. */
public class KeyService extends AccessibilityService {
    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        // Tetap dipakai walau Shizuku terhubung; diabaikan hanya jika Shizuku benar-benar sedang mengirim input
        if (InputHub.overlay != null && e.getRepeatCount() == 0
                && android.os.SystemClock.uptimeMillis() - InputHub.lastShizuku > 2000) {
            InputHub.set(e.getScanCode(), e.getAction() == KeyEvent.ACTION_DOWN);
        }
        return false; // tombol tetap sampai ke game
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }
}

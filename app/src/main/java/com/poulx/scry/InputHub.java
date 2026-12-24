package com.poulx.scry;

import java.util.HashSet;
import java.util.Set;

/** Pusat input: dipanggil dari Shizuku, atau Aksesibilitas (selalu di main thread). */
final class InputHub {
    interface Listener { void onKey(int code, boolean down); }

    static final Set<Integer> pressed = new HashSet<>();
    static Listener overlay, activity;
    static volatile boolean shizukuActive;
    static volatile long lastShizuku = -10000;
    static int received; // jumlah input dari Shizuku, untuk diagnosa

    static void set(int rawCode, boolean down) {
        int code = Keys.normalize(rawCode);
        if (code != Keys.WHEEL && !Keys.isShown(code)) return;
        boolean changed = down ? pressed.add(code) : pressed.remove(code);
        if (!changed) return;
        if (overlay != null) overlay.onKey(code, down);
        if (activity != null) activity.onKey(code, down);
    }

    static void releaseAll() {
        for (Integer c : new HashSet<>(pressed)) set(c, false);
    }
}

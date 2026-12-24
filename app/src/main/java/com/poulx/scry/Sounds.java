package com.poulx.scry;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import java.util.HashMap;
import java.util.Map;

/** Tiap jenis sound punya 5 ketukan asli yang diputar bergantian. */
final class Sounds {
    private final SoundPool pool;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, int[]> sets = new HashMap<>();
    private int turn;
    private final Context context;
    private MediaPlayer original;

    Sounds(Context c) {
        context = c.getApplicationContext();
        pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        load(c, "deep", R.raw.deep1, R.raw.deep2, R.raw.deep3, R.raw.deep4, R.raw.deep5);
        load(c, "creamy", R.raw.creamy1, R.raw.creamy2, R.raw.creamy3, R.raw.creamy4, R.raw.creamy5);
        load(c, "soft", R.raw.soft1, R.raw.soft2, R.raw.soft3, R.raw.soft4, R.raw.soft5);
    }

    private void load(Context c, String name, int... res) {
        int[] ids = new int[res.length];
        for (int i = 0; i < res.length; i++) ids[i] = pool.load(c, res[i], 1);
        sets.put(name, ids);
    }

    void play(String name, int volume) {
        int[] ids = sets.get(name);
        if (ids == null) return;
        float v = volume / 100f;
        pool.play(ids[turn = (turn + 1) % ids.length], v, v, 1, 0, 1f);
    }

    /** Tes: memutar contoh ketikan beberapa ketukan. */
    void demo(String name, int volume) {
        stopDemo();
        if (!"soft".equals(name)) { // Deep Talk & Creamy: putar rekaman asli apa adanya
            original = MediaPlayer.create(context, "deep".equals(name) ? R.raw.deep_demo : R.raw.creamy_demo);
            if (original != null) {
                float v = volume / 100f;
                original.setVolume(v, v);
                original.start();
            }
            return;
        }
        int[] at = {0, 160, 300, 500, 640, 820, 960, 1180};
        for (int t : at) main.postDelayed(() -> play(name, volume), t);
    }

    private void stopDemo() {
        main.removeCallbacksAndMessages(null);
        if (original != null) { original.release(); original = null; }
    }

    void release() {
        stopDemo();
        pool.release();
    }
}

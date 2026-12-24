package com.poulx.scry;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import org.json.JSONObject;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private WebView web;
    private Sounds sounds;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            web.evaluateJavascript("window.onState && onState(" + state() + ")", null);
            main.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sounds = new Sounds(this);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.setBackgroundColor(0);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.loadUrl("file:///android_asset/index.html");
        setContentView(web);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
    }

    @Override protected void onResume() {
        super.onResume();
        InputHub.activity = (code, down) ->
                web.evaluateJavascript("window.light && light(" + code + "," + down + ")", null);
        main.post(refresh);
        update();
    }

    @Override protected void onPause() {
        super.onPause();
        InputHub.activity = null;
        main.removeCallbacks(refresh);
    }

    @Override protected void onDestroy() { sounds.release(); web.destroy(); super.onDestroy(); }

    private void update() {
        if (OverlayService.running) startService(new Intent(this, OverlayService.class));
    }

    private boolean accessibilityOn() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/");
    }

    private String shizuku() {
        try {
            if (!Shizuku.pingBinder()) return "Belum berjalan";
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return "Belum diizinkan";
            if (!InputHub.shizukuActive || OverlayService.input == null)
                return OverlayService.running ? "Menyambungkan..." : "Siap (nyalakan overlay)";
            return "Terhubung • " + OverlayService.input.devices() + " perangkat • "
                    + InputHub.received + " input diterima";
        } catch (Exception e) { return "Tidak tersedia"; }
    }

    private String state() {
        try {
            JSONObject o = new JSONObject();
            for (String k : new String[]{"size", "opacity", "posX", "posY", "volume", "soundOff", "drag"})
                o.put(k, Cfg.num(this, k));
            o.put("sound", Cfg.sound(this));
            o.put("on", OverlayService.running);
            o.put("canOverlay", Settings.canDrawOverlays(this));
            o.put("acc", accessibilityOn());
            o.put("shizuku", shizuku());
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void overlayPermission() {
        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
    }

    private class Bridge {
        @JavascriptInterface public void set(String key, int value) {
            runOnUiThread(() -> { Cfg.of(MainActivity.this).edit().putInt(key, value).apply(); update(); });
        }
        @JavascriptInterface public void setSound(String name) {
            runOnUiThread(() -> {
                Cfg.of(MainActivity.this).edit().putString("sound", name).apply();
                sounds.play(name, Cfg.num(MainActivity.this, "volume"));
            });
        }
        @JavascriptInterface public void testSound() {
            runOnUiThread(() -> {
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) toast("Volume media HP masih 0, naikkan dulu");
                sounds.demo(Cfg.sound(MainActivity.this), Cfg.num(MainActivity.this, "volume"));
            });
        }
        @JavascriptInterface public void overlay(boolean on) {
            runOnUiThread(() -> {
                Intent i = new Intent(MainActivity.this, OverlayService.class);
                if (!on) stopService(i);
                else if (!Settings.canDrawOverlays(MainActivity.this)) {
                    toast("Izinkan 'Tampil di atas aplikasi lain' dulu");
                    overlayPermission();
                } else startForegroundService(i);
            });
        }
        @JavascriptInterface public void askOverlay() { runOnUiThread(() -> overlayPermission()); }
        @JavascriptInterface public void askAccessibility() {
            runOnUiThread(() -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        @JavascriptInterface public void askShizuku() {
            runOnUiThread(() -> {
                try {
                    if (!Shizuku.pingBinder()) {
                        Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                        if (i != null) { startActivity(i); toast("Jalankan Shizuku, lalu kembali ke sini"); }
                        else toast("Aplikasi Shizuku belum terpasang");
                    } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                        Shizuku.requestPermission(10);
                    } else { update(); toast("Shizuku sudah diizinkan"); }
                } catch (Exception e) { toast("Shizuku error: " + e.getMessage()); }
            });
        }
    }
}

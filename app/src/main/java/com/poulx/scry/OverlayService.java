package com.poulx.scry;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import rikka.shizuku.Shizuku;

public class OverlayService extends Service {
    static final String STOP = "stop";
    static boolean running;
    static IInputService input;

    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private OverlayView view;
    private WindowManager.LayoutParams lp;
    private Sounds sounds;
    private boolean bound;

    private final IInputCallback callback = new IInputCallback.Stub() {
        @Override public void onInput(int type, int code, int value) {
            main.post(() -> {
                if (!running) return;
                // hanya tombol keyboard: klik mouse tidak boleh memblokir jalur Aksesibilitas
                if (type == 1 && Keys.isKeyboard(Keys.normalize(code)))
                    InputHub.lastShizuku = android.os.SystemClock.uptimeMillis();
                if (type != 1 || value != 0) InputHub.received++;
                if (type == 1) InputHub.set(code, value != 0);
                else {
                    InputHub.set(Keys.WHEEL, true);
                    main.postDelayed(() -> InputHub.set(Keys.WHEEL, false), 120);
                }
            });
        }
    };

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder binder) {
            try {
                input = IInputService.Stub.asInterface(binder);
                input.start(callback);
                InputHub.releaseAll();
                InputHub.shizukuActive = true;
            } catch (Exception e) { InputHub.shizukuActive = false; }
        }
        @Override public void onServiceDisconnected(ComponentName n) {
            InputHub.shizukuActive = false;
            input = null;
            bound = false;
            InputHub.releaseAll();
        }
    };

    private final Shizuku.OnBinderReceivedListener onShizuku = this::bindShizuku;

    private Shizuku.UserServiceArgs args() {
        return new Shizuku.UserServiceArgs(new ComponentName(getPackageName(), InputUserService.class.getName()))
                .daemon(false).processNameSuffix("input").version(2);
    }

    private void bindShizuku() {
        try {
            if ((!bound || !InputHub.shizukuActive) && Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.bindUserService(args(), connection);
                bound = true;
            }
        } catch (Exception ignored) { }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startInForeground();
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        running = true;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        sounds = new Sounds(this);
        view = new OverlayView(this);
        lp = new WindowManager.LayoutParams(1, 1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, 0, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28)
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        view.setOnTouchListener(this::onTouch);
        apply();
        wm.addView(view, lp);
        InputHub.overlay = (code, down) -> {
            view.invalidate();
            if (down && Keys.isKeyboard(code) && Cfg.num(this, "soundOff") == 0)
                sounds.play(Cfg.sound(this), Cfg.num(this, "volume"));
        };
        Shizuku.addBinderReceivedListenerSticky(onShizuku);
    }

    private DisplayMetrics screen() {
        DisplayMetrics m = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        return m;
    }

    private void apply() {
        DisplayMetrics m = screen();
        float width = 220 * m.density * Cfg.num(this, "size") / 100f;
        width = Math.min(width, m.widthPixels);
        lp.width = Math.round(width);
        lp.height = Math.round(width * Keys.H / Keys.W);
        lp.x = (m.widthPixels - lp.width) * Cfg.num(this, "posX") / 100;
        lp.y = (m.heightPixels - lp.height) * Cfg.num(this, "posY") / 100;
        boolean touchable = Cfg.num(this, "drag") == 1;
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | (touchable ? 0 : WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        // Android 12+: overlay tembus sentuh harus beralpha <= 0.8 agar sentuhan sampai ke game
        lp.alpha = Cfg.num(this, "opacity") / 100f * (touchable ? 1f : 0.8f);
    }

    private float downX, downY;
    private int startX, startY;

    private boolean onTouch(View v, MotionEvent e) {
        boolean drag = Cfg.num(this, "drag") == 1;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX(); downY = e.getRawY(); startX = lp.x; startY = lp.y;
        } else if (action == MotionEvent.ACTION_MOVE && drag) {
            DisplayMetrics m = screen();
            lp.x = Math.max(0, Math.min(m.widthPixels - lp.width, startX + Math.round(e.getRawX() - downX)));
            lp.y = Math.max(0, Math.min(m.heightPixels - lp.height, startY + Math.round(e.getRawY() - downY)));
            wm.updateViewLayout(view, lp);
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (drag) {
                DisplayMetrics m = screen();
                Cfg.of(this).edit()
                        .putInt("posX", lp.x * 100 / Math.max(1, m.widthPixels - lp.width))
                        .putInt("posY", lp.y * 100 / Math.max(1, m.heightPixels - lp.height)).apply();
            }
        }
        return true;
    }

    private void startInForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("overlay", "Overlay", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, OverlayService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open = PendingIntent.getActivity(this, 2,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "overlay")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("PoulXSCRY aktif")
                .setContentText("Overlay keyboard/mouse sedang tampil")
                .setContentIntent(open)
                .addAction(new Notification.Action.Builder(null, "Matikan", stop).build())
                .setOngoing(true).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        if (i != null && STOP.equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (running) {
            apply();
            wm.updateViewLayout(view, lp);
            view.invalidate();
            bindShizuku();
        }
        return START_STICKY;
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (running) { apply(); wm.updateViewLayout(view, lp); }
    }

    @Override
    public void onDestroy() {
        if (running) {
            running = false;
            InputHub.overlay = null;
            InputHub.releaseAll();
            InputHub.shizukuActive = false;
            input = null;
            Shizuku.removeBinderReceivedListener(onShizuku);
            if (bound) try { Shizuku.unbindUserService(args(), connection, true); } catch (Exception ignored) { }
            wm.removeView(view);
            sounds.release();
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}

package com.poulx.scry;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

class OverlayView extends View {
    private static final int GLOW = Color.argb(165, 24, 52, 140);   // biru tua, tidak terlalu tebal
    private static final int EDGE = Color.argb(220, 62, 100, 214);
    private static final int IDLE = Color.argb(110, 12, 13, 16);
    private static final int LINE = Color.argb(205, 226, 230, 236);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    OverlayView(Context c) { super(c); }

    private void box(Canvas c, Path path, boolean on) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? GLOW : IDLE);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        p.setColor(on ? EDGE : LINE);
        c.drawPath(path, p);
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = getWidth() / Keys.W;
        c.scale(s, s);
        for (Keys.Key k : Keys.ALL) {
            Path path = new Path();
            rect.set(k.l + 1.5f, k.t + 1.5f, k.r - 1.5f, k.b - 1.5f);
            path.addRoundRect(rect, 11, 11, Path.Direction.CW);
            box(c, path, InputHub.pressed.contains(k.code));
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(15);
            p.setFakeBoldText(true);
            c.drawText(k.label, (k.l + k.r) / 2, (k.t + k.b) / 2 + 5, p);
        }
        // Mouse: x 605..736, y 772..995 pada foto referensi
        float l = 605 - Keys.X0, t = 772 - Keys.Y0, r = 736 - Keys.X0, b = 995 - Keys.Y0;
        float mid = (l + r) / 2, split = 846 - Keys.Y0;
        Path body = new Path();
        rect.set(l, t, r, b);
        body.addRoundRect(rect, 65, 72, Path.Direction.CW);
        box(c, body, false);
        // klik kiri hanya sisi kiri, klik kanan hanya sisi kanan (tanpa suara)
        top(c, body, l, t, mid, split, InputHub.pressed.contains(Keys.BTN_LEFT));
        top(c, body, mid, t, r, split, InputHub.pressed.contains(Keys.BTN_RIGHT));
        p.setStyle(Paint.Style.STROKE);
        p.setColor(LINE);
        c.drawLine(l, split, r, split, p);
        c.drawLine(mid, t, mid, split, p);
        Path wheel = new Path();
        rect.set(mid - 8, t + 18, mid + 8, t + 52);
        wheel.addRoundRect(rect, 8, 8, Path.Direction.CW);
        box(c, wheel, InputHub.pressed.contains(Keys.BTN_MIDDLE) || InputHub.pressed.contains(Keys.WHEEL));
        p.setStyle(Paint.Style.FILL);
        p.setColor(LINE);
        c.drawCircle(mid, 922 - Keys.Y0, 11, p);
    }

    private void top(Canvas c, Path body, float l, float t, float r, float b, boolean on) {
        if (!on) return;
        c.save();
        c.clipPath(body);
        p.setStyle(Paint.Style.FILL);
        p.setColor(GLOW);
        c.drawRect(l, t, r, b, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(EDGE);
        c.drawRect(l + 2, t + 2, r - 2, b - 2, p);
        c.restore();
    }
}

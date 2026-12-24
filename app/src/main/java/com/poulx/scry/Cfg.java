package com.poulx.scry;

import android.content.Context;
import android.content.SharedPreferences;

final class Cfg {
    static SharedPreferences of(Context c) { return c.getSharedPreferences("cfg", Context.MODE_PRIVATE); }
    static int num(Context c, String k) {
        int def = k.equals("size") ? 100 : k.equals("opacity") ? 90 : k.equals("volume") ? 70
                : k.equals("posX") ? 4 : k.equals("posY") ? 92 : 0;
        return of(c).getInt(k, def);
    }
    static String sound(Context c) { return of(c).getString("sound", "creamy"); }
}

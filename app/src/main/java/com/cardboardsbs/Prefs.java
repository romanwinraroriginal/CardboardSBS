package com.cardboardsbs;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static final String[] RES_NAMES = {"1280x720 (16:9)", "1440x1080 (4:3)", "1080x1080 (1:1)", "1600x900 (16:9)"};
    static final int[][] RES = {{1280, 720}, {1440, 1080}, {1080, 1080}, {1600, 900}};

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("cfg", Context.MODE_PRIVATE);
    }

    static int geti(Context c, String k, int d) { return sp(c).getInt(k, d); }
    static void puti(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }
    static String gets(Context c, String k, String d) { return sp(c).getString(k, d); }
    static void puts(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }

    // seekbar progress 0..100 -> real values
    static float scale(Context c) { return 0.4f + geti(c, "scale", 50) / 100f; }          // 0.4..1.4
    static float ipd(Context c)   { return (geti(c, "ipd", 50) - 50) / 500f; }            // -0.1..0.1
    static float k1(Context c)    { return geti(c, "k1", 25) / 100f; }                    // 0..1
    static float k2(Context c)    { return geti(c, "k2", 15) / 100f * 0.6f; }            // 0..0.6
    static int dpi(Context c)     { return 160 + Math.round(geti(c, "dpi", 50) * 3.2f); } // 160..480
}

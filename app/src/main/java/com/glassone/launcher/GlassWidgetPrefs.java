package com.glassone.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/** Opzioni salvate separatamente per ogni widget aggiunto alla Home. */
final class GlassWidgetPrefs {

    static final int THEME_AUTO = 0;
    static final int THEME_LIGHT = 1;
    static final int THEME_DARK = 2;

    static final int DEFAULT_TRANSPARENCY = 25;
    /** Oltre questo valore il testo non è più leggibile su tutti gli sfondi. */
    static final int MAX_TRANSPARENCY = 35;

    private static final String FILE = "glass_widget";

    int theme = THEME_AUTO;
    int accent = 0;
    int transparency = DEFAULT_TRANSPARENCY;

    private static SharedPreferences file(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static GlassWidgetPrefs load(Context c, int id) {
        SharedPreferences p = file(c);
        GlassWidgetPrefs o = new GlassWidgetPrefs();
        o.theme = clamp(p.getInt("theme_" + id, THEME_AUTO), THEME_DARK);
        o.accent = clamp(p.getInt("accent_" + id, 0), GlassWidgetRenderer.ACCENT_DARK.length - 1);
        o.transparency = clamp(p.getInt("transparency_" + id, DEFAULT_TRANSPARENCY), MAX_TRANSPARENCY);
        return o;
    }

    void save(Context c, int id) {
        file(c).edit()
                .putInt("theme_" + id, theme)
                .putInt("accent_" + id, accent)
                .putInt("transparency_" + id, transparency)
                .apply();
    }

    static void delete(Context c, int[] ids) {
        SharedPreferences.Editor e = file(c).edit();
        for (int id : ids) {
            e.remove("theme_" + id).remove("accent_" + id).remove("transparency_" + id);
        }
        e.apply();
    }

    /** Dopo un ripristino da backup gli id dei widget cambiano. */
    static void remap(Context c, int[] oldIds, int[] newIds) {
        GlassWidgetPrefs[] saved = new GlassWidgetPrefs[oldIds.length];
        for (int i = 0; i < oldIds.length; i++) saved[i] = load(c, oldIds[i]);
        delete(c, oldIds);
        for (int i = 0; i < newIds.length; i++) saved[i].save(c, newIds[i]);
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(max, v));
    }
}

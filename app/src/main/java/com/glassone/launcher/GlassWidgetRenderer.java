package com.glassone.launcher;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.BatteryManager;
import android.provider.CalendarContract;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.IsoFields;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Costruisce le RemoteViews del widget. Usato anche dall'anteprima nella configurazione. */
final class GlassWidgetRenderer {

    // Ordine come in R.array.widget_accent_names.
    static final int[] ACCENT_DARK = {0xFF9DC7FF, 0xFFC9ABFF, 0xFF7FE0D0, 0xFFFFB98A, 0xFFFFFFFF};
    static final int[] ACCENT_LIGHT = {0xFF0F479E, 0xFF5A2BA8, 0xFF07564C, 0xFF7E3600, 0xFF0B1230};

    private static final int LOW_BATTERY = 15;
    private static final float DARK_GLASS_FACTOR = 0.68f;

    private static final int[] HEADERS = {
            R.id.widget_h0, R.id.widget_h1, R.id.widget_h2, R.id.widget_h3,
            R.id.widget_h4, R.id.widget_h5, R.id.widget_h6
    };
    private static final int[] ROWS = {
            R.id.widget_row0, R.id.widget_row1, R.id.widget_row2,
            R.id.widget_row3, R.id.widget_row4, R.id.widget_row5
    };
    private static final int[] CELLS = {
            R.id.widget_c0, R.id.widget_c1, R.id.widget_c2, R.id.widget_c3, R.id.widget_c4, R.id.widget_c5, R.id.widget_c6,
            R.id.widget_c7, R.id.widget_c8, R.id.widget_c9, R.id.widget_c10, R.id.widget_c11, R.id.widget_c12, R.id.widget_c13,
            R.id.widget_c14, R.id.widget_c15, R.id.widget_c16, R.id.widget_c17, R.id.widget_c18, R.id.widget_c19, R.id.widget_c20,
            R.id.widget_c21, R.id.widget_c22, R.id.widget_c23, R.id.widget_c24, R.id.widget_c25, R.id.widget_c26, R.id.widget_c27,
            R.id.widget_c28, R.id.widget_c29, R.id.widget_c30, R.id.widget_c31, R.id.widget_c32, R.id.widget_c33, R.id.widget_c34,
            R.id.widget_c35, R.id.widget_c36, R.id.widget_c37, R.id.widget_c38, R.id.widget_c39, R.id.widget_c40, R.id.widget_c41,
    };

    private GlassWidgetRenderer() {}

    /** Livello della batteria; level = -1 quando il dato non è disponibile. */
    static final class Battery {
        final int level;
        final boolean charging;

        Battery(int level, boolean charging) {
            this.level = level;
            this.charging = charging;
        }

        static Battery read(Context context) {
            try {
                // Ricevitore null: legge l'ultimo stato noto senza restare in ascolto.
                Intent i = context.getApplicationContext().registerReceiver(
                        null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (i == null) return new Battery(-1, false);
                int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (level < 0 || scale <= 0) return new Battery(-1, false);
                int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                return new Battery(Math.min(100, Math.round(level * 100f / scale)),
                        status == BatteryManager.BATTERY_STATUS_CHARGING);
            } catch (RuntimeException e) {
                return new Battery(-1, false);
            }
        }
    }

    /** Coppie chiaro/scuro: con tema automatico sceglie la Home, senza ridisegnare il widget. */
    private static final class Palette {
        final int theme;

        Palette(int theme) {
            this.theme = theme;
        }

        int light(int light, int dark) {
            return theme == GlassWidgetPrefs.THEME_DARK ? dark : light;
        }

        int dark(int light, int dark) {
            return theme == GlassWidgetPrefs.THEME_LIGHT ? light : dark;
        }

        void color(RemoteViews v, int id, String method, int light, int dark) {
            v.setColorInt(id, method, light(light, dark), dark(light, dark));
        }

        void tint(RemoteViews v, int id, String method, int light, int dark) {
            v.setColorStateList(id, method,
                    ColorStateList.valueOf(light(light, dark)),
                    ColorStateList.valueOf(dark(light, dark)));
        }

        void image(Context c, RemoteViews v, int id, int light, int dark) {
            v.setIcon(id, "setImageIcon",
                    Icon.createWithResource(c, light(light, dark)),
                    Icon.createWithResource(c, dark(light, dark)));
        }
    }

    /** Un layout per fascia di dimensione: la Home usa il più grande che entra nel widget. */
    static RemoteViews build(Context c, GlassWidgetPrefs prefs, LocalDate today, Battery battery) {
        Map<SizeF, RemoteViews> sizes = new HashMap<>();
        sizes.put(new SizeF(110, 110), buildLayout(c, R.layout.widget_small, true, prefs, today, battery));
        sizes.put(new SizeF(110, 152), buildLayout(c, R.layout.widget_small, false, prefs, today, battery));
        sizes.put(new SizeF(250, 110), buildLayout(c, R.layout.widget_medium, true, prefs, today, battery));
        sizes.put(new SizeF(250, 152), buildLayout(c, R.layout.widget_medium, false, prefs, today, battery));
        sizes.put(new SizeF(250, 205), buildLayout(c, R.layout.widget_medium_tall, false, prefs, today, battery));
        sizes.put(new SizeF(250, 340), buildLayout(c, R.layout.widget_large, false, prefs, today, battery));
        return new RemoteViews(sizes);
    }

    /** compact: versione per altezze ridotte, senza mese scritto e con testi più piccoli. */
    static RemoteViews buildLayout(Context c, int layout, boolean compact, GlassWidgetPrefs prefs,
                                   LocalDate today, Battery battery) {
        RemoteViews v = new RemoteViews(c.getPackageName(), layout);
        Palette p = new Palette(prefs.theme);
        int accentLight = ACCENT_LIGHT[prefs.accent];
        int accentDark = ACCENT_DARK[prefs.accent];

        // Vetro
        // Il vetro scuro è più pieno: su uno sfondo bianco le scritte colorate sparirebbero.
        float transparency = prefs.transparency / 100f;
        p.tint(v, R.id.widget_tint, "setImageTintList",
                withAlpha(0xE8F1FF, 1f - transparency),
                withAlpha(0x0A1024, 1f - transparency * DARK_GLASS_FACTOR));
        p.image(c, v, R.id.widget_glass, R.drawable.widget_glass_light, R.drawable.widget_glass_dark);
        p.image(c, v, R.id.widget_reflection,
                R.drawable.widget_reflection_light, R.drawable.widget_reflection_dark);

        // Data
        v.setTextViewText(R.id.widget_weekday, format(today, "EEEE").toUpperCase(Locale.ITALY));
        p.color(v, R.id.widget_weekday, "setTextColor", accentLight, accentDark);
        v.setTextViewText(R.id.widget_day, String.valueOf(today.getDayOfMonth()));
        primary(p, v, R.id.widget_day);
        textSize(v, R.id.widget_day, compact ? 28 : 50);
        v.setViewVisibility(R.id.widget_month, compact ? View.GONE : View.VISIBLE);
        String month = format(today, "LLLL yyyy");
        v.setTextViewText(R.id.widget_month,
                Character.toUpperCase(month.charAt(0)) + month.substring(1));
        secondary(p, v, R.id.widget_month);
        v.setContentDescription(android.R.id.background,
                c.getString(R.string.widget_calendar_description, format(today, "EEEE d MMMM yyyy")));
        v.setOnClickPendingIntent(android.R.id.background, calendarIntent(c));

        if (layout == R.layout.widget_large) {
            v.setTextViewText(R.id.widget_week, c.getString(R.string.widget_week,
                    today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)));
            secondary(p, v, R.id.widget_week);
        }
        if (layout != R.layout.widget_small) {
            // Nella versione compatta le righe sono troppo basse per il cerchio: oggi è solo colorato.
            int todayBackground = compact ? 0 : layout == R.layout.widget_large
                    ? R.drawable.widget_today_large : R.drawable.widget_today_small;
            if (layout == R.layout.widget_medium) {
                for (int id : HEADERS) textSize(v, id, compact ? 9 : 10);
                for (int id : CELLS) textSize(v, id, compact ? 10 : 11.5f);
            }
            bindGrid(p, v, today, accentLight, accentDark, todayBackground);
        }
        // Dove lo spazio è poco lo stato è indicato solo da icona, barra e descrizione per TalkBack.
        bindBattery(c, p, v, battery, accentLight, accentDark,
                !compact && (layout == R.layout.widget_small || layout == R.layout.widget_large));
        return v;
    }

    private static void bindGrid(Palette p, RemoteViews v, LocalDate today,
                                 int accentLight, int accentDark, int todayBackground) {
        for (int id : HEADERS) secondary(p, v, id);

        LocalDate first = today.withDayOfMonth(1);
        LocalDate start = first.minusDays(first.getDayOfWeek().getValue() - 1); // lunedì
        for (int row = 0; row < ROWS.length; row++) {
            boolean used = !start.plusDays(row * 7L).isAfter(today.withDayOfMonth(today.lengthOfMonth()));
            v.setViewVisibility(ROWS[row], used ? View.VISIBLE : View.GONE);
        }
        for (int i = 0; i < CELLS.length; i++) {
            LocalDate day = start.plusDays(i);
            int id = CELLS[i];
            String number = String.valueOf(day.getDayOfMonth());
            if (day.equals(today)) {
                SpannableString bold = new SpannableString(number);
                bold.setSpan(new StyleSpan(Typeface.BOLD), 0, bold.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                v.setTextViewText(id, bold);
                v.setInt(id, "setBackgroundResource", todayBackground);
                if (todayBackground == 0) {
                    p.color(v, id, "setTextColor", accentLight, accentDark);
                } else {
                    p.tint(v, id, "setBackgroundTintList", accentLight, accentDark);
                    p.color(v, id, "setTextColor", 0xFFFFFFFF, 0xFF0B1230);
                }
            } else {
                // La Home può riusare le view esistenti: va tolta l'evidenza di ieri.
                v.setTextViewText(id, number);
                v.setInt(id, "setBackgroundResource", 0);
                if (day.getMonth() == today.getMonth()) {
                    primary(p, v, id);
                } else {
                    p.color(v, id, "setTextColor", 0x990B1230, 0x99FFFFFF);
                }
            }
        }
    }

    private static void bindBattery(Context c, Palette p, RemoteViews v, Battery b,
                                    int accentLight, int accentDark, boolean showStatus) {
        boolean known = b.level >= 0;
        boolean low = known && !b.charging && b.level <= LOW_BATTERY;

        String status = "";
        if (!known) status = c.getString(R.string.widget_battery_unavailable);
        else if (b.charging) status = c.getString(R.string.widget_battery_charging);
        else if (low) status = c.getString(R.string.widget_battery_low);

        v.setTextViewText(R.id.widget_battery_level, known
                ? c.getString(R.string.widget_battery_level, b.level)
                : c.getString(R.string.widget_battery_missing));
        primary(p, v, R.id.widget_battery_level);
        v.setTextViewText(R.id.widget_battery_status, showStatus ? status : "");
        secondary(p, v, R.id.widget_battery_status);

        v.setImageViewResource(R.id.widget_battery_icon, !known ? R.drawable.ic_widget_battery_unknown
                : b.charging ? R.drawable.ic_widget_battery_charging : R.drawable.ic_widget_battery);
        p.color(v, R.id.widget_battery_icon, "setColorFilter", 0xFF0B1230, 0xFFFFFFFF);

        v.setProgressBar(R.id.widget_battery_bar, 100, Math.max(0, b.level), false);
        p.tint(v, R.id.widget_battery_bar, "setProgressTintList",
                low ? 0xFFB3261E : accentLight, low ? 0xFFFF8A80 : accentDark);
        p.tint(v, R.id.widget_battery_bar, "setProgressBackgroundTintList", 0x330B1230, 0x40FFFFFF);

        String description;
        if (!known) description = c.getString(R.string.widget_battery_description_missing);
        else if (status.isEmpty()) description = c.getString(R.string.widget_battery_description, b.level);
        else description = c.getString(R.string.widget_battery_description_status,
                    b.level, status.toLowerCase(Locale.ITALY));
        v.setContentDescription(R.id.widget_battery, description);
        v.setOnClickPendingIntent(R.id.widget_battery,
                activity(c, 2, new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)));
    }

    private static int withAlpha(int rgb, float alpha) {
        return Math.round(alpha * 255) << 24 | rgb;
    }

    private static void textSize(RemoteViews v, int id, float dp) {
        v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp);
    }

    private static void primary(Palette p, RemoteViews v, int id) {
        p.color(v, id, "setTextColor", 0xFF0B1230, 0xFFFFFFFF);
    }

    private static void secondary(Palette p, RemoteViews v, int id) {
        p.color(v, id, "setTextColor", 0xD90B1230, 0xD9FFFFFF);
    }

    private static PendingIntent calendarIntent(Context c) {
        Uri now = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                .appendPath(String.valueOf(System.currentTimeMillis())).build();
        Intent view = new Intent(Intent.ACTION_VIEW, now);
        if (view.resolveActivity(c.getPackageManager()) == null) {
            view = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR);
        }
        return activity(c, 1, view);
    }

    private static PendingIntent activity(Context c, int requestCode, Intent i) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static String format(LocalDate d, String pattern) {
        return d.format(DateTimeFormatter.ofPattern(pattern, Locale.ITALY));
    }
}

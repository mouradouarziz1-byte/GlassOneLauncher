package com.glassone.launcher;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Widget con data, calendario del mese e batteria.
 *
 * Nessun servizio attivo: un allarme inesatto che NON risveglia il telefono aggiorna la batteria
 * circa ogni 15 minuti e la data dopo mezzanotte. updatePeriodMillis (6 ore) è solo una riserva.
 */
public class GlassWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_REFRESH = "com.glassone.launcher.widget.REFRESH";
    private static final long REFRESH_MS = 15 * 60 * 1000L;
    /** Finestra minima accettata da Android 12+ per gli allarmi inesatti. */
    private static final long WINDOW_MS = 10 * 60 * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, GlassWidgetProvider.class));
            if (ids.length > 0) onUpdate(context, manager, ids);
            return;
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        scheduleNext(context);
        GlassWidgetRenderer.Battery battery = GlassWidgetRenderer.Battery.read(context);
        LocalDate today = LocalDate.now();
        for (int id : ids) {
            manager.updateAppWidget(id, GlassWidgetRenderer.build(
                    context, GlassWidgetPrefs.load(context, id), today, battery));
        }
    }

    static void updateOne(Context context, int id) {
        new GlassWidgetProvider().onUpdate(context, AppWidgetManager.getInstance(context), new int[]{id});
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        GlassWidgetPrefs.delete(context, ids);
    }

    @Override
    public void onRestored(Context context, int[] oldIds, int[] newIds) {
        GlassWidgetPrefs.remap(context, oldIds, newIds);
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) alarms.cancel(refreshIntent(context));
    }

    private static void scheduleNext(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) return;
        long midnight = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long next = Math.min(System.currentTimeMillis() + REFRESH_MS, midnight);
        // RTC (non RTC_WAKEUP): a schermo spento aspetta il prossimo risveglio del telefono.
        alarms.setWindow(AlarmManager.RTC, next, WINDOW_MS, refreshIntent(context));
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent i = new Intent(context, GlassWidgetProvider.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}

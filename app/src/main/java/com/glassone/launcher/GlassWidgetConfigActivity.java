package com.glassone.launcher;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.time.LocalDate;

/** Opzioni del widget: si apre quando lo aggiungi e, in seguito, dalle sue impostazioni. */
public class GlassWidgetConfigActivity extends Activity {

    private static final int[] THEME_LABELS = {
            R.string.widget_config_theme_auto,
            R.string.widget_config_theme_light,
            R.string.widget_config_theme_dark
    };

    private int widgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private GlassWidgetPrefs prefs;
    private GlassWidgetRenderer.Battery battery;
    private FrameLayout preview;
    private TextView transparencyLabel;
    private final TextView[] themeButtons = new TextView[THEME_LABELS.length];
    private final View[] swatches = new View[GlassWidgetRenderer.ACCENT_DARK.length];

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        widgetId = getIntent().getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        // Se si esce senza salvare, la Home non aggiunge il widget.
        setResult(RESULT_CANCELED, resultIntent());

        AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
        if (info == null || !GlassWidgetProvider.class.getName().equals(info.provider.getClassName())) {
            finish();
            return;
        }

        prefs = GlassWidgetPrefs.load(this, widgetId);
        if (state != null) {
            prefs.theme = state.getInt("theme", prefs.theme);
            prefs.accent = state.getInt("accent", prefs.accent);
            prefs.transparency = state.getInt("transparency", prefs.transparency);
        }
        battery = GlassWidgetRenderer.Battery.read(this);
        setContentView(buildUi());
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (prefs == null) return;
        out.putInt("theme", prefs.theme);
        out.putInt("accent", prefs.accent);
        out.putInt("transparency", prefs.transparency);
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF101828);
        scroll.setClipToPadding(false);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsets.CONSUMED;
        });

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(20), dp(20), dp(20));
        scroll.addView(page);

        TextView title = text(getString(R.string.widget_config_title), 24, true);
        title.setAccessibilityHeading(true);
        page.addView(title);

        // Sfondo con i colori del launcher per valutare la trasparenza.
        preview = new FrameLayout(this);
        GradientDrawable aurora = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF2F7BC4, 0xFF123A73, 0xFF6A3BB0, 0xFF11172E});
        aurora.setCornerRadius(dp(24));
        preview.setBackground(aurora);
        preview.setPadding(dp(12), dp(20), dp(12), dp(20));
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(216));
        previewLp.topMargin = dp(18);
        page.addView(preview, previewLp);

        page.addView(label(getString(R.string.widget_config_theme)));
        LinearLayout themes = new LinearLayout(this);
        themes.setBackground(rounded(0x14FFFFFF, 16));
        themes.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int i = 0; i < themeButtons.length; i++) {
            final int value = i;
            TextView b = text(getString(THEME_LABELS[i]), 14, false);
            b.setGravity(Gravity.CENTER);
            b.setOnClickListener(v -> {
                prefs.theme = value;
                refresh();
            });
            themeButtons[i] = b;
            themes.addView(b, new LinearLayout.LayoutParams(0, dp(48), 1f));
        }
        page.addView(themes);

        page.addView(label(getString(R.string.widget_config_color)));
        LinearLayout colors = new LinearLayout(this);
        String[] names = getResources().getStringArray(R.array.widget_accent_names);
        for (int i = 0; i < swatches.length; i++) {
            final int value = i;
            View s = new View(this);
            s.setContentDescription(names[i]);
            s.setOnClickListener(v -> {
                prefs.accent = value;
                refresh();
            });
            swatches[i] = s;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(48), dp(48));
            lp.rightMargin = dp(8);
            colors.addView(s, lp);
        }
        page.addView(colors);

        transparencyLabel = label("");
        page.addView(transparencyLabel);
        SeekBar bar = new SeekBar(this);
        bar.setMax(GlassWidgetPrefs.MAX_TRANSPARENCY);
        bar.setProgress(prefs.transparency);
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x99FFFFFF));
        bar.setContentDescription(getString(R.string.widget_config_transparency, prefs.transparency));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                prefs.transparency = value;
                s.setContentDescription(getString(R.string.widget_config_transparency, value));
                refresh();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        page.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        TextView save = text(getString(R.string.widget_config_save), 16, true);
        save.setTextColor(0xFF0B1230);
        save.setGravity(Gravity.CENTER);
        save.setBackground(rounded(0xFF9DC7FF, 18));
        save.setOnClickListener(v -> save());
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        saveLp.topMargin = dp(20);
        page.addView(save, saveLp);
        return scroll;
    }

    private void refresh() {
        for (int i = 0; i < themeButtons.length; i++) {
            boolean on = i == prefs.theme;
            themeButtons[i].setSelected(on);
            themeButtons[i].setTextColor(on ? 0xFF0B1230 : 0xFFFFFFFF);
            themeButtons[i].setBackground(on ? rounded(0xFF9DC7FF, 12) : null);
        }
        for (int i = 0; i < swatches.length; i++) {
            boolean on = i == prefs.accent;
            GradientDrawable dot = rounded(GlassWidgetRenderer.ACCENT_DARK[i], 24);
            // L'anello del colore dello sfondo separa il bordo bianco dalla tinta.
            GradientDrawable gap = rounded(0xFF101828, 24);
            GradientDrawable ring = rounded(on ? 0xFFFFFFFF : 0xFF101828, 24);
            android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{ring, gap, dot});
            layers.setLayerInset(1, dp(2), dp(2), dp(2), dp(2));
            layers.setLayerInset(2, dp(6), dp(6), dp(6), dp(6));
            swatches[i].setBackground(layers);
            swatches[i].setSelected(on);
        }
        transparencyLabel.setText(getString(R.string.widget_config_transparency, prefs.transparency));

        preview.removeAllViews();
        View widget = GlassWidgetRenderer.buildLayout(
                this, R.layout.widget_medium, false, prefs, LocalDate.now(), battery).apply(this, preview);
        preview.addView(widget);
        // L'anteprima è solo da guardare: un velo trasparente ferma i tocchi.
        View shield = new View(this);
        shield.setClickable(true);
        shield.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        preview.addView(shield);
    }

    private void save() {
        prefs.save(this, widgetId);
        GlassWidgetProvider.updateOne(this, widgetId);
        setResult(RESULT_OK, resultIntent());
        finish();
    }

    private Intent resultIntent() {
        return new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
    }

    private TextView label(String s) {
        TextView v = text(s, 14, false);
        v.setTextColor(0xCCFFFFFF);
        v.setPadding(0, dp(22), 0, dp(10));
        return v;
    }

    private TextView text(String s, float sp, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextColor(0xFFFFFFFF);
        v.setTextSize(sp);
        v.setTypeface(Typeface.create("sans", bold ? Typeface.BOLD : Typeface.NORMAL));
        return v;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}

package com.vivid;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.*;

public class MainActivity extends Activity {
    static final int ACCENT = 0xFFFF2D6F;
    LinearLayout root;
    TextView log;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        root.setPadding(64, 140, 64, 64);
        text("VIVID", 36);
        SeekBar sat = slider("Насыщенность", "s", 0, 200, 150);
        SeekBar con = slider("Контраст", "c", 50, 150, 115);
        button("Включить", ACCENT, () -> {
            Fx.prefs(this).edit().putInt("s", sat.getProgress()).putInt("c", con.getProgress()).apply();
            apply(true);
        });
        button("Выключить", 0xFF222222, () -> apply(false));
        log = text("", 14);
        setContentView(root);
    }

    void apply(boolean on) {
        Fx.set(getApplicationContext(), on, e -> log.setText(e != null ? e : on ? "Включено" : "Выключено"));
    }

    TextView text(String value, int size) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(0xFFFFFFFF);
        v.setPadding(0, 32, 0, 16);
        root.addView(v);
        return v;
    }

    SeekBar slider(String name, String key, int min, int max, int def) {
        int start = Fx.prefs(this).getInt(key, def);
        TextView label = text(name + ": " + start + "%", 18);
        SeekBar bar = new SeekBar(this);
        bar.setMin(min);
        bar.setMax(max);
        bar.setProgress(start);
        bar.setThumbTintList(ColorStateList.valueOf(ACCENT));
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { label.setText(name + ": " + v + "%"); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        root.addView(bar);
        return bar;
    }

    void button(String title, int color, Runnable action) {
        Button btn = new Button(this);
        btn.setText(title);
        btn.setTextColor(0xFFFFFFFF);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(40);
        btn.setBackground(bg);
        btn.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = 40;
        root.addView(btn, lp);
    }
}

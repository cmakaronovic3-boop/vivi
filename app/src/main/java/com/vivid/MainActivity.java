package com.vivid;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    static final int ACCENT = 0xFFFF2D6F;
    LinearLayout root;
    TextView status, log;
    boolean want = true;
    final Shizuku.OnBinderReceivedListener ready = () -> refresh();
    final Shizuku.OnRequestPermissionResultListener asked = (code, result) -> {
        refresh();
        if (result == PackageManager.PERMISSION_GRANTED) apply(want);
        else log.setText("Доступ отклонён. Откройте Shizuku и разрешите доступ для Vivid.");
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(64, 120, 64, 64);
        text("VIVID", 36);
        status = text("", 16);
        SeekBar sat = slider("Насыщенность (яркость цветов)", "s", 0, 200, 150);
        SeekBar con = slider("Контраст (разница светлого и тёмного)", "c", 50, 150, 115);
        text("100% — как обычно", 13);
        button("Включить", ACCENT, () -> {
            Fx.prefs(this).edit().putInt("s", sat.getProgress()).putInt("c", con.getProgress()).apply();
            apply(true);
        });
        button("Выключить", 0xFF222222, () -> apply(false));
        log = text("", 15);
        log.setTextIsSelectable(true);
        text("Как пользоваться:\n1. Запустите Shizuku.\n2. Нажмите «Включить» и разрешите доступ.\n3. Добавьте кнопку Vivid в шторку (значок карандаша).\n\nПосле перезагрузки телефона запустите Shizuku заново.", 14);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF000000);
        scroll.addView(root);
        setContentView(scroll);
        Shizuku.addBinderReceivedListenerSticky(ready);
        Shizuku.addRequestPermissionResultListener(asked);
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(ready);
        Shizuku.removeRequestPermissionResultListener(asked);
        super.onDestroy();
    }

    void refresh() {
        boolean run = Shizuku.pingBinder();
        boolean ok = run && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        status.setText(!run ? "❌ Shizuku не запущен" : !ok ? "⚠️ Нет доступа: нажмите «Включить»" : "✅ Shizuku готов");
    }

    void apply(boolean on) {
        want = on;
        log.setText("Подождите…");
        Fx.set(getApplicationContext(), on, e -> {
            log.setText(e != null ? e : on ? "✅ Цвета включены" : "Обычные цвета возвращены");
            refresh();
        });
    }

    TextView text(String value, int size) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(0xFFFFFFFF);
        v.setPadding(0, 28, 0, 12);
        root.addView(v);
        return v;
    }

    SeekBar slider(String name, String key, int min, int max, int def) {
        int start = Fx.prefs(this).getInt(key, def);
        TextView label = text(name + ": " + start + "%", 17);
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
        lp.topMargin = 32;
        root.addView(btn, lp);
    }
}

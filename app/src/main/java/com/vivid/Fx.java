package com.vivid;

import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.Scanner;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

class Fx {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("fx", 0); }
    static int boot(Context c) { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0); }
    static boolean isOn(Context c) { return prefs(c).getInt("boot", -1) == boot(c); }

    static String read(InputStream stream) {
        Scanner in = new Scanner(stream).useDelimiter("\\A");
        return in.hasNext() ? in.next() : "";
    }

    static String info(String detail) {
        return "\n\nПодробности (пришлите скриншот): " + Build.MANUFACTURER + " " + Build.MODEL
                + ", Android " + Build.VERSION.RELEASE + "\n" + detail;
    }

    static void set(Context ctx, boolean on, Consumer<String> done) {
        float s = prefs(ctx).getInt("s", 150) / 100f, c = prefs(ctx).getInt("c", 115) / 100f, t = (1 - c) / 2;
        String z = " f 0", d = " f " + c;
        String cmd = on
                ? "service call SurfaceFlinger 1022 f " + s + " && service call SurfaceFlinger 1015 i32 1"
                  + d + z + z + z + z + d + z + z + z + z + d + z + " f " + t + " f " + t + " f " + t + " f 1"
                : "service call SurfaceFlinger 1022 f 1 && service call SurfaceFlinger 1015 i32 0";
        new Thread(() -> {
            String error = null;
            try {
                for (int i = 0; i < 20 && !Shizuku.pingBinder(); i++) Thread.sleep(100);
                boolean shizuku = Shizuku.pingBinder();
                if (shizuku && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    Shizuku.requestPermission(1);
                    error = "Нужно разрешение\nРазрешите доступ в окне Shizuku.";
                } else {
                    Process p;
                    if (shizuku) {
                        Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                        m.setAccessible(true);
                        p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                    } else {
                        p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                    }
                    String out = read(p.getInputStream()) + read(p.getErrorStream());
                    if (p.waitFor() != 0 || out.contains("Error")) {
                        error = "Телефон не дал изменить цвета\nНа Xiaomi включите «Отладка по USB (настройки безопасности)», перезагрузите телефон и снова запустите Shizuku." + info(out);
                    } else {
                        prefs(ctx).edit().putInt("boot", on ? boot(ctx) : -1).apply();
                    }
                }
            } catch (Exception e) {
                Throwable x = e.getCause() != null ? e.getCause() : e;
                error = (Shizuku.pingBinder() ? "Не удалось выполнить команду"
                        : "Shizuku не запущен\nОткройте Shizuku, нажмите «Запуск» и вернитесь в Vivid.") + info(x.toString());
            }
            String result = error;
            new Handler(Looper.getMainLooper()).post(() -> done.accept(result));
        }).start();
    }
}

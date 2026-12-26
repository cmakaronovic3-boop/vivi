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
        int percent = prefs(ctx).getInt("s", 150);
        float s = on ? percent / 100f : 1f, c = prefs(ctx).getInt("c", 115) / 100f, t = (1 - c) / 2;
        String z = " f 0", d = " f " + c;
        String matrix = on
                ? " i32 1" + d + z + z + z + z + d + z + z + z + z + d + z + " f " + t + " f " + t + " f " + t + " f 1"
                : " i32 0";
        // Если SurfaceFlinger запрещён, пишем насыщенность в свойство: она читается при загрузке
        String cmd = "r=$(service call SurfaceFlinger 1022 f " + s + " 2>&1); case \"$r\" in "
                + "*\"not permitted\"*) setprop persist.sys.sf.color_saturation " + s + " && echo REBOOT ;; "
                + "*) echo \"$r\"; service call SurfaceFlinger 1015" + matrix + " ;; esac";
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
                    int code = p.waitFor();
                    if (out.contains("REBOOT")) {
                        error = on ? "Перезагрузите телефон\nНасыщенность " + percent + "% записана. Контраст этим способом не меняется. Если после перезагрузки цвета те же, телефон это значение не использует."
                                : "Перезагрузите телефон\nОбычная насыщенность записана.";
                    } else if (code != 0 || out.contains("Error")) {
                        error = "Без root не получилось\nТелефон не дал изменить цвета." + info(out);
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

package com.vivid;

import android.content.*;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.lang.reflect.Method;
import java.util.Scanner;
import java.util.function.Consumer;
import rikka.shizuku.Shizuku;

class Fx {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("fx", 0); }
    static int boot(Context c) { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0); }
    // после перезагрузки эффект сбрасывается, поэтому помним номер загрузки
    static boolean isOn(Context c) { return prefs(c).getInt("boot", -1) == boot(c); }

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
                Process p;
                if (Shizuku.pingBinder()) {
                    if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                        Shizuku.requestPermission(1);
                        throw new Exception("разрешите доступ в Shizuku и повторите");
                    }
                    Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
                    m.setAccessible(true);
                    p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd}, null, null);
                } else {
                    p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                }
                Scanner in = new Scanner(p.getInputStream()).useDelimiter("\\A");
                String out = in.hasNext() ? in.next() : "";
                if (p.waitFor() != 0 || out.contains("Error")) throw new Exception(out);
                prefs(ctx).edit().putInt("boot", on ? boot(ctx) : -1).apply();
            } catch (Exception e) {
                error = "Не получилось (Shizuku запущен?): " + e.getMessage();
            }
            String result = error;
            new Handler(Looper.getMainLooper()).post(() -> done.accept(result));
        }).start();
    }
}

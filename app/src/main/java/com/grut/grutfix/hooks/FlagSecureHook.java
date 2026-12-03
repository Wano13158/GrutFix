package com.grut.grutfix.hooks;

import android.util.Log;
import android.view.SurfaceView;
import android.view.Window;
import android.view.WindowManager;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;

public final class FlagSecureHook {
    private static final String TAG = "GrutFix";

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. Window.setFlags(int flags, int mask)
        try {
            Method setFlags = Window.class.getMethod("setFlags", Integer.TYPE, Integer.TYPE);
            xposed.hook(setFlags).intercept(chain -> {
                int flags = (Integer) chain.getArg(0);
                int mask = (Integer) chain.getArg(1);
                if (Prefs.flagSecure) {
                    flags &= ~WindowManager.LayoutParams.FLAG_SECURE;
                    mask &= ~WindowManager.LayoutParams.FLAG_SECURE;
                }
                return chain.proceed(new Object[]{flags, mask});
            });
            xposed.log(Log.INFO, TAG, "FlagSecure: Window.setFlags hooked");
        } catch (Throwable t) {
            xposed.log(Log.WARN, TAG, "FlagSecure: Window.setFlags hook error: " + t.getMessage());
        }

        // 2. Window.setAttributes(WindowManager.LayoutParams)
        try {
            Method setAttributes = Window.class.getMethod("setAttributes", WindowManager.LayoutParams.class);
            xposed.hook(setAttributes).intercept(chain -> {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) chain.getArg(0);
                if (lp != null && Prefs.flagSecure) {
                    lp.flags &= ~WindowManager.LayoutParams.FLAG_SECURE;
                }
                return chain.proceed();
            });
            xposed.log(Log.INFO, TAG, "FlagSecure: Window.setAttributes hooked");
        } catch (Throwable t) {
            xposed.log(Log.WARN, TAG, "FlagSecure: Window.setAttributes hook error: " + t.getMessage());
        }

        // 3. SurfaceView.setSecure(boolean)
        try {
            Method setSecure = SurfaceView.class.getMethod("setSecure", Boolean.TYPE);
            xposed.hook(setSecure).intercept(chain -> {
                if (Prefs.flagSecure) {
                    return chain.proceed(new Object[]{false});
                }
                return chain.proceed();
            });
            xposed.log(Log.INFO, TAG, "FlagSecure: SurfaceView.setSecure hooked");
        } catch (Throwable t) {
            xposed.log(Log.WARN, TAG, "FlagSecure: SurfaceView.setSecure hook error: " + t.getMessage());
        }
    }
}

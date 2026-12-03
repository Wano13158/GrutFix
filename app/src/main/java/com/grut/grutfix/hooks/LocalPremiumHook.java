package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;

public final class LocalPremiumHook {

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. UserConfig.isPremium
        try {
            Class<?> userConfigClass = classLoader.loadClass("org.telegram.messenger.UserConfig");
            for (Method m : userConfigClass.getDeclaredMethods()) {
                if ("isPremium".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.localPremium) {
                            return true;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "LocalPremium: UserConfig hook error: " + t.getMessage());
        }

        // 2. StoriesController.isPremium
        try {
            Class<?> storiesControllerClass = classLoader.loadClass("org.telegram.ui.Stories.StoriesController");
            for (Method m : storiesControllerClass.getDeclaredMethods()) {
                if ("isPremium".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.localPremium) {
                            return true;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "LocalPremium: StoriesController hook error: " + t.getMessage());
        }
    }
}

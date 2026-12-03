package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class AntiDeleteHook {

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        try {
            Class<?> messagesControllerClass = classLoader.loadClass("org.telegram.messenger.MessagesController");

            // Hook processUpdateArray to filter incoming delete message updates
            for (Method method : messagesControllerClass.getDeclaredMethods()) {
                Class<?>[] paramTypes = method.getParameterTypes();
                if (paramTypes.length == 5
                        && paramTypes[0] == ArrayList.class
                        && paramTypes[1] == ArrayList.class
                        && paramTypes[2] == ArrayList.class
                        && paramTypes[3] == Boolean.TYPE
                        && paramTypes[4] == Integer.TYPE) {

                    xposed.hook(method).intercept(chain -> {
                        if (!Prefs.antiDelete) {
                            return chain.proceed();
                        }
                        try {
                            ArrayList<?> updates = (ArrayList<?>) chain.getArg(0);
                            if (updates != null && !updates.isEmpty()) {
                                ArrayList<Object> filtered = new ArrayList<>();
                                for (Object update : updates) {
                                    if (update != null) {
                                        String className = update.getClass().getName();
                                        if (className.endsWith("TL_updateDeleteMessages")
                                                || className.endsWith("TL_updateDeleteChannelMessages")) {
                                            // Intercept delete update!
                                            continue;
                                        }
                                    }
                                    filtered.add(update);
                                }
                                List<Object> newArgs = new ArrayList<>(chain.getArgs());
                                newArgs.set(0, filtered);
                                return chain.proceed(newArgs.toArray());
                            }
                        } catch (Throwable ignored) {
                        }
                        return chain.proceed();
                    });
                    break;
                }
            }

            // Hook deleteMessages to prevent local deletion in secret chats if enabled
            for (Method method : messagesControllerClass.getDeclaredMethods()) {
                if ("deleteMessages".equals(method.getName())) {
                    Class<?>[] paramTypes = method.getParameterTypes();
                    if (paramTypes.length >= 2 && paramTypes[0] == ArrayList.class) {
                        xposed.hook(method).intercept(chain -> {
                            if (!Prefs.antiDelete && !Prefs.secretSave) {
                                return chain.proceed();
                            }
                            try {
                                ArrayList<?> mids = (ArrayList<?>) chain.getArg(0);
                                if (mids != null) {
                                    for (Object mid : mids) {
                                        if (mid instanceof Integer && ((Integer) mid) < 0) {
                                            if (Prefs.secretSave) {
                                                return null; // Skip deletion
                                            }
                                        }
                                    }
                                }
                            } catch (Throwable ignored) {
                            }
                            return chain.proceed();
                        });
                        break;
                    }
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "AntiDeleteHook install error: " + t.getMessage());
        }
    }
}

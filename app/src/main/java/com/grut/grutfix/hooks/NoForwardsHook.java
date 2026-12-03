package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;

public final class NoForwardsHook {

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. MessagesController.isChatNoForwards
        try {
            Class<?> messagesControllerClass = classLoader.loadClass("org.telegram.messenger.MessagesController");
            for (Method m : messagesControllerClass.getDeclaredMethods()) {
                if ("isChatNoForwards".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.noForwards) {
                            return false;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "NoForwards: isChatNoForwards hook error: " + t.getMessage());
        }

        // 2. ChatActivity.hasSelectedNoforwardsMessage
        try {
            Class<?> chatActivityClass = classLoader.loadClass("org.telegram.ui.ChatActivity");
            for (Method m : chatActivityClass.getDeclaredMethods()) {
                if ("hasSelectedNoforwardsMessage".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.noForwards) {
                            return false;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "NoForwards: hasSelectedNoforwardsMessage hook error: " + t.getMessage());
        }

        // 3. MessageObject hooks: canForwardMessage, isCopyRestricted, isSecret
        try {
            Class<?> messageObjectClass = classLoader.loadClass("org.telegram.messenger.MessageObject");
            for (Method m : messageObjectClass.getDeclaredMethods()) {
                if ("canForwardMessage".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.noForwards) {
                            return true;
                        }
                        return chain.proceed();
                    });
                } else if ("isCopyRestricted".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.noForwards) {
                            return false;
                        }
                        return chain.proceed();
                    });
                } else if ("isSecret".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.secretSave) {
                            return false;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "NoForwards: MessageObject hook error: " + t.getMessage());
        }
    }
}

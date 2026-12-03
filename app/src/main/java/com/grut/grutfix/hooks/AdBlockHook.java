package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;
import java.util.ArrayList;

public final class AdBlockHook {

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. ChatActivity.addSponsoredMessages
        try {
            Class<?> chatActivityClass = classLoader.loadClass("org.telegram.ui.ChatActivity");
            for (Method m : chatActivityClass.getDeclaredMethods()) {
                if ("addSponsoredMessages".equals(m.getName())) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.adBlock) {
                            return null;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "AdBlock: addSponsoredMessages hook error: " + t.getMessage());
        }

        // 2. MessagesController sponsored messages methods
        try {
            Class<?> messagesControllerClass = classLoader.loadClass("org.telegram.messenger.MessagesController");
            for (Method m : messagesControllerClass.getDeclaredMethods()) {
                if ("getSponsoredMessages".equals(m.getName())) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.adBlock) {
                            return new ArrayList<>();
                        }
                        return chain.proceed();
                    });
                } else if ("getSponsoredMessagesCount".equals(m.getName())) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.adBlock) {
                            return 0;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "AdBlock: MessagesController hook error: " + t.getMessage());
        }
    }
}

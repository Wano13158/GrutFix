package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;

public final class GhostModeHook {

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. Ghost Typing
        try {
            Class<?> delegateClass = null;
            try {
                delegateClass = classLoader.loadClass("org.telegram.ui.ChatActivity$ChatActivityEnterViewDelegate");
            } catch (ClassNotFoundException ignored) {
            }

            if (delegateClass != null) {
                for (Method m : delegateClass.getDeclaredMethods()) {
                    if ("needSendTyping".equals(m.getName())) {
                        xposed.hook(m).intercept(chain -> {
                            if (Prefs.ghostTyping) {
                                return null;
                            }
                            return chain.proceed();
                        });
                    }
                }
            }

            Class<?> messagesControllerClass = classLoader.loadClass("org.telegram.messenger.MessagesController");
            for (Method m : messagesControllerClass.getDeclaredMethods()) {
                if ("sendTyping".equals(m.getName())) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.ghostTyping) {
                            return null;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "Ghost typing hook error: " + t.getMessage());
        }

        // 2. Ghost Stories (markStoryAsRead -> false)
        try {
            Class<?> storiesControllerClass = classLoader.loadClass("org.telegram.ui.Stories.StoriesController");
            for (Method m : storiesControllerClass.getDeclaredMethods()) {
                if ("markStoryAsRead".equals(m.getName()) && m.getReturnType() == Boolean.TYPE) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.ghostStories) {
                            return false;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "Ghost stories hook error: " + t.getMessage());
        }

        // 3. Ghost Read (markDialogAsRead / sendReadHistory)
        try {
            Class<?> messagesControllerClass = classLoader.loadClass("org.telegram.messenger.MessagesController");
            for (Method m : messagesControllerClass.getDeclaredMethods()) {
                if ("markDialogAsRead".equals(m.getName()) || "sendReadHistory".equals(m.getName())) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.ghostRead) {
                            return null;
                        }
                        return chain.proceed();
                    });
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, "GrutFix", "Ghost read history hook error: " + t.getMessage());
        }
    }
}

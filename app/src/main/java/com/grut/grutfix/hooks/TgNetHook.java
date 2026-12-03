package com.grut.grutfix.hooks;

import android.util.Log;
import com.grut.grutfix.Prefs;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public final class TgNetHook {
    private static final String TAG = "GrutFix";
    private static final ConcurrentHashMap<String, Field> FIELD_CACHE = new ConcurrentHashMap<>();

    public static void install(final XposedInterface xposed, final ClassLoader classLoader) {
        // 1. Hook ConnectionsManager.sendRequestInternal
        try {
            Class<?> connManagerClass = classLoader.loadClass("org.telegram.tgnet.ConnectionsManager");

            for (Method m : connManagerClass.getDeclaredMethods()) {
                if ("sendRequestInternal".equals(m.getName()) && m.getParameterCount() >= 6) {
                    xposed.hook(m).intercept(chain -> {
                        Object tlRequest = chain.getArg(0);
                        Object delegate = chain.getArg(1);

                        if (tlRequest != null) {
                            String reqName = tlRequest.getClass().getName();

                            // Ghost Typing: drop setTyping requests
                            if (Prefs.ghostTyping && reqName.contains("setTyping")) {
                                return null;
                            }

                            // Ghost Read: drop readHistory requests if enabled
                            if (Prefs.ghostRead && (reqName.contains("readHistory") || reqName.contains("readMessageContents"))) {
                                return null;
                            }

                            // Ghost Stories: drop story read/increment requests
                            if (Prefs.ghostStories && (reqName.contains("readStories") || reqName.contains("incrementStoryViews"))) {
                                return null;
                            }

                            // AdBlock: drop getSponsoredMessages and return empty result immediately
                            if (Prefs.adBlock && reqName.contains("getSponsoredMessages")) {
                                if (delegate != null) {
                                    try {
                                        Class<?> emptyClass = classLoader.loadClass("org.telegram.tgnet.TLRPC$TL_messages_sponsoredMessagesEmpty");
                                        Object emptyObj = emptyClass.getDeclaredConstructor().newInstance();
                                        for (Method dm : delegate.getClass().getMethods()) {
                                            if ("run".equals(dm.getName()) && dm.getParameterCount() == 2) {
                                                dm.invoke(delegate, emptyObj, null);
                                                break;
                                            }
                                        }
                                    } catch (Throwable ignored) {}
                                }
                                return null;
                            }

                            // AdBlock: drop sponsored views and clicks telemetry
                            if (Prefs.adBlock && (reqName.contains("viewSponsoredMessage") || reqName.contains("clickSponsoredMessage") || reqName.contains("reportSponsoredMessage"))) {
                                return null;
                            }

                            // Ghost Online: force offline flag
                            if (reqName.contains("TL_account_updateStatus")) {
                                try {
                                    Field f = getCachedField(tlRequest.getClass(), "offline");
                                    if (f != null && f.getType() == boolean.class) {
                                        f.setBoolean(tlRequest, true);
                                    }
                                } catch (Throwable ignored) {}
                            }

                            // No-Forwards: clear outgoing noforwards flag on forwarded or sent messages
                            if (Prefs.noForwards) {
                                try {
                                    Field f = getCachedField(tlRequest.getClass(), "noforwards");
                                    if (f != null && f.getType() == boolean.class) {
                                        f.setBoolean(tlRequest, false);
                                    }
                                } catch (Throwable ignored) {}
                            }
                        }

                        return chain.proceed();
                    });

                    xposed.log(Log.INFO, TAG, "TgNet: ConnectionsManager.sendRequestInternal hooked");
                    break;
                }
            }
        } catch (Throwable t) {
            xposed.log(Log.WARN, TAG, "TgNet: ConnectionsManager hook failed: " + t.getMessage(), t);
        }

        // 2. Hook VideoAds (Video ad prevention)
        try {
            Class<?> videoAdsClass = classLoader.loadClass("org.telegram.messenger.video.VideoAds");
            for (Method m : videoAdsClass.getDeclaredMethods()) {
                String name = m.getName();
                if ("load".equals(name) || "show".equals(name) || "schedule".equals(name)) {
                    xposed.hook(m).intercept(chain -> {
                        if (Prefs.adBlock) {
                            return null;
                        }
                        return chain.proceed();
                    });
                }
            }
            xposed.log(Log.INFO, TAG, "TgNet: VideoAds hooks installed");
        } catch (Throwable t) {
            xposed.log(Log.WARN, TAG, "TgNet: VideoAds hook failed: " + t.getMessage());
        }

        // 3. Targeted TLObject.readParams hooks (High performance, zero global GC thrashing)
        hookClassReadParams(xposed, classLoader, new String[]{
                // Individual Messages
                "org.telegram.tgnet.TLRPC$TL_message",
                "org.telegram.tgnet.TLRPC$TL_messageService",
                "org.telegram.tgnet.tl.TL_ephemeral$EphemeralMessage"
        }, TgNetHook::sanitizeMessage);

        hookClassReadParams(xposed, classLoader, new String[]{
                // Chats & Channels
                "org.telegram.tgnet.TLRPC$TL_channel",
                "org.telegram.tgnet.TLRPC$TL_chat",
                "org.telegram.tgnet.TLRPC$TL_chatForbidden",
                "org.telegram.tgnet.TLRPC$TL_channelForbidden"
        }, TgNetHook::sanitizeChat);

        hookClassReadParams(xposed, classLoader, new String[]{
                // Stories
                "org.telegram.tgnet.tl.TL_stories$StoryItem",
                "org.telegram.tgnet.tl.TL_stories$TL_storyItem"
        }, TgNetHook::sanitizeStory);

        hookClassReadParams(xposed, classLoader, new String[]{
                // Users (ONLY self account gets premium!)
                "org.telegram.tgnet.TLRPC$TL_user",
                "org.telegram.tgnet.TLRPC$TL_userFull"
        }, TgNetHook::sanitizeUser);

        hookClassReadParams(xposed, classLoader, new String[]{
                // Sponsored Messages
                "org.telegram.tgnet.TLRPC$TL_messages_sponsoredMessages"
        }, TgNetHook::sanitizeSponsoredMessages);

        hookClassReadParams(xposed, classLoader, new String[]{
                // Updates & Difference (Anti-Delete and container sanitization)
                "org.telegram.tgnet.TLRPC$TL_updates",
                "org.telegram.tgnet.TLRPC$TL_updatesCombined",
                "org.telegram.tgnet.TLRPC$TL_updateShort",
                "org.telegram.tgnet.TLRPC$TL_updateShortChatMessage",
                "org.telegram.tgnet.TLRPC$TL_updateShortMessage",
                "org.telegram.tgnet.TLRPC$TL_updates_difference",
                "org.telegram.tgnet.TLRPC$TL_updates_differenceSlice",
                "org.telegram.tgnet.TLRPC$TL_updates_channelDifference",
                "org.telegram.tgnet.TLRPC$TL_updates_channelDifferenceTooLong",
                "org.telegram.tgnet.TLRPC$TL_messages_messages",
                "org.telegram.tgnet.TLRPC$TL_messages_messagesSlice",
                "org.telegram.tgnet.TLRPC$TL_messages_channelMessages",
                "org.telegram.tgnet.TLRPC$TL_messages_dialogs",
                "org.telegram.tgnet.TLRPC$TL_messages_dialogsSlice",
                "org.telegram.tgnet.TLRPC$TL_messages_peerDialogs"
        }, TgNetHook::sanitizeContainer);

        xposed.log(Log.INFO, TAG, "TgNet: Optimized readParams hooks registered");
    }

    @FunctionalInterface
    interface ObjectSanitizer {
        void sanitize(Object obj);
    }

    private static void hookClassReadParams(XposedInterface xposed, ClassLoader cl, String[] classNames, ObjectSanitizer sanitizer) {
        for (String className : classNames) {
            try {
                Class<?> clazz = cl.loadClass(className);
                for (Method m : clazz.getDeclaredMethods()) {
                    if ("readParams".equals(m.getName()) && m.getParameterCount() == 2) {
                        xposed.hook(m).intercept(chain -> {
                            Object res = chain.proceed();
                            try {
                                Object thisObj = chain.getThisObject();
                                if (thisObj != null) {
                                    sanitizer.sanitize(thisObj);
                                }
                            } catch (Throwable ignored) {}
                            return res;
                        });
                        break;
                    }
                }
            } catch (Throwable ignored) {}
        }
    }

    public static void sanitizeMessage(Object msg) {
        if (msg == null) return;
        try {
            Class<?> clazz = msg.getClass();
            if (Prefs.noForwards) {
                Field f = getCachedField(clazz, "noforwards");
                if (f != null && f.getType() == boolean.class) {
                    f.setBoolean(msg, false);
                }
            }
            if (Prefs.secretSave) {
                Field fTtl = getCachedField(clazz, "ttl");
                if (fTtl != null && fTtl.getType() == int.class) {
                    fTtl.setInt(msg, 0);
                }
                Field fPeriod = getCachedField(clazz, "ttl_period");
                if (fPeriod != null && fPeriod.getType() == int.class) {
                    fPeriod.setInt(msg, 0);
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void sanitizeChat(Object chat) {
        if (chat == null) return;
        try {
            if (Prefs.noForwards) {
                Field f = getCachedField(chat.getClass(), "noforwards");
                if (f != null && f.getType() == boolean.class) {
                    f.setBoolean(chat, false);
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void sanitizeStory(Object story) {
        if (story == null) return;
        try {
            if (Prefs.noForwards) {
                Field f = getCachedField(story.getClass(), "noforwards");
                if (f != null && f.getType() == boolean.class) {
                    f.setBoolean(story, false);
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void sanitizeUser(Object user) {
        if (user == null) return;
        try {
            if (Prefs.localPremium) {
                Class<?> clazz = user.getClass();
                // CRITICAL FIX: Only enable Premium if this is the self account!
                Field fSelf = getCachedField(clazz, "self");
                if (fSelf != null && fSelf.getType() == boolean.class) {
                    boolean isSelf = fSelf.getBoolean(user);
                    if (!isSelf) {
                        return; // Do NOT touch other users!
                    }
                }

                Field fPremium = getCachedField(clazz, "premium");
                if (fPremium != null && fPremium.getType() == boolean.class) {
                    fPremium.setBoolean(user, true);
                }

                Field fFlags = getCachedField(clazz, "flags");
                if (fFlags != null && fFlags.getType() == int.class) {
                    int flags = fFlags.getInt(user);
                    fFlags.setInt(user, flags | (1 << 19));
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void sanitizeSponsoredMessages(Object obj) {
        if (obj == null) return;
        try {
            if (Prefs.adBlock) {
                Field f = getCachedField(obj.getClass(), "messages");
                if (f != null) {
                    Object list = f.get(obj);
                    if (list instanceof List) {
                        ((List<?>) list).clear();
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void sanitizeContainer(Object container) {
        if (container == null) return;
        try {
            Class<?> clazz = container.getClass();

            // 1. Anti-Delete: remove delete updates from update lists
            if (Prefs.antiDelete) {
                Field fUpdates = getCachedField(clazz, "updates");
                if (fUpdates != null) {
                    Object list = fUpdates.get(container);
                    if (list instanceof List) {
                        filterDeleteUpdates((List<?>) list);
                    }
                }

                Field fOther = getCachedField(clazz, "other_updates");
                if (fOther != null) {
                    Object list = fOther.get(container);
                    if (list instanceof List) {
                        filterDeleteUpdates((List<?>) list);
                    }
                }

                Field fSingle = getCachedField(clazz, "update");
                if (fSingle != null) {
                    Object u = fSingle.get(container);
                    if (u != null && isDeleteUpdate(u)) {
                        fSingle.set(container, null);
                    }
                }
            }

            // 2. Sanitize contained messages
            if (Prefs.noForwards || Prefs.secretSave) {
                Field fMessages = getCachedField(clazz, "messages");
                if (fMessages != null) {
                    Object list = fMessages.get(container);
                    if (list instanceof List) {
                        for (Object m : (List<?>) list) {
                            sanitizeMessage(m);
                        }
                    }
                }

                Field fNewMessages = getCachedField(clazz, "new_messages");
                if (fNewMessages != null) {
                    Object list = fNewMessages.get(container);
                    if (list instanceof List) {
                        for (Object m : (List<?>) list) {
                            sanitizeMessage(m);
                        }
                    }
                }
            }

            // 3. Sanitize contained chats
            if (Prefs.noForwards) {
                Field fChats = getCachedField(clazz, "chats");
                if (fChats != null) {
                    Object list = fChats.get(container);
                    if (list instanceof List) {
                        for (Object c : (List<?>) list) {
                            sanitizeChat(c);
                        }
                    }
                }
            }

            // 4. Sanitize contained users (only self user!)
            if (Prefs.localPremium) {
                Field fUsers = getCachedField(clazz, "users");
                if (fUsers != null) {
                    Object list = fUsers.get(container);
                    if (list instanceof List) {
                        for (Object u : (List<?>) list) {
                            sanitizeUser(u);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void filterDeleteUpdates(List<?> list) {
        if (list == null || list.isEmpty()) return;
        Iterator<?> it = list.iterator();
        while (it.hasNext()) {
            Object item = it.next();
            if (item != null && isDeleteUpdate(item)) {
                it.remove();
            }
        }
    }

    private static boolean isDeleteUpdate(Object u) {
        if (u == null) return false;
        String name = u.getClass().getSimpleName();
        return name.contains("DeleteMessages")
                || name.contains("DeleteChannelMessages")
                || name.contains("DeleteEphemeralMessages")
                || name.contains("DeleteScheduledMessages")
                || name.contains("DeleteQuickReply")
                || name.contains("DeleteGroupCallMessages");
    }

    private static Field getCachedField(Class<?> clazz, String fieldName) {
        String key = clazz.getName() + "#" + fieldName;
        Field f = FIELD_CACHE.get(key);
        if (f != null) return f;
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field declared = c.getDeclaredField(fieldName);
                declared.setAccessible(true);
                FIELD_CACHE.put(key, declared);
                return declared;
            } catch (NoSuchFieldException ignored) {}
        }
        return null;
    }
}

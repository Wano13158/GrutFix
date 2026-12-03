package com.grut.grutfix;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    public static final String PREF_NAME = "settings";

    public static final String KEY_ANTI_DELETE = "anti_delete";
    public static final String KEY_NO_FORWARDS = "no_forwards";
    public static final String KEY_FLAG_SECURE = "flag_secure";
    public static final String KEY_GHOST_TYPING = "ghost_typing";
    public static final String KEY_GHOST_READ = "ghost_read";
    public static final String KEY_GHOST_STORIES = "ghost_stories";
    public static final String KEY_AD_BLOCK = "ad_block";
    public static final String KEY_LOCAL_PREMIUM = "local_premium";
    public static final String KEY_SECRET_SAVE = "secret_save";

    // In-memory flags for zero-latency hook checks
    public static volatile boolean antiDelete = true;
    public static volatile boolean noForwards = true;
    public static volatile boolean flagSecure = true;
    public static volatile boolean ghostTyping = true;
    public static volatile boolean ghostRead = false;
    public static volatile boolean ghostStories = true;
    public static volatile boolean adBlock = true;
    public static volatile boolean localPremium = true;
    public static volatile boolean secretSave = true;

    private static SharedPreferences sLocalPrefs;
    private static SharedPreferences sRemotePrefs;

    public static synchronized void init(Context context) {
        if (context == null) return;
        if (sLocalPrefs == null) {
            sLocalPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            load();
        }
    }

    public static synchronized void initRemote(SharedPreferences remotePrefs) {
        if (remotePrefs != null) {
            sRemotePrefs = remotePrefs;
            load();
        }
    }

    public static void load() {
        SharedPreferences p = sRemotePrefs != null ? sRemotePrefs : sLocalPrefs;
        if (p == null) return;

        antiDelete = p.getBoolean(KEY_ANTI_DELETE, true);
        noForwards = p.getBoolean(KEY_NO_FORWARDS, true);
        flagSecure = p.getBoolean(KEY_FLAG_SECURE, true);
        ghostTyping = p.getBoolean(KEY_GHOST_TYPING, true);
        ghostRead = p.getBoolean(KEY_GHOST_READ, false);
        ghostStories = p.getBoolean(KEY_GHOST_STORIES, true);
        adBlock = p.getBoolean(KEY_AD_BLOCK, true);
        localPremium = p.getBoolean(KEY_LOCAL_PREMIUM, true);
        secretSave = p.getBoolean(KEY_SECRET_SAVE, true);
    }

    public static void set(String key, boolean value) {
        if (sLocalPrefs != null) {
            try {
                sLocalPrefs.edit().putBoolean(key, value).apply();
            } catch (Throwable ignored) {
            }
        }
        if (sRemotePrefs != null) {
            try {
                sRemotePrefs.edit().putBoolean(key, value).apply();
            } catch (Throwable ignored) {
            }
        }

        switch (key) {
            case KEY_ANTI_DELETE: antiDelete = value; break;
            case KEY_NO_FORWARDS: noForwards = value; break;
            case KEY_FLAG_SECURE: flagSecure = value; break;
            case KEY_GHOST_TYPING: ghostTyping = value; break;
            case KEY_GHOST_READ: ghostRead = value; break;
            case KEY_GHOST_STORIES: ghostStories = value; break;
            case KEY_AD_BLOCK: adBlock = value; break;
            case KEY_LOCAL_PREMIUM: localPremium = value; break;
            case KEY_SECRET_SAVE: secretSave = value; break;
        }
    }
}

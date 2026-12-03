package com.grut.grutfix;

import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import androidx.annotation.NonNull;
import com.grut.grutfix.hooks.FlagSecureHook;
import com.grut.grutfix.hooks.TgNetHook;
import com.grut.grutfix.ui.TelegramSettingsHook;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainHook extends XposedModule {
    private static final String TAG = "GrutFix";
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    private volatile String processName;

    public MainHook() {
        super();
    }

    @Override
    public void onModuleLoaded(@NonNull XposedModuleInterface.ModuleLoadedParam param) {
        this.processName = param.getProcessName();
        log(Log.INFO, TAG, "GrutFix module loaded in process: " + this.processName);
    }

    @Override
    public void onPackageReady(@NonNull XposedModuleInterface.PackageReadyParam param) {
        String packageName = param.getPackageName();
        if (!isTargetPackage(packageName)) {
            return;
        }

        // Only inject in the main Telegram UI process (not background services like :push)
        if (this.processName != null && this.processName.contains(":")) {
            return;
        }

        if (initialized.compareAndSet(false, true)) {
            ClassLoader classLoader = param.getClassLoader();
            ApplicationInfo applicationInfo = param.getApplicationInfo();
            log(Log.INFO, TAG, "Initializing GrutFix for target: " + packageName + " in process " + this.processName);

            // Connect RemotePreferences if supported by LSPosed / Vector
            try {
                if ((getFrameworkProperties() & 2) != 0) { // 2 = FRAMEWORK_PROPERTY_REMOTE_PREFERENCES
                    SharedPreferences remotePrefs = getRemotePreferences("settings");
                    Prefs.initRemote(remotePrefs);
                }
            } catch (Throwable t) {
                log(Log.WARN, TAG, "Remote preferences not available: " + t.getMessage());
            }

            // 1. Settings hook with DEX Scanner (finds obfuscated Telegram SettingsActivity & UItem)
            TelegramSettingsHook.install(this, classLoader, applicationInfo, "1.0.0");

            // 2. Core Protocol & Network hook (ConnectionsManager & TLObject - immune to R8 obfuscation)
            TgNetHook.install(this, classLoader);

            // 3. FLAG_SECURE: allow screenshots & recording everywhere (Window & SurfaceView)
            FlagSecureHook.install(this, classLoader);

            log(Log.INFO, TAG, "GrutFix hooks installed successfully for " + packageName);
        }
    }

    private static boolean isTargetPackage(String pkg) {
        return "org.telegram.messenger".equals(pkg)
                || "org.telegram.messenger.web".equals(pkg)
                || "org.telegram.messenger.beta".equals(pkg);
    }
}

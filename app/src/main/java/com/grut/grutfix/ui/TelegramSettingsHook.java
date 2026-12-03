package com.grut.grutfix.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import com.grut.grutfix.dex.DexScanner;
import io.github.libxposed.api.XposedInterface;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.WeakHashMap;

public final class TelegramSettingsHook {
    static final int DATA_SETTINGS_ITEM_ID = 6;
    static final int TGSPEED_ITEM_ID = 1413960528;
    static final int GRUTFIX_ITEM_ID = 1196578132; // 0x47525554 = 'GRUT'
    static final int ICON_BG_COLOR_1 = 0xFF2AABEE;
    static final int ICON_BG_COLOR_2 = 0xFF229ED9;
    static final String ROW_TITLE = "grut-fix";
    static final String ROW_SUBTITLE = "Ayu настройки / Ghost / Bypass";

    private static final WeakHashMap<ClassLoader, String> INSTALLED_LOADERS = new WeakHashMap<>();
    private static final String NAMED_SETTINGS_CLASS = "org.telegram.ui.SettingsActivity";
    private static final String NAMED_FACTORY_CLASS = "org.telegram.ui.SettingsActivity$SettingCell$Factory";
    private static final String NAMED_SETTING_CELL_CLASS = "org.telegram.ui.SettingsActivity$SettingCell";
    private static final String NAMED_UITEM_CLASS = "org.telegram.ui.Components.UItem";

    static final class ResolvedBinding {
        final Method bindViewMethod;
        final Field cellIconLayoutField;
        final Field cellIconViewField;
        final List<Field> cellTextViewFields;
        final int factoryArity;
        final Method factoryMethod;
        final int fillItemsListArgIndex;
        final Method fillItemsMethod;
        final boolean fillItemsStatic;
        final Method getContextMethod;
        final Method getParentActivityMethod;
        final String mode;
        final Method onClickMethod;
        final boolean onClickStatic;
        final Class<?> settingCellClass;
        final Class<?> settingsClass;
        final Class<?> uItemClass;
        final Field uItemIdField;

        ResolvedBinding(String str, Class<?> cls, Method method, boolean z, int i, Method method2, boolean z2, Method method3, int i2, Method method4, Class<?> cls2, Field field, Field field2, List<Field> list, Class<?> cls3, Field field3, Method method5, Method method6) {
            this.mode = str;
            this.settingsClass = cls;
            this.fillItemsMethod = method;
            this.fillItemsStatic = z;
            this.fillItemsListArgIndex = i;
            this.onClickMethod = method2;
            this.onClickStatic = z2;
            this.factoryMethod = method3;
            this.factoryArity = i2;
            this.bindViewMethod = method4;
            this.settingCellClass = cls2;
            this.cellIconViewField = field;
            this.cellIconLayoutField = field2;
            this.cellTextViewFields = Collections.unmodifiableList(new ArrayList<>(list));
            this.uItemClass = cls3;
            this.uItemIdField = field3;
            this.getParentActivityMethod = method5;
            this.getContextMethod = method6;
        }
    }

    public static void install(final XposedInterface xposed, final ClassLoader classLoader, final ApplicationInfo applicationInfo, final String version) {
        if (xposed == null || classLoader == null) return;

        try {
            ArrayList<Path> paths = new ArrayList<>();
            if (applicationInfo != null) {
                if (applicationInfo.sourceDir != null && !applicationInfo.sourceDir.isEmpty()) {
                    paths.add(Paths.get(applicationInfo.sourceDir));
                }
                if (applicationInfo.splitSourceDirs != null) {
                    for (String split : applicationInfo.splitSourceDirs) {
                        if (split != null && !split.isEmpty()) {
                            paths.add(Paths.get(split));
                        }
                    }
                }
            }
            installInternal(xposed, classLoader, paths, applicationInfo, version);
        } catch (Throwable th) {
            xposed.log(Log.WARN, "GrutFix", "Settings hook install error: " + th.getMessage(), th);
        }
    }

    private static void installInternal(final XposedInterface xposed, ClassLoader classLoader, List<Path> paths, ApplicationInfo applicationInfo, String version) {
        synchronized (INSTALLED_LOADERS) {
            if (INSTALLED_LOADERS.containsKey(classLoader)) {
                return;
            }
            try {
                File cacheDir = (applicationInfo != null && applicationInfo.dataDir != null)
                        ? new File(applicationInfo.dataDir, "cache") : null;
                File cacheFile = cacheDir != null ? new File(cacheDir, "grutfix_binding.cfg") : null;

                ResolvedBinding binding = null;
                if (cacheFile != null && cacheFile.exists()) {
                    binding = loadBindingCache(classLoader, cacheFile);
                }

                if (binding == null) {
                    binding = resolveBinding(classLoader, paths);
                    if (binding != null && cacheFile != null) {
                        saveBindingCache(cacheFile, binding);
                    }
                }

                if (binding != null) {
                    registerHooks(xposed, binding, version);
                    INSTALLED_LOADERS.put(classLoader, binding.mode);
                    xposed.log(Log.INFO, "GrutFix", "Settings hook successfully installed (" + binding.mode + ")");
                }
            } catch (Throwable t) {
                xposed.log(Log.WARN, "GrutFix", "Settings hook failure: " + t.getMessage(), t);
            }
        }
    }

    private static ResolvedBinding resolveBinding(ClassLoader classLoader, List<Path> paths) throws IOException, ReflectiveOperationException {
        ResolvedBinding named = tryResolveNamed(classLoader);
        if (named != null) {
            return named;
        }
        DexScanner.SettingsCandidate candidate = DexScanner.findSettingsScreen(paths);
        if (candidate != null) {
            return resolveFromCandidate(classLoader, candidate);
        }
        return null;
    }

    private static ResolvedBinding tryResolveNamed(ClassLoader classLoader) {
        try {
            Class<?> settingsClass = classLoader.loadClass(NAMED_SETTINGS_CLASS);
            Class<?> factoryClass = classLoader.loadClass(NAMED_FACTORY_CLASS);
            Class<?> uItemClass = classLoader.loadClass(NAMED_UITEM_CLASS);
            Class<?> settingCellClass = classLoader.loadClass(NAMED_SETTING_CELL_CLASS);

            Method fillItems = null;
            int fillItemsArgIdx = 0;
            boolean fillItemsStatic = false;
            for (Method m : settingsClass.getDeclaredMethods()) {
                if ("fillItems".equals(m.getName()) && m.getReturnType() == Void.TYPE) {
                    Class<?>[] p = m.getParameterTypes();
                    boolean isStatic = Modifier.isStatic(m.getModifiers());
                    if (!isStatic && p.length >= 1 && List.class.isAssignableFrom(p[0])) {
                        fillItems = m;
                        fillItemsArgIdx = 0;
                        fillItemsStatic = false;
                        break;
                    } else if (isStatic && p.length >= 2 && List.class.isAssignableFrom(p[1])) {
                        fillItems = m;
                        fillItemsArgIdx = 1;
                        fillItemsStatic = true;
                        break;
                    }
                }
            }

            Method onClick = null;
            boolean onClickStatic = false;
            for (Method m : settingsClass.getDeclaredMethods()) {
                if ("onClick".equals(m.getName()) && m.getReturnType() == Void.TYPE) {
                    Class<?>[] p = m.getParameterTypes();
                    boolean isStatic = Modifier.isStatic(m.getModifiers());
                    if (!isStatic && p.length >= 1 && p[0] == uItemClass) {
                        onClick = m;
                        onClickStatic = false;
                        break;
                    } else if (isStatic && p.length >= 2 && p[1] == uItemClass) {
                        onClick = m;
                        onClickStatic = true;
                        break;
                    }
                }
            }

            Method factoryOf = findNamedFactoryMethod(factoryClass, uItemClass);
            Method bindView = findNamedBindViewMethod(factoryClass, uItemClass);
            Field iconViewField = findNamedIconViewField(settingCellClass);
            Field iconLayoutField = findIconLayoutField(settingCellClass);
            List<Field> textViewFields = findTextViewFields(settingCellClass);
            Field uItemIdField = uItemClass.getDeclaredField("id");
            uItemIdField.setAccessible(true);

            if (fillItems != null && onClick != null && factoryOf != null && bindView != null && iconViewField != null) {
                fillItems.setAccessible(true);
                onClick.setAccessible(true);
                factoryOf.setAccessible(true);
                bindView.setAccessible(true);
                return new ResolvedBinding("named", settingsClass, fillItems, fillItemsStatic, fillItemsArgIdx, onClick, onClickStatic, factoryOf, factoryOf.getParameterCount(), bindView, settingCellClass, iconViewField, iconLayoutField, textViewFields, uItemClass, uItemIdField, findNoArgHierarchyMethod(settingsClass, "getParentActivity"), findNoArgHierarchyMethod(settingsClass, "getContext"));
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static ResolvedBinding resolveFromCandidate(ClassLoader classLoader, DexScanner.SettingsCandidate candidate) throws ReflectiveOperationException {
        Class<?> settingsClass = classLoader.loadClass(candidate.binarySettingsClassName());
        Class<?> factoryClass = classLoader.loadClass(candidate.binaryFactoryClassName());
        Class<?> settingCellClass = classLoader.loadClass(candidate.binarySettingCellClassName());
        Class<?> uItemClass = classLoader.loadClass(candidate.binaryUItemClassName());

        Method fillItems = settingsClass.getDeclaredMethod(candidate.fillItemsMethod, loadParamClasses(classLoader, candidate.fillItemsParamTypes));
        fillItems.setAccessible(true);
        boolean isStatic = Modifier.isStatic(fillItems.getModifiers());
        int fillItemsListIdx = isStatic ? 1 : 0;

        Method onClick = settingsClass.getDeclaredMethod(candidate.onClickMethod, loadParamClasses(classLoader, candidate.onClickParamTypes));
        onClick.setAccessible(true);

        Method factoryOf = factoryClass.getDeclaredMethod(candidate.factoryMethod, loadParamClasses(classLoader, candidate.factoryParamTypes));
        factoryOf.setAccessible(true);

        Method bindView = factoryClass.getDeclaredMethod(candidate.bindViewMethod, loadParamClasses(classLoader, candidate.bindViewParamTypes));
        bindView.setAccessible(true);

        Field iconViewField = settingCellClass.getDeclaredField(candidate.cellIconViewField);
        iconViewField.setAccessible(true);
        Field iconLayoutField = findIconLayoutField(settingCellClass);
        List<Field> textViewFields = findTextViewFields(settingCellClass);

        Field uItemIdField = uItemClass.getDeclaredField(candidate.uItemIdField);
        uItemIdField.setAccessible(true);

        return new ResolvedBinding("dex-scanner", settingsClass, fillItems, isStatic, fillItemsListIdx, onClick, Modifier.isStatic(onClick.getModifiers()), factoryOf, factoryOf.getParameterCount(), bindView, settingCellClass, iconViewField, iconLayoutField, textViewFields, uItemClass, uItemIdField, findNoArgHierarchyMethod(settingsClass, "getParentActivity"), findNoArgHierarchyMethod(settingsClass, "getContext"));
    }

    private static void saveBindingCache(File file, ResolvedBinding b) {
        try {
            Properties p = new Properties();
            p.setProperty("settingsClass", b.settingsClass.getName());
            p.setProperty("fillItemsMethod", b.fillItemsMethod.getName());
            p.setProperty("fillItemsStatic", String.valueOf(b.fillItemsStatic));
            p.setProperty("fillItemsListArgIndex", String.valueOf(b.fillItemsListArgIndex));
            p.setProperty("onClickMethod", b.onClickMethod.getName());
            p.setProperty("onClickStatic", String.valueOf(b.onClickStatic));
            p.setProperty("factoryClass", b.factoryMethod.getDeclaringClass().getName());
            p.setProperty("factoryMethod", b.factoryMethod.getName());
            p.setProperty("factoryArity", String.valueOf(b.factoryArity));
            p.setProperty("bindViewMethod", b.bindViewMethod.getName());
            p.setProperty("settingCellClass", b.settingCellClass.getName());
            p.setProperty("cellIconViewField", b.cellIconViewField.getName());
            p.setProperty("uItemClass", b.uItemClass.getName());
            p.setProperty("uItemIdField", b.uItemIdField.getName());
            try (FileOutputStream fos = new FileOutputStream(file)) {
                p.store(fos, "GrutFix Binding Cache");
            }
        } catch (Throwable ignored) {
        }
    }

    private static ResolvedBinding loadBindingCache(ClassLoader cl, File file) {
        try {
            Properties p = new Properties();
            try (FileInputStream fis = new FileInputStream(file)) {
                p.load(fis);
            }
            Class<?> settingsClass = cl.loadClass(p.getProperty("settingsClass"));
            Class<?> factoryClass = cl.loadClass(p.getProperty("factoryClass"));
            Class<?> settingCellClass = cl.loadClass(p.getProperty("settingCellClass"));
            Class<?> uItemClass = cl.loadClass(p.getProperty("uItemClass"));

            String fillItemsName = p.getProperty("fillItemsMethod");
            boolean fillItemsStatic = Boolean.parseBoolean(p.getProperty("fillItemsStatic"));
            int fillItemsListArgIndex = Integer.parseInt(p.getProperty("fillItemsListArgIndex"));

            Method fillItems = null;
            for (Method m : settingsClass.getDeclaredMethods()) {
                if (m.getName().equals(fillItemsName)) {
                    fillItems = m;
                    fillItems.setAccessible(true);
                    break;
                }
            }

            String onClickName = p.getProperty("onClickMethod");
            boolean onClickStatic = Boolean.parseBoolean(p.getProperty("onClickStatic"));
            Method onClick = null;
            for (Method m : settingsClass.getDeclaredMethods()) {
                if (m.getName().equals(onClickName)) {
                    onClick = m;
                    onClick.setAccessible(true);
                    break;
                }
            }

            String factoryMethodName = p.getProperty("factoryMethod");
            int factoryArity = Integer.parseInt(p.getProperty("factoryArity"));
            Method factoryMethod = null;
            for (Method m : factoryClass.getDeclaredMethods()) {
                if (m.getName().equals(factoryMethodName) && m.getParameterCount() == factoryArity) {
                    factoryMethod = m;
                    factoryMethod.setAccessible(true);
                    break;
                }
            }

            String bindViewName = p.getProperty("bindViewMethod");
            Method bindView = null;
            for (Method m : factoryClass.getDeclaredMethods()) {
                if (m.getName().equals(bindViewName)) {
                    bindView = m;
                    bindView.setAccessible(true);
                    break;
                }
            }

            Field cellIconViewField = settingCellClass.getDeclaredField(p.getProperty("cellIconViewField"));
            cellIconViewField.setAccessible(true);
            Field cellIconLayoutField = findIconLayoutField(settingCellClass);
            List<Field> cellTextViewFields = findTextViewFields(settingCellClass);
            Field uItemIdField = uItemClass.getDeclaredField(p.getProperty("uItemIdField"));
            uItemIdField.setAccessible(true);

            if (fillItems != null && onClick != null && factoryMethod != null && bindView != null) {
                return new ResolvedBinding("cache", settingsClass, fillItems, fillItemsStatic, fillItemsListArgIndex, onClick, onClickStatic, factoryMethod, factoryArity, bindView, settingCellClass, cellIconViewField, cellIconLayoutField, cellTextViewFields, uItemClass, uItemIdField, findNoArgHierarchyMethod(settingsClass, "getParentActivity"), findNoArgHierarchyMethod(settingsClass, "getContext"));
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void registerHooks(final XposedInterface xposed, final ResolvedBinding binding, final String version) {
        // 1. Hook fillItems
        xposed.hook(binding.fillItemsMethod).intercept(chain -> {
            Object res = chain.proceed();
            try {
                Object arg = chain.getArg(binding.fillItemsListArgIndex);
                if (arg instanceof List) {
                    injectSettingsItem(binding, (List<?>) arg, version);
                }
            } catch (Throwable t) {
                xposed.log(Log.WARN, "GrutFix", "Error injecting item: " + t.getMessage());
            }
            return res;
        });

        // 2. Hook bindView
        xposed.hook(binding.bindViewMethod).intercept(chain -> {
            Object cellView = chain.getArg(0);
            Object uItem = chain.getArg(1);
            try {
                beforeBindSettingCell(binding, cellView);
            } catch (Throwable ignored) {
            }
            Object res = chain.proceed();
            try {
                afterBindSettingCell(binding, cellView, uItem);
            } catch (Throwable ignored) {
            }
            return res;
        });

        // 3. Hook onClick
        xposed.hook(binding.onClickMethod).intercept(chain -> {
            try {
                if (interceptItemClick(binding, chain.getThisObject(), chain.getArgs().toArray())) {
                    return null; // Consume click
                }
            } catch (Throwable ignored) {
            }
            return chain.proceed();
        });
    }

    private static boolean injectSettingsItem(ResolvedBinding binding, List<?> list, String version) throws ReflectiveOperationException {
        if (binding == null || list == null || list.isEmpty()) return false;

        int targetIdx = -1;
        for (int i = 0; i < list.size(); i++) {
            Object item = list.get(i);
            if (item != null && binding.uItemClass.isInstance(item)) {
                int id = binding.uItemIdField.getInt(item);
                if (id == GRUTFIX_ITEM_ID) {
                    return false; // Already present
                }
                // If TGSpeed+ is found, place right below it! Otherwise place after Data and Storage (6)
                if (id == TGSPEED_ITEM_ID) {
                    targetIdx = i;
                } else if (id == DATA_SETTINGS_ITEM_ID && targetIdx < 0) {
                    targetIdx = i;
                }
            }
        }

        if (targetIdx < 0) {
            targetIdx = list.size() - 1;
        }

        Object newItem;
        if (binding.factoryArity == 7) {
            newItem = binding.factoryMethod.invoke(null, GRUTFIX_ITEM_ID, ICON_BG_COLOR_1, ICON_BG_COLOR_2, 0, ROW_TITLE, ROW_SUBTITLE, "v" + version);
        } else {
            newItem = binding.factoryMethod.invoke(null, GRUTFIX_ITEM_ID, ICON_BG_COLOR_1, ICON_BG_COLOR_2, 0, ROW_TITLE, ROW_SUBTITLE);
        }

        if (newItem != null) {
            ((List<Object>) list).add(targetIdx + 1, newItem);
            return true;
        }
        return false;
    }

    private static void beforeBindSettingCell(ResolvedBinding binding, Object cellView) throws ReflectiveOperationException {
        if (binding == null || cellView == null || !binding.settingCellClass.isInstance(cellView)) return;
        Object iconView = binding.cellIconViewField.get(cellView);
        if (iconView instanceof ImageView) {
            ImageView iv = (ImageView) iconView;
            if (iv.getDrawable() instanceof GrutIconDrawable) {
                iv.setImageDrawable(null);
            }
        }
    }

    private static boolean afterBindSettingCell(ResolvedBinding binding, Object cellView, Object uItem) throws ReflectiveOperationException {
        if (binding == null || cellView == null || !binding.settingCellClass.isInstance(cellView)) return false;
        Object iconView = binding.cellIconViewField.get(cellView);
        if (!(iconView instanceof ImageView)) return false;
        ImageView iv = (ImageView) iconView;

        if (!isGrutFixItem(binding, uItem)) {
            if (iv.getDrawable() instanceof GrutIconDrawable) {
                iv.setImageDrawable(null);
            }
            return false;
        }

        if (binding.cellIconLayoutField != null) {
            Object layout = binding.cellIconLayoutField.get(cellView);
            if (layout instanceof View) {
                ((View) layout).setVisibility(View.VISIBLE);
            }
        }
        Object parent = iv.getParent();
        if ((parent instanceof View) && parent != cellView) {
            ((View) parent).setVisibility(View.VISIBLE);
        }
        for (Field f : binding.cellTextViewFields) {
            Object tv = f.get(cellView);
            if (tv instanceof TextView) {
                ((TextView) tv).setTranslationX(0.0f);
            }
        }
        iv.setVisibility(View.VISIBLE);
        iv.setImageDrawable(GrutIconDrawable.forView(iv));
        return true;
    }

    private static boolean isGrutFixItem(ResolvedBinding binding, Object item) throws ReflectiveOperationException {
        return item != null && binding.uItemClass.isInstance(item) && binding.uItemIdField.getInt(item) == GRUTFIX_ITEM_ID;
    }

    private static boolean interceptItemClick(ResolvedBinding binding, Object thisObject, Object[] args) throws ReflectiveOperationException {
        if (binding == null || args == null) return false;
        Object targetHost = thisObject;
        Object clickedItem;
        if (binding.onClickStatic) {
            if (args.length < 2) return false;
            targetHost = args[0];
            clickedItem = args[1];
        } else {
            if (args.length < 1) return false;
            clickedItem = args[0];
        }

        if (!isGrutFixItem(binding, clickedItem)) {
            return false;
        }
        Log.i("GrutFix", "grut-fix clicked! Resolving host activity...");
        Activity activity = resolveHostActivity(binding, targetHost);
        if (activity != null) {
            GrutSettingsSheet.show(activity);
        } else {
            Log.w("GrutFix", "Could not resolve host activity for targetHost: " + (targetHost != null ? targetHost.getClass().getName() : "null"));
        }
        return true;
    }

    private static Activity resolveHostActivity(ResolvedBinding binding, Object obj) {
        if (obj == null) return null;
        if (binding.getParentActivityMethod != null) {
            try {
                Object res = binding.getParentActivityMethod.invoke(obj);
                if (res instanceof Activity) return (Activity) res;
            } catch (Throwable ignored) {
            }
        }
        if (binding.getContextMethod != null) {
            try {
                Object res = binding.getContextMethod.invoke(obj);
                if (res instanceof Context) return unwrapActivity((Context) res);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Activity unwrapActivity(Context context) {
        for (int i = 0; i < 8 && context != null; i++) {
            if (context instanceof Activity) return (Activity) context;
            if (!(context instanceof ContextWrapper)) return null;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    private static Class<?>[] loadParamClasses(ClassLoader loader, List<String> typeNames) throws ClassNotFoundException {
        if (typeNames == null || typeNames.isEmpty()) return new Class<?>[0];
        Class<?>[] classes = new Class<?>[typeNames.size()];
        for (int i = 0; i < typeNames.size(); i++) {
            String name = typeNames.get(i);
            classes[i] = resolveTypeClass(loader, name);
        }
        return classes;
    }

    private static Class<?> resolveTypeClass(ClassLoader loader, String desc) throws ClassNotFoundException {
        switch (desc) {
            case "Z": return Boolean.TYPE;
            case "B": return Byte.TYPE;
            case "C": return Character.TYPE;
            case "S": return Short.TYPE;
            case "I": return Integer.TYPE;
            case "J": return Long.TYPE;
            case "F": return Float.TYPE;
            case "D": return Double.TYPE;
            case "V": return Void.TYPE;
            default:
                if (desc.startsWith("L") && desc.endsWith(";")) {
                    String binaryName = desc.substring(1, desc.length() - 1).replace('/', '.');
                    return loader.loadClass(binaryName);
                }
                return loader.loadClass(desc);
        }
    }

    private static Method findNamedFactoryMethod(Class<?> cls, Class<?> uItemClass) {
        for (Method m : cls.getDeclaredMethods()) {
            if ("of".equals(m.getName()) && Modifier.isStatic(m.getModifiers()) && m.getReturnType() == uItemClass) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length >= 6 && p[0] == Integer.TYPE) {
                    return m;
                }
            }
        }
        return null;
    }

    private static Method findNamedBindViewMethod(Class<?> cls, Class<?> uItemClass) {
        for (Method m : cls.getDeclaredMethods()) {
            if ("bindView".equals(m.getName()) && !m.isBridge() && !Modifier.isStatic(m.getModifiers()) && m.getReturnType() == Void.TYPE) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length >= 2 && View.class.isAssignableFrom(p[0]) && p[1] == uItemClass) {
                    return m;
                }
            }
        }
        return null;
    }

    private static Field findNamedIconViewField(Class<?> cls) {
        String[] names = {"iconView", "imageView"};
        for (String n : names) {
            try {
                Field f = cls.getDeclaredField(n);
                if (!Modifier.isStatic(f.getModifiers()) && ImageView.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return f;
                }
            } catch (NoSuchFieldException ignored) {
            }
        }
        for (Field f : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && ImageView.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        }
        return null;
    }

    private static Field findIconLayoutField(Class<?> cls) {
        try {
            Field f = cls.getDeclaredField("iconLayout");
            if (!Modifier.isStatic(f.getModifiers()) && View.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        } catch (NoSuchFieldException ignored) {
        }
        for (Field f : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && FrameLayout.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        }
        return null;
    }

    private static List<Field> findTextViewFields(Class<?> cls) {
        ArrayList<Field> list = new ArrayList<>(3);
        for (Field f : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && TextView.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                list.add(f);
            }
        }
        return list;
    }

    private static Method findNoArgHierarchyMethod(Class<?> cls, String name) {
        while (cls != null && cls != Object.class) {
            try {
                Method m = cls.getDeclaredMethod(name);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }
}

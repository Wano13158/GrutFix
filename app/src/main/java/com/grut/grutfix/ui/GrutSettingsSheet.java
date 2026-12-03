package com.grut.grutfix.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import com.grut.grutfix.Prefs;

public final class GrutSettingsSheet {

    public static void show(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            activity.runOnUiThread(() -> show(activity));
            return;
        }

        android.util.Log.i("GrutFix", "Opening GrutSettingsSheet in activity: " + activity.getClass().getName());

        Prefs.init(activity);

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);

        boolean isDark = isDarkTheme(activity);
        int bgColor = isDark ? 0xFF1C242F : 0xFFFFFFFF;
        int cardBgColor = isDark ? 0xFF242F3D : 0xFFF0F2F5;
        int textColor = isDark ? 0xFFFFFFFF : 0xFF000000;
        int subTextColor = isDark ? 0xFF8E9BA8 : 0xFF707579;
        int accentColor = 0xFF2AABEE;

        float density = activity.getResources().getDisplayMetrics().density;
        int dp16 = (int) (16 * density);
        int dp8 = (int) (8 * density);
        int dp12 = (int) (12 * density);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp16, dp16, dp16, dp16);

        GradientDrawable rootBg = new GradientDrawable();
        rootBg.setColor(bgColor);
        float r = 24 * density;
        rootBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        root.setBackground(rootBg);

        // Header Drag Handle
        View handle = new View(activity);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(subTextColor);
        handleBg.setCornerRadius(4 * density);
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams((int) (40 * density), (int) (4 * density));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp12;
        root.addView(handle, handleParams);

        // Title
        TextView title = new TextView(activity);
        title.setText("grut-fix (Ayu-Features)");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(textColor);
        title.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(title);

        // Subtitle
        TextView subtitle = new TextView(activity);
        subtitle.setText("Модификации клиента через libxposed (API 102)");
        subtitle.setTextSize(13);
        subtitle.setTextColor(subTextColor);
        subtitle.setGravity(Gravity.CENTER_HORIZONTAL);
        subtitle.setPadding(0, dp8 / 2, 0, dp16);
        root.addView(subtitle);

        // Scrollable content
        ScrollView scrollView = new ScrollView(activity);
        LinearLayout itemsContainer = new LinearLayout(activity);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);

        // Add switches
        addToggleRow(activity, itemsContainer, "🗑️ Анти-удаление сообщений", "Не удалять сообщения, если их удалил собеседник", Prefs.KEY_ANTI_DELETE, Prefs.antiDelete, isDark, density);
        addToggleRow(activity, itemsContainer, "🔓 Обход запрета на сохранение", "Разрешить копирование, пересылку и скачивание из закрытых каналов", Prefs.KEY_NO_FORWARDS, Prefs.noForwards, isDark, density);
        addToggleRow(activity, itemsContainer, "📸 Разрешить скриншоты везде", "Снятие запрета на снимки и запись экрана (FLAG_SECURE)", Prefs.KEY_FLAG_SECURE, Prefs.flagSecure, isDark, density);
        addToggleRow(activity, itemsContainer, "🛑 Блокировка рекламы", "Скрыть спонсированные сообщения в каналах", Prefs.KEY_AD_BLOCK, Prefs.adBlock, isDark, density);
        addToggleRow(activity, itemsContainer, "👻 Скрывать статус «печатает…»", "Не отправлять уведомление о наборе текста (Ghost Typing)", Prefs.KEY_GHOST_TYPING, Prefs.ghostTyping, isDark, density);
        addToggleRow(activity, itemsContainer, "👁️ Скрывать просмотр историй", "Анонимный просмотр Stories других пользователей", Prefs.KEY_GHOST_STORIES, Prefs.ghostStories, isDark, density);
        addToggleRow(activity, itemsContainer, "📖 Не помечать сообщения прочитанными", "Не отправлять статус прочтения при открытии чата", Prefs.KEY_GHOST_READ, Prefs.ghostRead, isDark, density);
        addToggleRow(activity, itemsContainer, "⭐ Локальный Telegram Premium", "Локальная разблокировка загрузки историй и премиум UI", Prefs.KEY_LOCAL_PREMIUM, Prefs.localPremium, isDark, density);
        addToggleRow(activity, itemsContainer, "⏳ Сохранение исчезающих медиа", "Просмотр и сохранение фото с таймером в обычный плеер", Prefs.KEY_SECRET_SAVE, Prefs.secretSave, isDark, density);

        scrollView.addView(itemsContainer);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        root.addView(scrollView, scrollParams);

        dialog.setContentView(root);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.75f);
            lp.gravity = Gravity.BOTTOM;
            lp.dimAmount = isDark ? 0.6f : 0.4f;
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setAttributes(lp);
        }

        dialog.show();
    }

    private static void addToggleRow(final Activity activity, LinearLayout parent, String titleText, String descText, final String prefKey, boolean defaultValue, boolean isDark, float density) {
        int dp8 = (int) (8 * density);
        int dp12 = (int) (12 * density);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp8, 0, dp8);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        colParams.rightMargin = dp12;

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(titleText);
        tvTitle.setTextSize(15);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setTextColor(isDark ? 0xFFFFFFFF : 0xFF000000);
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(activity);
        tvDesc.setText(descText);
        tvDesc.setTextSize(12);
        tvDesc.setTextColor(isDark ? 0xFF8E9BA8 : 0xFF707579);
        textCol.addView(tvDesc);

        row.addView(textCol, colParams);

        final Switch sw = new Switch(activity);
        sw.setChecked(defaultValue);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Prefs.set(prefKey, isChecked);
        });

        row.setOnClickListener(v -> sw.toggle());
        row.addView(sw);

        parent.addView(row);
    }

    private static boolean isDarkTheme(Activity activity) {
        try {
            int currentNightMode = activity.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
            return true;
        }
    }
}

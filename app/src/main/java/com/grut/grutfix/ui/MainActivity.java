package com.grut.grutfix.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.grut.grutfix.Prefs;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Prefs.init(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText("GrutFix");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView desc = new TextView(this);
        desc.setText("LSPosed API 102 Module\n\nМодуль активен для Telegram.\nВы можете открыть настройки прямо в Telegram:\nНастройки Telegram -> grut-fix\n\nили настроить их прямо здесь:");
        desc.setTextSize(15);
        desc.setGravity(Gravity.CENTER);
        desc.setPadding(0, 32, 0, 48);
        layout.addView(desc);

        Button btn = new Button(this);
        btn.setText("Открыть настройки grut-fix");
        btn.setOnClickListener(v -> GrutSettingsSheet.show(this));
        layout.addView(btn);

        setContentView(layout);
    }
}

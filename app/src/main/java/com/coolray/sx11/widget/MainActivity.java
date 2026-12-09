package com.coolray.sx11.widget;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private int color, opacity, shine;
    private ImageView preview;
    private EditText hex;
    private SeekBar opacityBar, shineBar;
    private TextView opacityLabel, shineLabel;
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences p = GlassHighlight.prefs(this);
        color = p.getInt("color", GlassHighlight.DEFAULT_COLOR);
        opacity = p.getInt("opacity", GlassHighlight.DEFAULT_OPACITY);
        shine = p.getInt("shine", GlassHighlight.DEFAULT_SHINE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        scroll.addView(root);
        setContentView(scroll);
        TextView title = new TextView(this);
        title.setText("Настройки оформления"); title.setTextSize(24);
        root.addView(title);
        View sample = getLayoutInflater().inflate(R.layout.clock_widget, root, false);
        root.addView(sample, new LinearLayout.LayoutParams(-1, dp(130)));
        preview = (ImageView) sample.findViewById(R.id.glass_highlight);
        TextView label = new TextView(this); label.setText("Цвет фона (HEX)"); root.addView(label);
        hex = new EditText(this); hex.setSingleLine(true); root.addView(hex);
        hex.setText(String.format(java.util.Locale.US, "#%06X", color));
        LinearLayout presets = new LinearLayout(this); root.addView(presets);
        preset(presets, "Графит", 0x181818); preset(presets, "Чёрный", 0x000000); preset(presets, "Серый", 0x303030);
        opacityLabel = new TextView(this); root.addView(opacityLabel);
        opacityBar = new SeekBar(this); root.addView(opacityBar);
        shineLabel = new TextView(this); root.addView(shineLabel);
        shineBar = new SeekBar(this); root.addView(shineBar);
        opacityBar.setMax(100); shineBar.setMax(100);
        opacityBar.setProgress(opacity); shineBar.setProgress(shine);
        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean user) {
                opacity = opacityBar.getProgress(); shine = shineBar.getProgress(); render();
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
        };
        opacityBar.setOnSeekBarChangeListener(listener); shineBar.setOnSeekBarChangeListener(listener);
        hex.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {
                if (s.toString().matches("#[0-9a-fA-F]{6}")) { color = Color.parseColor(s.toString()) & 0xffffff; render(); }
            }
            public void afterTextChanged(android.text.Editable e) {}
        });
        Button save = new Button(this); save.setText("Применить к виджету"); root.addView(save);
        save.setOnClickListener(v -> {
            if (!hex.getText().toString().matches("#[0-9a-fA-F]{6}")) { hex.setError("Введите #RRGGBB"); return; }
            GlassHighlight.prefs(this).edit().putInt("color",color).putInt("opacity",opacity).putInt("shine",shine).apply();
            ClockWidget.refresh(this);
            Toast.makeText(this,"Настройки сохранены",Toast.LENGTH_SHORT).show();
        });
        Button reset = new Button(this); reset.setText("Сбросить настройки"); root.addView(reset);
        reset.setOnClickListener(v -> {
            color = GlassHighlight.DEFAULT_COLOR;
            hex.setText(String.format(java.util.Locale.US,"#%06X",color));
            opacityBar.setProgress(GlassHighlight.DEFAULT_OPACITY);
            shineBar.setProgress(GlassHighlight.DEFAULT_SHINE);
            render();
        });
        TextView weatherTitle = new TextView(this); weatherTitle.setText("Погода · Open-Meteo"); weatherTitle.setTextSize(22); root.addView(weatherTitle);
        EditText city = new EditText(this); city.setSingleLine(true); city.setHint("Город (пусто — GPS)"); city.setText(Weather.prefs(this).getString("city","")); root.addView(city);
        Button weatherSave = new Button(this); weatherSave.setText("Обновить погоду"); root.addView(weatherSave);
        weatherSave.setOnClickListener(v -> {
            Weather.prefs(this).edit().putString("city",city.getText().toString().trim()).apply();
            Weather.request(this,true);
            Toast.makeText(this,"Запрос погоды отправлен",Toast.LENGTH_SHORT).show();
        });
        render();
    }
    private void preset(LinearLayout row, String name, int value) {
        Button b = new Button(this); b.setText(name);
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        b.setOnClickListener(v -> hex.setText(String.format(java.util.Locale.US,"#%06X",value)));
    }
    private void render() {
        opacityLabel.setText("Прозрачность фона: " + (100-opacity) + "%");
        shineLabel.setText("Яркость блика: " + shine + "%");
        preview.setImageBitmap(GlassHighlight.create(color,opacity,shine));
    }
}

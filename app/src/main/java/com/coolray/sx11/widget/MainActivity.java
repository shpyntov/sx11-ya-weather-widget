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
    private CheckBox frame;
    private SeekBar frameBrightness, frameWidth, frameCorner;
    private TextView frameBrightnessLabel, frameWidthLabel, frameCornerLabel;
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
        frame = new CheckBox(this); frame.setText("Гранёная рамка"); root.addView(frame);
        frame.setChecked(p.getBoolean("frame",false));
        frameBrightnessLabel=new TextView(this); root.addView(frameBrightnessLabel);
        frameBrightness=new SeekBar(this); frameBrightness.setMax(100); frameBrightness.setProgress(p.getInt("frame_brightness",35)); root.addView(frameBrightness);
        frameWidthLabel=new TextView(this); root.addView(frameWidthLabel);
        frameWidth=new SeekBar(this); frameWidth.setMax(7); frameWidth.setProgress(p.getInt("frame_width",2)-1); root.addView(frameWidth);
        frameCornerLabel=new TextView(this); root.addView(frameCornerLabel);
        frameCorner=new SeekBar(this); frameCorner.setMax(24); frameCorner.setProgress(p.getInt("frame_corner",12)); root.addView(frameCorner);
        frame.setOnCheckedChangeListener((v,on)->render());
        frameBrightness.setOnSeekBarChangeListener(listener);
        frameWidth.setOnSeekBarChangeListener(listener);
        frameCorner.setOnSeekBarChangeListener(listener);
        Button save = new Button(this); save.setText("Применить к виджету"); root.addView(save);
        save.setOnClickListener(v -> {
            if (!hex.getText().toString().matches("#[0-9a-fA-F]{6}")) { hex.setError("Введите #RRGGBB"); return; }
            GlassHighlight.prefs(this).edit().putInt("color",color).putInt("opacity",opacity).putInt("shine",shine).putBoolean("frame",frame.isChecked()).putInt("frame_brightness",frameBrightness.getProgress()).putInt("frame_width",frameWidth.getProgress()+1).putInt("frame_corner",frameCorner.getProgress()).apply();
            ClockWidget.refresh(this);
            Toast.makeText(this,"Настройки сохранены",Toast.LENGTH_SHORT).show();
        });
        Button reset = new Button(this); reset.setText("Сбросить настройки"); root.addView(reset);
        reset.setOnClickListener(v -> {
            color = GlassHighlight.DEFAULT_COLOR;
            hex.setText(String.format(java.util.Locale.US,"#%06X",color));
            opacityBar.setProgress(GlassHighlight.DEFAULT_OPACITY);
            shineBar.setProgress(GlassHighlight.DEFAULT_SHINE);
            frame.setChecked(false); frameBrightness.setProgress(35); frameWidth.setProgress(1); frameCorner.setProgress(12);
            render();
        });
        TextView weatherTitle = new TextView(this); weatherTitle.setText("Настройки погоды"); weatherTitle.setTextSize(22); root.addView(weatherTitle);
        SharedPreferences wp=Weather.prefs(this);
        RadioGroup providers=new RadioGroup(this); root.addView(providers);
        RadioButton open=new RadioButton(this); open.setId(1001); open.setText("Open-Meteo (без ключа)"); providers.addView(open);
        RadioButton ya=new RadioButton(this); ya.setId(1002); ya.setText("Яндекс Погода"); providers.addView(ya);
        EditText key=new EditText(this); key.setSingleLine(true); key.setHint("API-ключ Яндекса"); key.setInputType(129); key.setText(wp.getString("key","")); root.addView(key);
        CheckBox show=new CheckBox(this); show.setText("Показать ключ"); root.addView(show); show.setOnCheckedChangeListener((v,on)->key.setInputType(on?145:129));
        EditText city=new EditText(this); city.setSingleLine(true); city.setHint("Город (пусто — GPS)"); city.setText(wp.getString("city","")); root.addView(city);
        TextView intervalLabel=new TextView(this); intervalLabel.setText("Интервал обновления"); root.addView(intervalLabel);
        Spinner interval=new Spinner(this); root.addView(interval);
        providers.setOnCheckedChangeListener((g,id)->{
            boolean y=id==1002; key.setVisibility(y?View.VISIBLE:View.GONE); show.setVisibility(y?View.VISIBLE:View.GONE);
            String[] choices=y?new String[]{"60 минут","120 минут"}:new String[]{"30 минут","60 минут","120 минут"};
            interval.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,choices));
            int n=wp.getInt("interval",60); interval.setSelection(y?(n==120?1:0):(n==120?2:n==30?0:1));
        });
        providers.check(wp.getString("provider","open").equals("yandex")?1002:1001);
        TextView attribution=new TextView(this); attribution.setText("Источники данных: Open-Meteo.com / Яндекс Погода"); root.addView(attribution);
        TextView status=new TextView(this); root.addView(status);
        Button weatherSave=new Button(this); weatherSave.setText("Сохранить и проверить подключение"); root.addView(weatherSave);
        weatherSave.setOnClickListener(v->{
            boolean y=providers.getCheckedRadioButtonId()==1002;
            String k=key.getText().toString().trim(), name=city.getText().toString().trim(), provider=y?"yandex":"open";
            if(y&&k.isEmpty()){key.setError("Введите ключ");return;}
            int minutes=Integer.parseInt(interval.getSelectedItem().toString().split(" ")[0]);
            SharedPreferences.Editor e=wp.edit();
            if(!provider.equals(wp.getString("provider","open"))||!name.equals(wp.getString("city",""))||!k.equals(wp.getString("key","")))e.remove("temp").remove("desc").remove("feels").remove("place").remove("source").remove("icon").remove("updated");
            e.putString("provider",provider).putString("key",k).putString("city",name).putInt("interval",minutes).apply();
            weatherSave.setEnabled(false); status.setText("Проверяем подключение…");
            Weather.request(this,true,()->{weatherSave.setEnabled(true);status.setText(wp.contains("error")?"Ошибка: "+wp.getString("error",""):"Подключено: "+wp.getString("place","")+" "+wp.getString("temp",""));});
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
        if(frame==null || frameCorner==null)return;
        boolean on=frame.isChecked();
        frameBrightness.setEnabled(on); frameWidth.setEnabled(on); frameCorner.setEnabled(on);
        frameBrightnessLabel.setText("Яркость рамки: "+frameBrightness.getProgress()+"%");
        frameWidthLabel.setText("Толщина рамки: "+(frameWidth.getProgress()+1)+" dp");
        frameCornerLabel.setText("Скос углов: "+frameCorner.getProgress()+" dp");
        preview.setImageBitmap(GlassHighlight.create(color,opacity,shine,on,frameBrightness.getProgress(),frameWidth.getProgress()+1,frameCorner.getProgress()));
    }
}

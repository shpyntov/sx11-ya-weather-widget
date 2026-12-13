package com.coolray.sx11.widget;

import android.app.Activity;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private int color, opacity, shine;
    private Button pendingLocationSave;
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==71&&pendingLocationSave!=null){Button b=pendingLocationSave;pendingLocationSave=null;if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED)b.performClick();else Toast.makeText(this,"Разрешите геолокацию или укажите город",Toast.LENGTH_LONG).show();}
    }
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
        CheckBox ya=new CheckBox(this); ya.setText("Использовать Яндекс Погоду (приоритет)"); ya.setChecked(Weather.enabled(wp)); root.addView(ya);
        EditText key=new EditText(this); key.setSingleLine(true); key.setHint("API-ключ Яндекса"); key.setInputType(129); key.setText(wp.getString("key","")); root.addView(key);
        CheckBox show=new CheckBox(this); show.setText("Показать ключ"); root.addView(show); show.setOnCheckedChangeListener((v,on)->key.setInputType(on?145:129));
        EditText city=new EditText(this); city.setSingleLine(true); city.setHint("Город (пусто — GPS)"); city.setText(wp.getString("city","")); root.addView(city);
        CheckBox wifiGeo=new CheckBox(this); wifiGeo.setText("Резервная геолокация по Wi-Fi (beaconDB)"); wifiGeo.setChecked(wp.getBoolean("wifi_location",false)); root.addView(wifiGeo);
        TextView wifiNotice=new TextView(this); wifiNotice.setText("При отсутствии GPS передаются BSSID и уровень сигнала до 20 видимых точек доступа в beaconDB через HTTPS. Имена сетей не передаются. Настройка применяется после сохранения."); root.addView(wifiNotice);
        CheckBox mylnikov=new CheckBox(this); mylnikov.setText("Резерв Wi-Fi: Mylnikov (открытые данные)"); mylnikov.setChecked(wp.getBoolean("wifi_mylnikov",false)); root.addView(mylnikov);
        TextView mylnikovNotice=new TextView(this); mylnikovNotice.setText("При сбое beaconDB те же BSSID и уровни сигнала передаются Mylnikov через HTTPS."); root.addView(mylnikovNotice);
        CheckBox ip=new CheckBox(this); ip.setText("Резервная геолокация по IP (приблизительно)"); ip.setChecked(wp.getBoolean("ip_location",false)); root.addView(ip);
        TextView ipNotice=new TextView(this); ipNotice.setText("При отсутствии GPS сервис GeoJS получит IP интернет-подключения. Через VPN и мобильную сеть город может быть неверным. Настройка применяется после сохранения."); root.addView(ipNotice);
        TextView intervalLabel=new TextView(this); intervalLabel.setText("Интервал обновления погоды"); root.addView(intervalLabel);
        Spinner interval=new Spinner(this); root.addView(interval);
        interval.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"2 часа","3 часа","6 часов","12 часов","24 часа"}));
        for(int i=0;i<Weather.INTERVALS.length;i++)if(Weather.INTERVALS[i]==Weather.interval(wp,false))interval.setSelection(i);
        TextView attribution=new TextView(this); attribution.setText("Источники данных: Open-Meteo.com / Яндекс Погода\nГеокодирование: © OpenStreetMap contributors / BigDataCloud"); root.addView(attribution);
        TextView status=new TextView(this); root.addView(status);
        TextView diagnostic=new TextView(this); root.addView(diagnostic);
        diagnostic.setText(Weather.diagnostics(this));
        Button diagnosticRefresh=new Button(this); diagnosticRefresh.setText("Обновить диагностику GPS"); root.addView(diagnosticRefresh);
        diagnosticRefresh.setOnClickListener(v->{
            if(android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){pendingLocationSave=diagnosticRefresh;requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},71);return;}
            diagnosticRefresh.setEnabled(false); diagnostic.setText("Проверяем все поставщики координат…");
            new Thread(()->{
                String result;
                try{android.location.Location l=LocationProvider.locate(getApplicationContext(),false);result="Проверка GPS: "+l.getLatitude()+", "+l.getLongitude()+" ("+l.getProvider()+")";}
                catch(Exception e){result="Проверка GPS: "+e.getClass().getSimpleName()+": "+e.getMessage();}
                final String message=result;
                runOnUiThread(()->{if(!isFinishing()){diagnostic.setText(message+"\n"+Weather.diagnostics(this));diagnosticRefresh.setEnabled(true);}});
            },"location-diagnostics").start();
        });
        Button weatherSave=new Button(this); weatherSave.setText("Сохранить и проверить подключение"); root.addView(weatherSave);
        weatherSave.setOnClickListener(v->{
            boolean y=ya.isChecked();
            String k=key.getText().toString().trim(), name=city.getText().toString().trim();
            if(name.isEmpty()&&android.os.Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){pendingLocationSave=weatherSave;requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,android.Manifest.permission.ACCESS_COARSE_LOCATION},71);return;}
            if(y&&k.isEmpty()){key.setError("Введите ключ");return;}
            if(!name.equals(wp.getString("city",""))){getSharedPreferences("weather_open",0).edit().clear().apply();getSharedPreferences("weather_yandex",0).edit().clear().apply();}
            else if(!k.equals(wp.getString("key","")))getSharedPreferences("weather_yandex",0).edit().clear().apply();
            if((!mylnikov.isChecked()&&wp.getString("gps_provider","").startsWith("wifi-mylnikov"))||(!ip.isChecked()&&wp.getString("gps_provider","").startsWith("ip-geojs"))||(!wifiGeo.isChecked()&&wp.getString("gps_provider","").startsWith("wifi-")))wp.edit().remove("gps_lat").remove("gps_lon").remove("gps_time").remove("gps_checked").remove("gps_provider").remove("gps_accuracy").remove("gps_cached").remove("name_status").remove("name_report").remove("gps_report").apply();
            wp.edit().putBoolean("wifi_mylnikov",mylnikov.isChecked()).putBoolean("wifi_location",wifiGeo.isChecked()).putBoolean("ip_location",ip.isChecked()).putBoolean("ya_enabled",y).putString("key",k).putString("city",name).putInt("interval",Weather.INTERVALS[interval.getSelectedItemPosition()]).remove("open_interval").remove("ya_interval").apply();
            ClockWidget.refresh(this);
            weatherSave.setEnabled(false); diagnosticRefresh.setEnabled(false); diagnostic.setText("Обновляем координаты и прогноз…"); status.setText("Проверяем подключение…");
            Weather.request(this,true,()->{weatherSave.setEnabled(true);diagnosticRefresh.setEnabled(true);diagnostic.setText(Weather.diagnostics(this));status.setText("Open-Meteo: "+getSharedPreferences("weather_open",0).getString("error","OK")+"\nЯндекс: "+(y?getSharedPreferences("weather_yandex",0).getString("error","OK"):"выключен"));});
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

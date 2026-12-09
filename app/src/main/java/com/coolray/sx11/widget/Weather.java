package com.coolray.sx11.widget;
import android.content.*;
import android.location.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.Locale;

final class Weather {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("weather",0); }
    static JSONObject get(String url) throws Exception {
        javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)new URL(url).openConnection();
        h.setConnectTimeout(12000); h.setReadTimeout(12000);
        try {
            if(h.getResponseCode()!=200) throw new IOException("HTTP "+h.getResponseCode());
            BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
            try { StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null) b.append(line); return new JSONObject(b.toString()); } finally {r.close();}
        } finally {h.disconnect();}
    }
    static synchronized void fetch(Context c) throws Exception {
        SharedPreferences p=prefs(c);
        String city=p.getString("city","");
        double lat,lon;
        if(!city.isEmpty()){
            JSONObject j=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&name="+URLEncoder.encode(city,"UTF-8")).getJSONArray("results").getJSONObject(0);
            lat=j.getDouble("latitude");lon=j.getDouble("longitude");city=j.getString("name");
        } else {
            LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
            Location best=null;
            for(String provider:m.getProviders(true)){ Location l=m.getLastKnownLocation(provider); if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l; }
            if(best==null)throw new IOException("Нет координат GPS. Укажите город");
            lat=best.getLatitude();lon=best.getLongitude();city="GPS";
        }
        JSONObject j=get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,apparent_temperature,weather_code,is_day",lat,lon)).getJSONObject("current");
        int code=j.getInt("weather_code");
        String desc=code==0?"Ясно":code<=2?"Переменная облачность":code==3?"Пасмурно":code<=48?"Туман":code<=57?"Морось":code<=67?"Дождь":code<=77?"Снег":code<=82?"Ливень":code<=86?"Снегопад":"Гроза";
        p.edit().putString("temp",Math.round(j.getDouble("temperature_2m"))+"°").putString("desc",desc).putString("place",city).putString("feels","Ощущается "+Math.round(j.getDouble("apparent_temperature"))+"°").putLong("updated",System.currentTimeMillis()).remove("error").apply();
    }
    static void request(Context c, boolean force) {
        final Context app=c.getApplicationContext();
        if(!force && System.currentTimeMillis()-prefs(app).getLong("updated",0)<1800000)return;
        new Thread(()->{try{fetch(app);}catch(Exception e){prefs(app).edit().putString("error",e.getMessage()==null?"Ошибка сети":e.getMessage()).apply();}ClockWidget.refresh(app);}).start();
    }
}

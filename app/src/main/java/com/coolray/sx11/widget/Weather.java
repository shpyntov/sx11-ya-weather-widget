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
        return get(url, null);
    }
    static JSONObject get(String url, String key) throws Exception {
        javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)new URL(url).openConnection();
        if(key!=null) h.setRequestProperty("X-Yandex-Weather-Key",key);
        h.setInstanceFollowRedirects(false);
        h.setConnectTimeout(12000); h.setReadTimeout(12000);
        try {
            int status=h.getResponseCode();
            if(status!=200) throw new IOException(status==401||status==403?"HTTP "+status+": проверьте ключ и тариф":status==429?"HTTP 429: лимит API":"HTTP "+status);
            BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
            try { StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null) b.append(line); return new JSONObject(b.toString()); } finally {r.close();}
        } finally {h.disconnect();}
    }
    static synchronized void fetch(Context c, boolean force) throws Exception {
        SharedPreferences p=prefs(c);
        if(!force && System.currentTimeMillis()-p.getLong("updated",0)<Math.max(p.getString("provider","open").equals("yandex")?60:30,p.getInt("interval",60))*60000L)return;
        String city=p.getString("city","");
        double lat,lon;
        if(!city.isEmpty() && city.equals(p.getString("geo_query","")) && p.contains("geo_lat") && p.contains("geo_lon")){
            lat=Double.parseDouble(p.getString("geo_lat","0"));lon=Double.parseDouble(p.getString("geo_lon","0"));city=p.getString("geo_name",city);
        } else if(!city.isEmpty()){
            JSONObject j=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&name="+URLEncoder.encode(city,"UTF-8")).getJSONArray("results").getJSONObject(0);
            lat=j.getDouble("latitude");lon=j.getDouble("longitude");
            p.edit().putString("geo_query",city).putString("geo_lat",Double.toString(lat)).putString("geo_lon",Double.toString(lon)).putString("geo_name",j.getString("name")).apply();city=j.getString("name");
        } else {
            LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
            Location best=null;
            for(String provider:m.getProviders(true)){ Location l=m.getLastKnownLocation(provider); if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l; }
            if(best==null)throw new IOException("Нет координат GPS. Укажите город");
            lat=best.getLatitude();lon=best.getLongitude();city="GPS";
        }
        if(p.getString("provider","open").equals("yandex")){
            String key=p.getString("key","");
            if(key.isEmpty())throw new IOException("Введите API-ключ Яндекса");
            long now=System.currentTimeMillis();
            String day=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new java.util.Date(now));
            int count=day.equals(p.getString("quota_day",""))?p.getInt("quota_count",0):0;
            String month=day.substring(0,7);
            int monthly=month.equals(p.getString("quota_month",""))?p.getInt("quota_month_count",0):0;
            if(count>=30 || monthly>=1000 || now-p.getLong("yandex_attempt",0)<60000)throw new IOException("Лимит запросов или пауза 1 минута");
            p.edit().putString("quota_day",day).putInt("quota_count",count+1).putLong("yandex_attempt",now).putString("quota_month",month).putInt("quota_month_count",monthly+1).commit();
            JSONObject fact=get(String.format(Locale.US,"https://api.weather.yandex.ru/v2/forecast?lat=%.5f&lon=%.5f&lang=ru_RU",lat,lon),key).getJSONObject("fact");
            String condition=fact.getString("condition");
            String[] codes={"clear","partly-cloudy","cloudy","overcast","drizzle","light-rain","rain","moderate-rain","heavy-rain","continuous-heavy-rain","showers","wet-snow","light-snow","snow","snow-showers","hail","thunderstorm","thunderstorm-with-rain","thunderstorm-with-hail"};
            String[] names={"Ясно","Малооблачно","Облачно","Пасмурно","Морось","Небольшой дождь","Дождь","Умеренный дождь","Сильный дождь","Сильный дождь","Ливень","Мокрый снег","Небольшой снег","Снег","Снегопад","Град","Гроза","Гроза с дождём","Гроза с градом"};
            String desc="Нет описания"; for(int i=0;i<codes.length;i++)if(codes[i].equals(condition))desc=names[i];
            p.edit().putString("temp",fact.getInt("temp")+"°").putString("desc",desc).putString("place",city).putString("feels","Ощущается "+fact.getInt("feels_like")+"°").putString("icon",WeatherIcon.yandex(condition,!fact.optString("daytime","d").equals("n"))).putString("source","Яндекс Погода").putLong("updated",now).remove("error").apply();
            return;
        }
        JSONObject j=get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,apparent_temperature,weather_code,is_day",lat,lon)).getJSONObject("current");
        int code=j.getInt("weather_code");
        String desc=code==0?"Ясно":code<=2?"Переменная облачность":code==3?"Пасмурно":code<=48?"Туман":code<=57?"Морось":code<=67?"Дождь":code<=77?"Снег":code<=82?"Ливень":code<=86?"Снегопад":"Гроза";
        p.edit().putString("temp",Math.round(j.getDouble("temperature_2m"))+"°").putString("desc",desc).putString("place",city).putString("feels","Ощущается "+Math.round(j.getDouble("apparent_temperature"))+"°").putString("icon",WeatherIcon.open(code,j.optInt("is_day",1)==1)).putString("source","Open-Meteo.com").putLong("updated",System.currentTimeMillis()).remove("error").apply();
    }
    static void request(Context c, boolean force) { request(c,force,null); }
    static void request(Context c, boolean force, Runnable done) {
        final Context app=c.getApplicationContext();
        if(!force && System.currentTimeMillis()-prefs(app).getLong("updated",0)<Math.max(prefs(app).getString("provider","open").equals("yandex")?60:30,prefs(app).getInt("interval",60))*60000L)return;
        android.net.ConnectivityManager cm=(android.net.ConnectivityManager)app.getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkInfo net=cm==null?null:cm.getActiveNetworkInfo();
        if(!force && (net==null || !net.isConnected()))return;
        new Thread(()->{try{fetch(app,force);}catch(Exception e){prefs(app).edit().putString("error",e.getMessage()==null?"Ошибка сети":e.getMessage()).apply();}ClockWidget.refresh(app);if(done!=null)new android.os.Handler(android.os.Looper.getMainLooper()).post(done);}).start();
    }
}

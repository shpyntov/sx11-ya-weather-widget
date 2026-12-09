package com.coolray.sx11.widget;
import org.json.*;
import java.net.*;
import java.io.*;
final class WeatherHttp {
    static JSONObject get(String url) throws Exception {
        return get(url, null);
    }
    static JSONObject get(String url, String key) throws Exception {
        javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)new URL(url).openConnection();
        if(url.contains("nominatim.openstreetmap.org")) h.setRequestProperty("User-Agent","SX11WeatherWidget/0.5.8 (https://github.com/shpyntov/sx11-ya-weather-widget)");
        if(key!=null) h.setRequestProperty("X-Yandex-Weather-Key",key);
        h.setInstanceFollowRedirects(false);
        int timeout=url.contains("reverse-geocode")||url.contains("nominatim.openstreetmap.org")?20000:12000;
        h.setConnectTimeout(timeout); h.setReadTimeout(timeout);
        try {
            int status=h.getResponseCode();
            if(status!=200) throw new IOException(status==401||status==403?"HTTP "+status+": проверьте ключ и тариф":status==429?"HTTP 429: лимит API":"HTTP "+status);
            BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
            try { StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null) b.append(line); return new JSONObject(b.toString()); } finally {r.close();}
        } finally {h.disconnect();}
    }
}

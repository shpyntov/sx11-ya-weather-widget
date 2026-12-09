package com.coolray.sx11.widget;
import org.json.*;
import java.net.*;
import java.io.*;
import android.os.SystemClock;
final class WeatherHttp {
    static JSONObject get(String url) throws Exception {return get(url,null);}
    static JSONObject get(String url,String key) throws Exception {
        try{return once(url,key);}
        catch(IOException e){
            // Do not retry metered or public geocoding endpoints automatically.
            if(key==null&&new URL(url).getHost().equals("api.open-meteo.com")&&e.getCause() instanceof SocketTimeoutException)return once(url,key);
            throw e;
        }
    }
    static JSONObject once(String url,String key)throws Exception{
        URL target=new URL(url);
        long start=SystemClock.elapsedRealtime();
        String phase="соединение / DNS / TLS";
        int status=-1;
        javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)target.openConnection();
        h.setRequestProperty("User-Agent","SX11WeatherWidget/0.5.9 (https://github.com/shpyntov/sx11-ya-weather-widget)");
        if(key!=null)h.setRequestProperty("X-Yandex-Weather-Key",key);
        h.setInstanceFollowRedirects(false);
        h.setConnectTimeout(30000);h.setReadTimeout(30000);
        try{
            status=h.getResponseCode();
            if(status!=200)throw new IOException(status==401||status==403?"Проверьте ключ и тариф":status==429?"Лимит API":"Ошибка HTTP");
            phase="чтение ответа";
            BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
            try{
                StringBuilder b=new StringBuilder();String line;
                while((line=r.readLine())!=null){b.append(line);if(b.length()>2000000)throw new IOException("Слишком большой ответ");}
                phase="разбор JSON";return new JSONObject(b.toString());
            }finally{r.close();}
        }catch(Exception e){
            throw new IOException(target.getHost()+": "+phase+"; "+e.getClass().getSimpleName()+(status<0?"":"; HTTP "+status)+"; "+(SystemClock.elapsedRealtime()-start)+" мс",e);
        }finally{h.disconnect();}
    }
}

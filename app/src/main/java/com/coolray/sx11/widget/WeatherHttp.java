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
    static String diagnostic(Throwable error){
        StringBuilder out=new StringBuilder();
        for(int i=0;error!=null&&i<6;i++,error=error.getCause()){
            if(i>0)out.append(" -> ");
            out.append(error.getClass().getSimpleName());
            // Only SSL causes are included; never print request URLs or API keys.
            if(error instanceof LinkageError || error instanceof ClassNotFoundException || error instanceof java.security.NoSuchAlgorithmException || error instanceof javax.net.ssl.SSLException || error instanceof java.security.cert.CertificateException || error instanceof java.security.cert.CertPathValidatorException){
                String m=error.getMessage();
                if(m!=null)out.append(": ").append(m.replaceAll("[\\r\\n]+"," ").substring(0,Math.min(m.replaceAll("[\\r\\n]+"," ").length(),300)));
            }
        }
        return out.toString();
    }
    static JSONObject once(String url,String key)throws Exception{
        URL target=new URL(url);
        long start=SystemClock.elapsedRealtime();
        String phase="соединение / DNS / TLS";
        int status=-1;
        javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)target.openConnection();
        h.setRequestProperty("User-Agent","SX11WeatherWidget/0.6.5 (https://github.com/shpyntov/sx11-ya-weather-widget)");
        if(key!=null)h.setRequestProperty("X-Yandex-Weather-Key",key);
        h.setInstanceFollowRedirects(false);
        h.setConnectTimeout(30000);h.setReadTimeout(30000);
        try{
            if(android.os.Build.VERSION.SDK_INT<=19){
                phase="инициализация Conscrypt TLS 1.2";
                h.setSSLSocketFactory(CompatibleTls.factory());
            }
            phase=android.os.Build.VERSION.SDK_INT<=19?"Conscrypt + Mozilla CA / DNS / TLS 1.2":"системный HTTPS / DNS / TLS";
            status=h.getResponseCode();
            if(status!=200)throw new IOException(status==401||status==403?"Проверьте ключ и тариф":status==429?"Лимит API":"Ошибка HTTP");
            phase="чтение ответа";
            BufferedReader r=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"));
            try{
                StringBuilder b=new StringBuilder();String line;
                while((line=r.readLine())!=null){b.append(line);if(b.length()>2000000)throw new IOException("Слишком большой ответ");}
                phase="разбор JSON";return new JSONObject(b.toString());
            }finally{r.close();}
        }catch(Exception | LinkageError e){
            throw new IOException(target.getHost()+": "+phase+"; "+(android.os.Build.VERSION.SDK_INT<=19?CompatibleTls.status()+"; ":"")+diagnostic(e)+(status<0?"":"; HTTP "+status)+"; "+(SystemClock.elapsedRealtime()-start)+" мс",e);
        }finally{h.disconnect();}
    }
}

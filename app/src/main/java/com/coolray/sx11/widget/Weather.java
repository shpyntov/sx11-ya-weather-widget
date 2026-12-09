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
    static Location locate(Context c) throws Exception {
        SharedPreferences p=prefs(c);
        long age=System.currentTimeMillis()-p.getLong("gps_checked",0);
        if(age>=0&&age<300000L&&p.contains("gps_lat")&&p.contains("gps_lon")){
            Location saved=new Location("saved");
            saved.setLatitude(Double.parseDouble(p.getString("gps_lat","0")));
            saved.setLongitude(Double.parseDouble(p.getString("gps_lon","0")));
            saved.setTime(p.getLong("gps_time",0));return saved;
        }
        LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
        Location best=null;
        java.util.List<String> providers=m.getProviders(true);
        for(String provider:providers){
            try{Location l=m.getLastKnownLocation(provider);
            if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}catch(SecurityException ignored){}
        }
        if(best==null||System.currentTimeMillis()-best.getTime()>300000L){
            final java.util.concurrent.CountDownLatch latch=new java.util.concurrent.CountDownLatch(1);
            final java.util.concurrent.atomic.AtomicReference<Location> result=new java.util.concurrent.atomic.AtomicReference<>();
            LocationListener listener=new LocationListener(){
                public void onLocationChanged(Location l){result.set(l);latch.countDown();}
                public void onProviderEnabled(String provider){}
                public void onProviderDisabled(String provider){}
                public void onStatusChanged(String provider,int status,android.os.Bundle extras){}
            };
            boolean registered=false;
            try{
                for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER}){
                    if(!providers.contains(provider))continue;
                    try{m.requestLocationUpdates(provider,0,0,listener,android.os.Looper.getMainLooper());registered=true;}catch(IllegalArgumentException|SecurityException ignored){}
                }
                if(registered)latch.await(45,java.util.concurrent.TimeUnit.SECONDS);
                if(result.get()!=null)best=result.get();
            }finally{if(registered)m.removeUpdates(listener);}
        }
        if(best!=null&&System.currentTimeMillis()-best.getTime()>=0&&System.currentTimeMillis()-best.getTime()<300000L){
            p.edit().putString("gps_lat",Double.toString(best.getLatitude())).putString("gps_lon",Double.toString(best.getLongitude())).putLong("gps_time",best.getTime()).putLong("gps_checked",System.currentTimeMillis()-best.getTime()<300000L?System.currentTimeMillis():0L).apply();
            return best;
        }
        throw new IOException("Нет координат. Проверьте GPS и разрешение геолокации");
    }
    private static volatile String[] cycleDisplay;
    private static volatile boolean cycling;
    static final java.util.concurrent.ExecutorService systemNames=java.util.concurrent.Executors.newSingleThreadExecutor();
    static final java.util.concurrent.atomic.AtomicBoolean naming=new java.util.concurrent.atomic.AtomicBoolean();
    static boolean near(double lat,double lon,String a,String b){
        try{float[] d=new float[1];Location.distanceBetween(lat,lon,Double.parseDouble(a),Double.parseDouble(b),d);return d[0]<=3000;}catch(Exception e){return false;}
    }
    static String cachedName(Context c,double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180)return "";
        String name="";float best=3000;long newest=0;
        for(java.util.Map.Entry<String,?> entry:c.getSharedPreferences("city_names",0).getAll().entrySet())try{
            JSONObject j=new JSONObject((String)entry.getValue());
            String n=place(j.getString("name")).trim();
            float[] d=new float[1];Location.distanceBetween(lat,lon,j.getDouble("lat"),j.getDouble("lon"),d);
            long time=Long.parseLong(entry.getKey());
            if(!n.isEmpty()&&(d[0]<best||(d[0]==best&&time>newest))){best=d[0];newest=time;name=n;}
        }catch(Exception ignored){}
        if(!name.isEmpty())return name;
        SharedPreferences p=prefs(c);
        if(near(lat,lon,p.getString("name_lat","NaN"),p.getString("name_lon","NaN")))return place(p.getString("gps_name",""));
        return "";
    }
    static String currentName(Context c){
        SharedPreferences p=prefs(c);
        String city=p.getString("city","");
        if(!city.isEmpty())return city;
        try{return cachedName(c,Double.parseDouble(p.getString("gps_lat","NaN")),Double.parseDouble(p.getString("gps_lon","NaN")));}catch(Exception e){return "";}
    }
    static void resolveName(Context c,double lat,double lon){
        SharedPreferences p=prefs(c);
        long now=System.currentTimeMillis();
        if(near(lat,lon,p.getString("name_attempt_lat","NaN"),p.getString("name_attempt_lon","NaN"))&&now-p.getLong("name_attempt",0)>=0&&now-p.getLong("name_attempt",0)<(p.getString("name_status","").endsWith(": OK")&&!p.getString("name_status","").startsWith("Локальная")?interval(p,false):5)*60000L)return;
        if(!naming.compareAndSet(false,true))return;
        p.edit().putLong("name_attempt",now).putString("name_attempt_lat",Double.toString(lat)).putString("name_attempt_lon",Double.toString(lon)).putString("name_status","Определяем город…").apply();
        {
            String name="",source="Android Geocoder";
            try{
                java.util.concurrent.Future<String> lookup=systemNames.submit(()->{
                    if(!Geocoder.isPresent())return "";
                    java.util.List<Address> list=new Geocoder(c,new Locale("ru")).getFromLocation(lat,lon,1);
                    if(list==null||list.isEmpty())return "";
                    String n=list.get(0).getLocality();
                    return n==null?"":n;
                });
                try{name=lookup.get(5,java.util.concurrent.TimeUnit.SECONDS);}catch(Exception e){lookup.cancel(true);}
                String report="Android: "+(name==null||name.isEmpty()?"нет результата":"OK");
                if(name==null||name.isEmpty()){
                    source="Nominatim";
                    try{
                        JSONObject address=get(String.format(Locale.US,"https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f&zoom=10&accept-language=ru",lat,lon)).getJSONObject("address");
                        for(String field:new String[]{"city","town","village","municipality","hamlet"}){name=address.optString(field,"");if(!name.isEmpty())break;}
                        report+="; Nominatim: "+(name.isEmpty()?"нет результата":"OK");
                    }catch(Exception e){report+="; Nominatim: "+e.getClass().getSimpleName();}
                }
                if(name==null||name.isEmpty()){
                    source="BigDataCloud";
                    try{
                        JSONObject j=get(String.format(Locale.US,"https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=ru",lat,lon));
                        name=j.optString("city","");if(name.isEmpty())name=j.optString("locality","");
                        report+="; BigDataCloud: "+(name.isEmpty()?"нет результата":"OK");
                    }catch(Exception e){report+="; BigDataCloud: "+e.getClass().getSimpleName();}
                }

                p.edit().putString("name_report",report).apply();
                if(name==null||name.isEmpty())throw new IOException("Название не найдено");
                if(!p.getString("city","").isEmpty()||!near(lat,lon,p.getString("gps_lat","NaN"),p.getString("gps_lon","NaN")))return;
                p.edit().putString("gps_name",name).putString("name_lat",Double.toString(lat)).putString("name_lon",Double.toString(lon)).putLong("name_time",System.currentTimeMillis()).putString("name_status",source+": OK").apply();
                SharedPreferences cities=c.getSharedPreferences("city_names",0);
                SharedPreferences.Editor edit=cities.edit();
                java.util.TreeSet<String> keys=new java.util.TreeSet<String>(cities.getAll().keySet());
                for(java.util.Iterator<String> it=keys.iterator();it.hasNext();){String k=it.next();try{JSONObject old=new JSONObject(cities.getString(k,""));if(!near(lat,lon,old.getString("lat"),old.getString("lon")))continue;}catch(Exception ignored){}edit.remove(k);it.remove();}
                while(keys.size()>=200){edit.remove(keys.first());keys.remove(keys.first());}
                edit.putString(Long.toString(System.currentTimeMillis()),new JSONObject().put("lat",Double.toString(lat)).put("lon",Double.toString(lon)).put("name",name).toString()).apply();
                for(String id:new String[]{"weather_yandex","weather_open"}){
                    SharedPreferences a=c.getSharedPreferences(id,0);
                    if("".equals(a.getString("query",null))&&near(lat,lon,a.getString("lat","NaN"),a.getString("lon","NaN"))){a.edit().putString("place",name).apply();if(id.equals("weather_open"))archive(c,a);}
                }
            }catch(Exception e){p.edit().putString("name_status",source+": "+e.getClass().getSimpleName()).apply();}
            finally{naming.set(false);}
        }
    }
    static String diagnostics(Context c){
        SharedPreferences p=prefs(c);
        return "Координаты: "+p.getString("gps_lat","—")+", "+p.getString("gps_lon","—")+"\nГород: "+(currentName(c).isEmpty()?"—":currentName(c))+"\nГеокодирование: "+p.getString("name_status","Не выполнялось")+"\n"+p.getString("name_report","");
    }
    static String place(String name){return "GPS".equals(name)?"":name;}
    static void fetch(Context c, boolean force, boolean ya, Location fix) throws Exception {
        SharedPreferences p=prefs(c);
        SharedPreferences cache=c.getSharedPreferences(ya?"weather_yandex":"weather_open",0);
        String query=p.getString("city","");
        long nowMs=System.currentTimeMillis();
        int interval=interval(p,ya);
        if(!force && (!cache.contains("query")||matches(c,cache,query)) && nowMs>=cache.getLong("attempt",0) && nowMs-cache.getLong("attempt",0)<(query.isEmpty()&&!p.contains("gps_lat")?5:interval)*60000L)return;
        cache.edit().putLong("attempt",nowMs).apply();
        String city=p.getString("city","");
        double lat,lon;
        if(!city.isEmpty() && city.equals(p.getString("geo_query","")) && p.contains("geo_lat") && p.contains("geo_lon")){
            lat=Double.parseDouble(p.getString("geo_lat","0"));lon=Double.parseDouble(p.getString("geo_lon","0"));city=p.getString("geo_name",city);
        } else if(!city.isEmpty()){
            JSONObject j=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&name="+URLEncoder.encode(city,"UTF-8")).getJSONArray("results").getJSONObject(0);
            lat=j.getDouble("latitude");lon=j.getDouble("longitude");
            p.edit().putString("geo_query",city).putString("geo_lat",Double.toString(lat)).putString("geo_lon",Double.toString(lon)).putString("geo_name",j.getString("name")).apply();city=j.getString("name");
        } else {
            if(fix==null)throw new IOException("Нет координат");
            lat=fix.getLatitude();lon=fix.getLongitude();city=cachedName(c,lat,lon);
        }
        final String requestKey=p.getString("key","");
        if(ya){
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
            if(!query.equals(p.getString("city",""))||!requestKey.equals(p.getString("key","")))return;
            String condition=fact.getString("condition");
            String[] codes={"clear","partly-cloudy","cloudy","overcast","drizzle","light-rain","rain","moderate-rain","heavy-rain","continuous-heavy-rain","showers","wet-snow","light-snow","snow","snow-showers","hail","thunderstorm","thunderstorm-with-rain","thunderstorm-with-hail"};
            String[] names={"Ясно","Малооблачно","Облачно","Пасмурно","Морось","Небольшой дождь","Дождь","Умеренный дождь","Сильный дождь","Сильный дождь","Ливень","Мокрый снег","Небольшой снег","Снег","Снегопад","Град","Гроза","Гроза с дождём","Гроза с градом"};
            String desc="Нет описания"; for(int i=0;i<codes.length;i++)if(codes[i].equals(condition))desc=names[i];
            cache.edit().putString("query",query).putString("lat",Double.toString(lat)).putString("lon",Double.toString(lon)).putString("temp",fact.getInt("temp")+"°").putString("desc",desc).putString("place",query.isEmpty()?cachedName(c,lat,lon):city).putString("feels","Ощущается "+fact.getInt("feels_like")+"°").putString("icon",WeatherIcon.yandex(condition,!fact.optString("daytime","d").equals("n"))).putString("source","Яндекс Погода").putLong("updated",now).remove("error").apply();
            return;
        }
        archive(c,cache);
        JSONObject j=get(String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,apparent_temperature,weather_code,is_day&hourly=temperature_2m,apparent_temperature,weather_code,is_day&forecast_days=7&timeformat=unixtime",lat,lon));
        if(!query.equals(p.getString("city","")))return;
        JSONObject hourly=j.getJSONObject("hourly"); j=j.getJSONObject("current");
        int code=j.getInt("weather_code");
        String desc=description(code);
        cache.edit().putString("query",query).putString("lat",Double.toString(lat)).putString("lon",Double.toString(lon)).putString("hourly",hourly.toString()).putString("temp",Math.round(j.getDouble("temperature_2m"))+"°").putString("desc",desc).putString("place",query.isEmpty()?cachedName(c,lat,lon):city).putString("feels","Ощущается "+Math.round(j.getDouble("apparent_temperature"))+"°").putString("icon",WeatherIcon.open(code,j.optInt("is_day",1)==1)).putString("source","Open-Meteo.com").putLong("updated",System.currentTimeMillis()).remove("error").apply();
        archive(c,cache);
    }
    static final int[] INTERVALS={120,180,360,720,1440};
    static int interval(SharedPreferences p,boolean ya){
        int n=p.getInt("interval",180);
        for(int v:INTERVALS)if(v==n)return v;
        return 180;
    }
    static boolean enabled(SharedPreferences p){return p.getBoolean("ya_enabled",!p.getString("key","").isEmpty());}
    static String description(int code){return code==0?"Ясно":code<=2?"Переменная облачность":code==3?"Пасмурно":code<=48?"Туман":code<=57?"Морось":code<=67?"Дождь":code<=77?"Снег":code<=82?"Ливень":code<=86?"Снегопад":"Гроза";}
    static boolean matches(Context c,SharedPreferences a,String query){
        if(!query.equals(a.getString("query",null)))return false;
        if(!query.isEmpty())return true;
        try{
            SharedPreferences p=prefs(c);
            if(!p.contains("gps_lat"))return false;
            Location best=new Location("saved");
            best.setLatitude(Double.parseDouble(p.getString("gps_lat","")));
            best.setLongitude(Double.parseDouble(p.getString("gps_lon","")));
            if(best==null)return false;
            float[] distance=new float[1];
            Location.distanceBetween(best.getLatitude(),best.getLongitude(),Double.parseDouble(a.getString("lat","NaN")),Double.parseDouble(a.getString("lon","NaN")),distance);
            return distance[0]<=25000;
        }catch(Exception e){return false;}
    }
    static synchronized void archive(Context c,SharedPreferences cache){
        if(!cache.contains("hourly"))return;
        try{
            SharedPreferences store=c.getSharedPreferences("weather_locations",0);
            JSONObject entry=new JSONObject(cache.getAll());
            JSONArray times=new JSONObject(entry.getString("hourly")).getJSONArray("time");
            long now=System.currentTimeMillis();
            if(times.getLong(times.length()-1)*1000L+3600000L<=now)return;
            String key=Long.toString(entry.getLong("updated"));
            SharedPreferences.Editor edit=store.edit();
            java.util.TreeMap<Long,String> retained=new java.util.TreeMap<>();
            for(java.util.Map.Entry<String,?> item:store.getAll().entrySet()){
                try{
                    JSONObject old=new JSONObject((String)item.getValue());
                    JSONArray t=new JSONObject(old.getString("hourly")).getJSONArray("time");
                    float[] d=new float[1];
                    Location.distanceBetween(entry.getDouble("lat"),entry.getDouble("lon"),old.getDouble("lat"),old.getDouble("lon"),d);
                    if(t.getLong(t.length()-1)*1000L+3600000L<=now||d[0]<=25000)edit.remove(item.getKey());
                    else retained.put(Long.parseLong(item.getKey()),item.getKey());
                }catch(Exception e){edit.remove(item.getKey());}
            }
            while(retained.size()>=50)edit.remove(retained.remove(retained.firstKey()));
            edit.putString(key,entry.toString()).apply();
        }catch(Exception ignored){}
    }
    static String[] archived(Context c,String query,long now){
        SharedPreferences p=prefs(c);
        double lat,lon;
        try{
            if(query.isEmpty()){
                if(!p.contains("gps_lat"))return null;
                lat=Double.parseDouble(p.getString("gps_lat",""));lon=Double.parseDouble(p.getString("gps_lon",""));
            }else{
                if(!query.equals(p.getString("geo_query","")))return null;
                lat=Double.parseDouble(p.getString("geo_lat",""));lon=Double.parseDouble(p.getString("geo_lon",""));
            }
        }catch(Exception e){return null;}
        float nearest=25000;String[] result=null;
        SharedPreferences store=c.getSharedPreferences("weather_locations",0);
        for(java.util.Map.Entry<String,?> item:store.getAll().entrySet())try{
            JSONObject entry=new JSONObject((String)item.getValue());
            JSONArray t=new JSONObject(entry.getString("hourly")).getJSONArray("time");
            if(t.getLong(t.length()-1)*1000L+3600000L<=now){store.edit().remove(item.getKey()).apply();continue;}
            float[] d=new float[1];Location.distanceBetween(lat,lon,entry.getDouble("lat"),entry.getDouble("lon"),d);
            if(d[0]>nearest)continue;
            JSONObject h=new JSONObject(entry.getString("hourly"));
            for(int i=0;i<t.length();i++){long start=t.getLong(i)*1000L;if(now>=start&&now<start+3600000L){
                int code=h.getJSONArray("weather_code").getInt(i);
                result=new String[]{Math.round(h.getJSONArray("temperature_2m").getDouble(i))+"°",query.isEmpty()?cachedName(c,entry.getDouble("lat"),entry.getDouble("lon")):query,description(code),"Ощущается "+Math.round(h.getJSONArray("apparent_temperature").getDouble(i))+"°",WeatherIcon.open(code,h.getJSONArray("is_day").getInt(i)==1)};
                nearest=d[0];break;
            }}
        }catch(Exception ignored){}
        return result;
    }
    static String[] display(Context c){
        String[] snapshot=cycleDisplay;
        if(cycling&&snapshot!=null)return snapshot.clone();
        if(prefs(c).getBoolean("cycle_pending",false)){String[] saved=WeatherSnapshot.load(c);if(saved!=null)return saved;}
        return displayLive(c);
    }
    private static String[] displayLive(Context c){
        SharedPreferences p=prefs(c); long now=System.currentTimeMillis(); String query=p.getString("city","");
        SharedPreferences y=c.getSharedPreferences("weather_yandex",0), o=c.getSharedPreferences("weather_open",0);
        for(SharedPreferences a:new SharedPreferences[]{y,o}){
            if(a==y&&!enabled(p))continue;
            long age=now-a.getLong("updated",0);
            if(matches(c,a,query)&&a.contains("temp")&&age>=0&&age<interval(p,a==y)*60000L)
                return new String[]{a.getString("temp","—°"),query.isEmpty()?cachedName(c,Double.parseDouble(a.getString("lat","NaN")),Double.parseDouble(a.getString("lon","NaN"))):place(a.getString("place",query)),a.getString("desc",""),a.getString("feels",""),a.getString("icon","")};
        }
        if(matches(c,o,query))try{
            JSONObject h=new JSONObject(o.getString("hourly","")); JSONArray t=h.getJSONArray("time");
            for(int i=0;i<t.length();i++){long start=t.getLong(i)*1000L;if(now>=start&&now<start+3600000L){
                int code=h.getJSONArray("weather_code").getInt(i);
                return new String[]{Math.round(h.getJSONArray("temperature_2m").getDouble(i))+"°",query.isEmpty()?cachedName(c,Double.parseDouble(o.getString("lat","NaN")),Double.parseDouble(o.getString("lon","NaN"))):place(o.getString("place",query)),description(code),"Ощущается "+Math.round(h.getJSONArray("apparent_temperature").getDouble(i))+"°",WeatherIcon.open(code,h.getJSONArray("is_day").getInt(i)==1)};
            }}
        }catch(Exception ignored){}
        String[] backup=archived(c,query,now);
        if(backup!=null)return backup;
        String label=query;
        if(query.isEmpty())try{label=cachedName(c,Double.parseDouble(p.getString("gps_lat","NaN")),Double.parseDouble(p.getString("gps_lon","NaN")));}catch(Exception ignored){}
        return new String[]{"—°",label,"","","unavailable"};
    }
    static void request(Context c, boolean force){request(c,force,null);}
    static final java.util.concurrent.ExecutorService network=java.util.concurrent.Executors.newFixedThreadPool(3);
    static final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    static final java.util.concurrent.atomic.AtomicBoolean queued=new java.util.concurrent.atomic.AtomicBoolean();
    static void request(Context c, boolean force,Runnable done){
        final Context app=c.getApplicationContext();
        android.net.ConnectivityManager cm=(android.net.ConnectivityManager)app.getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkInfo net=cm==null?null:cm.getActiveNetworkInfo();
        final boolean online=net!=null&&net.isConnected();
        if(!force&&!queued.compareAndSet(false,true)){if(done!=null)new android.os.Handler(android.os.Looper.getMainLooper()).post(done);return;}
        worker.execute(()->{
            try{
                SharedPreferences config=prefs(app);
                long now=System.currentTimeMillis(), last=config.getLong("cycle_attempt",0);
                String query=config.getString("city","");
                if(!force&&query.equals(config.getString("cycle_query",null))&&now>=last&&!config.getBoolean("cycle_pending",false)&&now-last<RefreshPolicy.delayMillis(interval(config,false),config.getBoolean("cycle_failed",false)))return;
                cycleDisplay=display(app);WeatherSnapshot.save(app,cycleDisplay);cycling=true;
                config.edit().putLong("cycle_attempt",now).putString("cycle_query",query).putBoolean("cycle_pending",true).commit();
                Location fix=null;
                if(query.isEmpty()){
                    try{fix=locate(app);}catch(Exception ignored){}
                    
                }
                if(!query.equals(config.getString("city","")))return;
                final Location position=fix;
                java.util.List<java.util.concurrent.Future<?>> jobs=new java.util.ArrayList<>();
                if(online&&position!=null)jobs.add(network.submit(()->resolveName(app,position.getLatitude(),position.getLongitude())));
                for(boolean ya:new boolean[]{true,false}){
                    if(ya&&!enabled(config))continue;
                    SharedPreferences cache=app.getSharedPreferences(ya?"weather_yandex":"weather_open",0);
                    if(!online){cache.edit().putString("error","Нет подключения к интернету").apply();continue;}
                    // Manual geocoding is serialized to share one resolved position.
                    Runnable task=()->{try{fetch(app,true,ya,position);}catch(Exception e){cache.edit().putString("error",e.getMessage()==null?"Ошибка сети":e.getMessage()).apply();}};
                    if(query.isEmpty())jobs.add(network.submit(task));else task.run();
                }
                for(java.util.concurrent.Future<?> job:jobs)try{job.get();}catch(Exception ignored){}
                boolean failed=!online||(query.isEmpty()&&position==null)||app.getSharedPreferences("weather_open",0).contains("error")||(enabled(config)&&app.getSharedPreferences("weather_yandex",0).contains("error"));
                WeatherSnapshot.save(app,displayLive(app));
                config.edit().putBoolean("cycle_failed",failed).putBoolean("cycle_pending",false).commit();
            }finally{
                cycling=false;cycleDisplay=null;
                if(!force)queued.set(false);
                ClockWidget.refresh(app);
                if(done!=null)new android.os.Handler(android.os.Looper.getMainLooper()).post(done);
            }
        });
    }
}

package com.coolray.sx11.widget;
import android.content.*;
import android.location.*;
import android.os.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
final class LocationProvider {
 private static float accuracy(Location l){return l.hasAccuracy()?l.getAccuracy():Float.MAX_VALUE;}
 private static boolean valid(Location l){return l!=null&&LocationPolicy.valid(l.getLatitude(),l.getLongitude(),System.currentTimeMillis(),l.getTime());}
 private static Location choose(Location a,Location b){
  if(!valid(b))return a;
  if(!valid(a)||LocationPolicy.prefer(b.getTime(),accuracy(b),a.getTime(),accuracy(a)))return new Location(b);
  return a;
 }
 private static String detail(Location l){
  if(l==null)return "нет координат";
  return l.getProvider()+", возраст "+((System.currentTimeMillis()-l.getTime())/1000)+" с, точность "+(l.hasAccuracy()?Math.round(l.getAccuracy())+" м":"неизвестна");
 }
 static synchronized Location locate(Context c)throws Exception{return locate(c,true);}
 static synchronized Location locate(Context c,boolean save)throws Exception{
  SharedPreferences p=Weather.prefs(c);
  LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
  if(m==null)throw new IOException("LocationManager отсутствует");
  StringBuilder report=new StringBuilder("Android API "+Build.VERSION.SDK_INT+"; поставщики:\n");
  final Map<String,String> states=new LinkedHashMap<>();
  final List<String> providers=m.getAllProviders();
  final Location[] best={null};
  final Object lock=new Object();
  final CountDownLatch arrived=new CountDownLatch(1);
  List<LocationListener> listeners=new ArrayList<>();
  try{
   for(final String provider:providers){
    try{
     boolean enabled=m.isProviderEnabled(provider);
     Location cached=m.getLastKnownLocation(provider);
     synchronized(lock){states.put(provider,(enabled?"вкл":"выкл")+"; "+detail(cached));if(enabled)best[0]=choose(best[0],cached);}
     if(!enabled)continue;
     LocationListener listener=new LocationListener(){
      public void onLocationChanged(Location l){synchronized(lock){best[0]=choose(best[0],l);states.put(provider,"получено: "+detail(l));if(valid(l))arrived.countDown();}}
      public void onProviderEnabled(String name){}
      public void onProviderDisabled(String name){}
      public void onStatusChanged(String name,int status,Bundle extras){}
     };
     m.requestLocationUpdates(provider,0,0,listener,Looper.getMainLooper());
     listeners.add(listener);
     synchronized(lock){states.put(provider,states.get(provider)+"; подписка OK");}
    }catch(RuntimeException e){synchronized(lock){states.put(provider,e.getClass().getSimpleName()+": "+e.getMessage());}}
   }
   boolean cached; synchronized(lock){cached=valid(best[0]);}
   if(!listeners.isEmpty())arrived.await(cached?3:45,TimeUnit.SECONDS);
  }finally{
   for(LocationListener listener:listeners)try{m.removeUpdates(listener);}catch(RuntimeException ignored){}
   synchronized(lock){for(Map.Entry<String,String> e:states.entrySet())report.append(e.getKey()).append(": ").append(e.getValue()).append('\n');}
   if(providers.isEmpty())report.append("Нет поставщиков Android\n");
   p.edit().putString("gps_report",report.toString()).apply();
  }
  Location result; synchronized(lock){result=best[0];}
  if(!valid(result)&&p.getBoolean("wifi_location",false)){
   try{result=WifiLocation.locate(c,report);if(!p.getBoolean("wifi_location",false)){result=null;throw new IOException("Wi-Fi геолокация отключена");}report.append("Wi-Fi: "+result.getProvider()+"; точность "+result.getAccuracy()+" м\n");}
   catch(Exception e){report.append("Wi-Fi: ").append(e.getClass().getSimpleName()).append(": ").append(e.getMessage()).append("\n");}
   p.edit().putString("gps_report",report.toString()).apply();
  }
  if(result!=null&&result.getProvider().startsWith("wifi-mylnikov")&&!p.getBoolean("wifi_mylnikov",false))result=null;
  if(!valid(result)){
   Location cached=trustedCache(p);
   if(cached!=null){
    report.append("Кеш: ").append(detail(cached)).append("\n");
    p.edit().putString("gps_report",report.toString()).apply();
    if(save)store(p,cached,false);
    return cached;
   }
   if(!p.getBoolean("ip_location",false)){report.append("GeoJS: отключён\n");p.edit().putString("gps_report",report.toString()).apply();throw new IOException("Нет свежих координат; IP-геолокация отключена");}
   if(c.checkCallingOrSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new IOException("Нет разрешения геолокации");
   android.net.ConnectivityManager cm=(android.net.ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
   android.net.NetworkInfo net=cm==null?null:cm.getActiveNetworkInfo();
   if(net==null||!net.isConnected())throw new IOException("Нет сети; используется сохранённый прогноз");
   try{result=IpLocation.locate();if(!p.getBoolean("ip_location",false))throw new IOException("IP-геолокация отключена");report.append("GeoJS: приблизительные координаты OK\n");}
   catch(Exception e){report.append("GeoJS: ").append(e.getMessage());p.edit().putString("gps_report",report.toString()).apply();throw e;}
   p.edit().putString("gps_report",report.toString()).apply();
  }
  if(save)store(p,result,true);
  return result;
 }
 static Location trustedCache(SharedPreferences p){
  try{
   String source=p.getString("trusted_provider","");
   if(source.isEmpty()||source.startsWith("ip-")||(source.startsWith("wifi-")&&!p.getBoolean("wifi_location",false))||(source.startsWith("wifi-mylnikov")&&!p.getBoolean("wifi_mylnikov",false)))return null;
   long time=p.getLong("trusted_time",0),age=System.currentTimeMillis()-time;
   if(time<=0||age<0||age>86400000L)return null;
   double lat=Double.parseDouble(p.getString("trusted_lat","NaN")),lon=Double.parseDouble(p.getString("trusted_lon","NaN"));
   float a=p.getFloat("trusted_accuracy",Float.MAX_VALUE);
   if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180||!(a>0&&a<=3000))return null;
   Location l=new Location(source);l.setLatitude(lat);l.setLongitude(lon);l.setTime(time);l.setAccuracy(a);return l;
  }catch(Exception e){return null;}
 }
 static void store(SharedPreferences p,Location l,boolean fresh){
  SharedPreferences.Editor e=p.edit().putString("gps_lat",Double.toString(l.getLatitude())).putString("gps_lon",Double.toString(l.getLongitude())).putLong("gps_time",l.getTime()).putLong("gps_checked",System.currentTimeMillis()).putString("gps_provider",l.getProvider()).putFloat("gps_accuracy",accuracy(l)).putBoolean("gps_cached",!fresh);
  if(fresh&&!l.getProvider().equals("wifi-mylnikov-single")&&!l.getProvider().startsWith("ip-")&&l.hasAccuracy()&&l.getAccuracy()>0&&l.getAccuracy()<=3000)e.putString("trusted_provider",l.getProvider()).putString("trusted_lat",Double.toString(l.getLatitude())).putString("trusted_lon",Double.toString(l.getLongitude())).putLong("trusted_time",l.getTime()).putFloat("trusted_accuracy",l.getAccuracy());
  e.apply();
 }
 static String savedDetail(SharedPreferences p){
  String source=p.getString("gps_provider","—").split(",",2)[0];long time=p.getLong("gps_time",0),age=System.currentTimeMillis()-time;
  float a=p.getFloat("gps_accuracy",Float.MAX_VALUE);
  return source+(p.getBoolean("gps_cached",false)?" (кеш)":"")+", возраст "+(time>0&&age>=0?Long.toString(age/1000)+" с":"неизвестен")+", точность "+(a>0&&a<Float.MAX_VALUE?Math.round(a)+" м":"неизвестна");
 }
}

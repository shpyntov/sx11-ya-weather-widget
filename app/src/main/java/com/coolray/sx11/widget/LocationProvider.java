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
   try{result=WifiLocation.locate(c,report);if(!p.getBoolean("wifi_location",false)){result=null;throw new IOException("Wi-Fi геолокация отключена");}report.append("beaconDB: OK; точность "+result.getAccuracy()+" м\n");}
   catch(Exception e){report.append("beaconDB: ").append(e.getClass().getSimpleName()).append(": ").append(e.getMessage()).append("\n");}
   p.edit().putString("gps_report",report.toString()).apply();
  }
  if(!valid(result)){
   if(!p.getBoolean("ip_location",false))throw new IOException("Нет свежих координат; IP-геолокация отключена");
   if(c.checkCallingOrSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED)throw new IOException("Нет разрешения геолокации");
   android.net.ConnectivityManager cm=(android.net.ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
   android.net.NetworkInfo net=cm==null?null:cm.getActiveNetworkInfo();
   if(net==null||!net.isConnected())throw new IOException("Нет сети; используется сохранённый прогноз");
   try{result=IpLocation.locate();if(!p.getBoolean("ip_location",false))throw new IOException("IP-геолокация отключена");report.append("GeoJS: приблизительные координаты OK\n");}
   catch(Exception e){report.append("GeoJS: ").append(e.getMessage());p.edit().putString("gps_report",report.toString()).apply();throw e;}
   p.edit().putString("gps_report",report.toString()).apply();
  }
  if(save)p.edit().putString("gps_lat",Double.toString(result.getLatitude())).putString("gps_lon",Double.toString(result.getLongitude())).putLong("gps_time",result.getTime()).putLong("gps_checked",System.currentTimeMillis()).putString("gps_provider",detail(result)).apply();
  return result;
 }
}

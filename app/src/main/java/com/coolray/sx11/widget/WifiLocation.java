package com.coolray.sx11.widget;
import android.content.*;
import android.location.Location;
import android.net.wifi.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
final class WifiLocation {
 static final int MAX_ACCURACY=3000;
 static Location parse(JSONObject j)throws Exception{
  JSONObject point=j.getJSONObject("location");
  double lat=point.getDouble("lat"),lon=point.getDouble("lng"),accuracy=j.getDouble("accuracy");
  if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180||(lat==0&&lon==0))throw new IOException("Некорректные координаты Wi-Fi");
  if(Double.isNaN(accuracy)||accuracy<=0||accuracy>MAX_ACCURACY)throw new IOException("Недостаточная точность Wi-Fi: "+accuracy+" м");
  Location l=new Location("wifi-beacondb");l.setLatitude(lat);l.setLongitude(lon);l.setAccuracy((float)accuracy);l.setTime(System.currentTimeMillis());return l;
 }
 static boolean usable(String mac,String ssid){
  if(mac==null||!mac.matches("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")||mac.equals("00:00:00:00:00:00"))return false;
  if((Integer.parseInt(mac.substring(0,2),16)&3)!=0||mac.toLowerCase(Locale.US).startsWith("00:00:5e:"))return false;
  return ssid==null||(!ssid.toLowerCase(Locale.US).endsWith("_nomap")&&!ssid.toLowerCase(Locale.US).endsWith("_optout"));
 }
 static Location locate(Context c,StringBuilder report)throws Exception{
  WifiManager wifi=(WifiManager)c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
  if(wifi==null||!wifi.isWifiEnabled())throw new IOException("Wi-Fi выключен или недоступен");
  CountDownLatch scanned=new CountDownLatch(1);
  BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context ctx,Intent i){scanned.countDown();}};
  c.registerReceiver(receiver,new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION));
  try{
   if(!wifi.startScan())throw new IOException("Сканирование Wi-Fi отклонено");
   if(!scanned.await(12,TimeUnit.SECONDS))throw new IOException("Нет нового результата сканирования Wi-Fi");
   List<ScanResult> found=wifi.getScanResults();
   JSONArray points=new JSONArray();
   if(found==null)throw new IOException("Нет результатов Wi-Fi");
   List<ScanResult> sorted=new ArrayList<>(found);
   Collections.sort(sorted,(a,b)->Integer.compare(b.level,a.level));
   Set<String> seen=new HashSet<>();
   long now=SystemClock.elapsedRealtime()*1000L;
   for(ScanResult ap:sorted){
    if(!usable(ap.BSSID,ap.SSID)||ap.level>=0||ap.level< -120||ap.timestamp<=0||now<ap.timestamp||now-ap.timestamp>60000000L||!seen.add(ap.BSSID.toLowerCase(Locale.US)))continue;
    JSONObject item=new JSONObject();item.put("macAddress",ap.BSSID);item.put("signalStrength",ap.level);points.put(item);
    if(points.length()>=20)break;
   }
   report.append("Wi-Fi: найдено ").append(found.size()).append(", пригодно ").append(points.length()).append('\n');
   if(points.length()<2)throw new IOException("Недостаточно стационарных точек Wi-Fi");
   if(!Weather.prefs(c).getBoolean("wifi_location",false))throw new IOException("Wi-Fi геолокация отключена");
   JSONObject body=new JSONObject();body.put("considerIp",false);body.put("wifiAccessPoints",points);
   try{
    Location l=parse(post(body));report.append("beaconDB: OK\n");return l;
   }catch(Exception e){report.append("beaconDB: ").append(networkError(e)).append('\n');}
   if(!Weather.prefs(c).getBoolean("wifi_mylnikov",false))throw new IOException("Резерв Mylnikov отключён");
   if(!Weather.prefs(c).getBoolean("wifi_location",false))throw new IOException("Wi-Fi геолокация отключена");
   try{
    Location l=parseMylnikov(WeatherHttp.get(mylnikovUrl(points)));
    report.append("Mylnikov: OK\n");return l;
   }catch(Exception e){report.append("Mylnikov: ").append(networkError(e)).append('\n');throw new IOException("Оба Wi-Fi сервиса недоступны",e);}
  }finally{c.unregisterReceiver(receiver);}
 }
 static String mylnikovUrl(JSONArray points)throws Exception{
  StringBuilder query=new StringBuilder();
  for(int i=0;i<points.length();i++){
   JSONObject p=points.getJSONObject(i);
   if(i>0)query.append(';');
   query.append(p.getString("macAddress")).append(',').append(p.getInt("signalStrength"));
  }
  String encoded=android.util.Base64.encodeToString(query.toString().getBytes("UTF-8"),android.util.Base64.NO_WRAP);
  return "https://api.mylnikov.org/geolocation/wifi?v=1.1&data=open&search="+URLEncoder.encode(encoded,"UTF-8");
 }
 static Location parseMylnikov(JSONObject j)throws Exception{
  int status=j.getInt("result");
  if(status!=200)throw new IOException("Mylnikov result "+status);
  JSONObject data=j.getJSONObject("data");
  JSONObject point=new JSONObject().put("lat",data.getDouble("lat")).put("lng",data.getDouble("lon"));
  Location l=parse(new JSONObject().put("location",point).put("accuracy",data.getDouble("range")));
  l.setProvider("wifi-mylnikov");return l;
 }
 static String networkError(Throwable e){
  String category="Ответ / JSON";
  for(Throwable t=e;t!=null;t=t.getCause()){
   if(t instanceof javax.net.ssl.SSLException){category="TLS";break;}
   if(t instanceof UnknownHostException){category="DNS";break;}
   if(t instanceof ConnectException){category="TCP";break;}
   if(t instanceof SocketTimeoutException){category="Тайм-аут";break;}
  }
  return category+": "+WeatherHttp.diagnostic(e);
 }
 private static JSONObject post(JSONObject body)throws Exception{
  HttpsURLConnection h=(HttpsURLConnection)new URL("https://api.beacondb.net/v1/geolocate").openConnection();
  try{
   if(Build.VERSION.SDK_INT<=19)h.setSSLSocketFactory(CompatibleTls.factory());
   h.setInstanceFollowRedirects(false);h.setConnectTimeout(20000);h.setReadTimeout(20000);
   h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");h.setRequestProperty("User-Agent","SX11WeatherWidget/0.6.8 (https://github.com/shpyntov/sx11-ya-weather-widget)");
   byte[] data=body.toString().getBytes("UTF-8");h.setFixedLengthStreamingMode(data.length);
   try(OutputStream out=h.getOutputStream()){out.write(data);}
   int status=h.getResponseCode();if(status!=200)throw new IOException("beaconDB HTTP "+status);
   try(BufferedReader in=new BufferedReader(new InputStreamReader(h.getInputStream(),"UTF-8"))){
    StringBuilder s=new StringBuilder();String line;while((line=in.readLine())!=null){s.append(line);if(s.length()>65536)throw new IOException("Ответ слишком большой");}return new JSONObject(s.toString());
   }
  }finally{h.disconnect();}
 }
}

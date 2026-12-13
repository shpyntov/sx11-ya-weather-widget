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
  Map<String,ScanResult> merged=new HashMap<>();
  JSONArray points=new JSONArray();
  for(int attempt=1;attempt<=3;attempt++){
   if(!Weather.prefs(c).getBoolean("wifi_location",false))throw new IOException("Wi-Fi геолокация отключена");
   CountDownLatch scanned=new CountDownLatch(1);
   BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context ctx,Intent i){scanned.countDown();}};
   c.registerReceiver(receiver,new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION));
   try{
    if(!wifi.startScan())report.append("Wi-Fi: сканирование отклонено\n");
    else if(!scanned.await(12,TimeUnit.SECONDS))report.append("Wi-Fi: тайм-аут сканирования\n");
    else{
     List<ScanResult> found=wifi.getScanResults();
     long now=SystemClock.elapsedRealtime()*1000L;
     Map<String,Integer> rejected=new TreeMap<>();
     if(found!=null)for(ScanResult ap:found){
      String reason=rejection(ap.BSSID,ap.SSID,ap.level,ap.timestamp,now);
      if(reason!=null){Integer n=rejected.get(reason);rejected.put(reason,n==null?1:n+1);continue;}
      String key=ap.BSSID.toLowerCase(Locale.US);
      ScanResult old=merged.get(key);
      if(old==null||ap.timestamp>old.timestamp||(ap.timestamp==old.timestamp&&ap.level>old.level))merged.put(key,ap);
     }
     report.append("Wi-Fi скан ").append(attempt).append(": найдено ").append(found==null?0:found.size()).append("; исключено ").append(rejected).append('\n');
    }
   }finally{c.unregisterReceiver(receiver);}
   points=collect(merged,SystemClock.elapsedRealtime()*1000L);
   report.append("Wi-Fi: уникальных пригодных ").append(points.length()).append('\n');
   if(points.length()>=2)break;
   if(attempt<3)Thread.sleep(1500);
  }
  if(points.length()==0)throw new IOException("Нет пригодных точек Wi-Fi");
  if(!Weather.prefs(c).getBoolean("wifi_location",false))throw new IOException("Wi-Fi геолокация отключена");
  if(points.length()>=2){
   JSONObject body=new JSONObject().put("considerIp",false).put("wifiAccessPoints",points);
   try{Location l=parse(post(body));report.append("beaconDB: OK\n");return l;}
   catch(Exception e){report.append("beaconDB: ").append(networkError(e)).append('\n');}
  }else report.append("beaconDB: пропущен (нужно минимум 2 точки)\n");
  if(!Weather.prefs(c).getBoolean("wifi_mylnikov",false))throw new IOException("Резерв Mylnikov отключён");
  if(!Weather.prefs(c).getBoolean("wifi_location",false))throw new IOException("Wi-Fi геолокация отключена");
  try{
   Location l=parseMylnikov(WeatherHttp.get(mylnikovUrl(points)));
   if(points.length()==1){l.setProvider("wifi-mylnikov-single");l.setAccuracy(Math.max(1000,l.getAccuracy()));}
   report.append("Mylnikov: OK; точек ").append(points.length()).append('\n');return l;
  }catch(Exception e){report.append("Mylnikov: ").append(networkError(e)).append('\n');throw new IOException("Wi-Fi геолокация не удалась",e);}
 }
 static String rejection(String mac,String ssid,int level,long timestamp,long now){
  if(mac==null||!mac.matches("(?i)[0-9a-f]{2}(:[0-9a-f]{2}){5}")||mac.equals("00:00:00:00:00:00"))return "некорректный BSSID";
  if(!usable(mac,ssid))return ssid!=null&&(ssid.toLowerCase(Locale.US).endsWith("_nomap")||ssid.toLowerCase(Locale.US).endsWith("_optout"))?"отказ от геолокации":"локальный/служебный BSSID";
  if(level>=0||level< -120)return "некорректный сигнал";
  if(timestamp<=0||now<timestamp||now-timestamp>60000000L)return "устаревший результат";
  return null;
 }
 static JSONArray collect(Map<String,ScanResult> merged,long now)throws Exception{
  List<ScanResult> sorted=new ArrayList<>(merged.values());
  Collections.sort(sorted,(a,b)->Integer.compare(b.level,a.level));
  JSONArray points=new JSONArray();
  for(ScanResult ap:sorted){
   if(rejection(ap.BSSID,ap.SSID,ap.level,ap.timestamp,now)!=null)continue;
   points.put(new JSONObject().put("macAddress",ap.BSSID).put("signalStrength",ap.level));
   if(points.length()>=20)break;
  }
  return points;
 }
 static String mylnikovUrl(JSONArray points)throws Exception{
  if(points.length()==1)return "https://api.mylnikov.org/geolocation/wifi?v=1.1&data=open&bssid="+URLEncoder.encode(points.getJSONObject(0).getString("macAddress"),"UTF-8");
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
  String message=e.getMessage(),extra="";
  if(message!=null){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:HTTP |result )\\d{3}|Недостаточная точность Wi-Fi: [0-9.Ee+\\-]+ м|Некорректные координаты Wi-Fi").matcher(message);
   if(m.find())extra="; "+m.group();
  }
  return category+": "+WeatherHttp.diagnostic(e)+extra;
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

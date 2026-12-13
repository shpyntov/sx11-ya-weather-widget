package com.coolray.sx11.widget;
import android.test.AndroidTestCase;
import android.os.Build;
import javax.net.ssl.*;
import java.util.Arrays;
public class LegacyDeviceTlsTest extends AndroidTestCase {
 public void testLegacyInitialization() throws Exception {
  assertEquals(18,Build.VERSION.SDK_INT);
  SSLSocketFactory factory=CompatibleTls.factory();
  assertTrue(CompatibleTls.status(),CompatibleTls.status().contains("TrustManager OK"));
  try(SSLSocket socket=(SSLSocket)factory.createSocket()){
   assertTrue(Arrays.equals(new String[]{"TLSv1.2"},socket.getEnabledProtocols()));
  }
 }
 public void testIpLocationParsing() throws Exception {
  org.json.JSONObject j=new org.json.JSONObject("{\"latitude\":\"55.21\",\"longitude\":\"34.29\",\"city\":\"Vyazma\"}");
  android.location.Location l=IpLocation.parse(j);
  assertEquals("ip-geojs",l.getProvider());
  assertEquals(55.21,l.getLatitude(),0.00001);
  assertEquals(34.29,l.getLongitude(),0.00001);
  assertFalse(l.hasAccuracy());
  j.put("latitude",91);
  try{IpLocation.parse(j);fail("Invalid latitude accepted");}catch(java.io.IOException expected){}
  j.put("latitude",55.21);j.put("city","");
  try{IpLocation.parse(j);fail("Missing city accepted");}catch(java.io.IOException expected){}
 }
 public void testWifiLocationParsing() throws Exception {
  org.json.JSONObject j=new org.json.JSONObject("{\"location\":{\"lat\":55.21,\"lng\":34.29},\"accuracy\":150}");
  android.location.Location l=WifiLocation.parse(j);
  assertEquals("wifi-beacondb",l.getProvider());
  assertEquals(150.0,l.getAccuracy(),0.01);
  assertEquals(55.21,l.getLatitude(),0.00001);
  j.put("accuracy",50000);
  try{WifiLocation.parse(j);fail("Imprecise location accepted");}catch(java.io.IOException expected){}
  j.put("accuracy",0);
  try{WifiLocation.parse(j);fail("Zero accuracy accepted");}catch(java.io.IOException expected){}
 }
 public void testWifiFilter(){
  assertTrue(WifiLocation.usable("00:11:22:33:44:55","Home"));
  assertFalse(WifiLocation.usable("02:11:22:33:44:55","Mobile"));
  assertFalse(WifiLocation.usable("ff:ff:ff:ff:ff:ff","Broadcast"));
  assertFalse(WifiLocation.usable("00:11:22:33:44:55","Home_nomap"));
 }
 public void testMylnikovParsing() throws Exception {
  org.json.JSONObject j=new org.json.JSONObject("{\"result\":200,\"data\":{\"lat\":55.21,\"lon\":34.29,\"range\":150}}");
  android.location.Location l=WifiLocation.parseMylnikov(j);
  assertEquals("wifi-mylnikov",l.getProvider());
  assertEquals(150.0,l.getAccuracy(),0.01);
  j.put("result",404);
  try{WifiLocation.parseMylnikov(j);fail("Not found accepted");}catch(java.io.IOException expected){}
 }
 public void testTrustedCache() {
  android.content.SharedPreferences p=getContext().getSharedPreferences("test_trusted",0);
  p.edit().clear().commit();
  try{
   android.location.Location l=new android.location.Location("gps");
   long time=System.currentTimeMillis()-10000;
   l.setTime(time);l.setLatitude(55);l.setLongitude(34);l.setAccuracy(100);
   LocationProvider.store(p,l,true);
   android.location.Location ip=new android.location.Location("ip-geojs");
   ip.setTime(System.currentTimeMillis());ip.setLatitude(59);ip.setLongitude(30);
   LocationProvider.store(p,ip,true);
   android.location.Location cached=LocationProvider.trustedCache(p);
   assertNotNull(cached);assertEquals(time,cached.getTime());
   LocationProvider.store(p,cached,false);
   assertTrue(LocationProvider.savedDetail(p).contains("кеш"));
   p.edit().putLong("trusted_time",System.currentTimeMillis()-86400001L).commit();
   assertNull(LocationProvider.trustedCache(p));
  }finally{p.edit().clear().commit();}
 }
 public void testSingleApAndRejection() throws Exception {
  org.json.JSONArray points=new org.json.JSONArray();
  points.put(new org.json.JSONObject().put("macAddress","00:11:22:33:44:55").put("signalStrength",-70));
  assertTrue(WifiLocation.mylnikovUrl(points).contains("&bssid=00%3A11%3A22%3A33%3A44%3A55"));
  points.put(new org.json.JSONObject().put("macAddress","00:11:22:33:44:66").put("signalStrength",-80));
  assertTrue(WifiLocation.mylnikovUrl(points).contains("&search="));
  assertNull(WifiLocation.rejection("00:11:22:33:44:55","Home",-70,90000000,100000000));
  assertNotNull(WifiLocation.rejection("00:11:22:33:44:55","Home",-70,1000000,100000000));
  assertNotNull(WifiLocation.rejection("00:11:22:33:44:55","Home_nomap",-70,90000000,100000000));
  assertTrue(WifiLocation.networkError(new java.io.IOException("beaconDB HTTP 404")).contains("HTTP 404"));
  assertFalse(WifiLocation.networkError(new java.io.IOException("private 00:11:22:33:44:55")).contains("00:11"));
 }
 public void testSingleApNotTrusted(){
  android.content.SharedPreferences p=getContext().getSharedPreferences("test_single_ap",0);
  p.edit().clear().commit();
  try{
   android.location.Location l=new android.location.Location("wifi-mylnikov-single");
   l.setTime(System.currentTimeMillis());l.setLatitude(55);l.setLongitude(34);l.setAccuracy(1000);
   LocationProvider.store(p,l,true);
   assertFalse(p.contains("trusted_provider"));
  }finally{p.edit().clear().commit();}
 }
}

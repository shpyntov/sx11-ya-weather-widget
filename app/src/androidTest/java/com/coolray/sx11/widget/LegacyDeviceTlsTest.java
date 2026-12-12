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
}

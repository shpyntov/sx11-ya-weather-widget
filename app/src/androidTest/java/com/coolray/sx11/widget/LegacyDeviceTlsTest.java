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
}

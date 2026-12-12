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
}

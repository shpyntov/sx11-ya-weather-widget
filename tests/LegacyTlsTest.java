package com.coolray.sx11.widget;
import javax.net.ssl.*;
import java.util.Arrays;
public class LegacyTlsTest {
 public static void main(String[] args)throws Exception{
  if(!Arrays.equals(LegacyTls.protocols(new String[]{"TLSv1","TLSv1.2","TLSv1.3"}),new String[]{"TLSv1.2"}))throw new AssertionError("protocol selection");
  try{LegacyTls.protocols(new String[]{"SSLv3","TLSv1"});throw new AssertionError("insecure fallback");}catch(SSLException expected){}
  SSLSocketFactory factory=new LegacyTls((SSLSocketFactory)SSLSocketFactory.getDefault());
  try(SSLSocket socket=(SSLSocket)factory.createSocket()){
   if(!Arrays.equals(socket.getEnabledProtocols(),new String[]{"TLSv1.2"}))throw new AssertionError("socket protocols");
  }
  System.out.println("Legacy TLS tests passed");
 }
}

package com.coolray.sx11.widget;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
import java.util.Arrays;
public class ConscryptTlsTest {
 public static void main(String[] args)throws Exception{
  Provider provider=CompatibleTls.provider();
  KeyStore roots;
  try(InputStream in=new FileInputStream(args[0])){roots=TrustedRoots.load(in,new X509Certificate[0]);}
  if(roots.size()!=113)throw new AssertionError("Expected 113 Mozilla roots");
  TrustManagerFactory tmf=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
  tmf.init(roots);
  X509TrustManager trust=TrustedRoots.manager(tmf);
  if(trust.getAcceptedIssuers().length!=113)throw new AssertionError("Missing trust anchors");
  try{trust.checkServerTrusted(new X509Certificate[0],"RSA");throw new AssertionError("Empty chain accepted");}catch(CertificateException|IllegalArgumentException expected){}
  SSLSocketFactory factory=CompatibleTls.create(provider,roots);
  try(SSLSocket socket=(SSLSocket)factory.createSocket()){
   if(!Arrays.equals(socket.getEnabledProtocols(),new String[]{"TLSv1.2"}))throw new AssertionError("TLS protocol");
  }
  System.out.println("Conscrypt + platform trust and TLS tests passed: "+roots.size()+" roots");
 }
}

package com.coolray.sx11.widget;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
public class TrustedRootsTest {
 public static void main(String[] args)throws Exception{
  KeyStore roots;
  try(InputStream in=new FileInputStream(args[0])){roots=TrustedRoots.load(in,new X509Certificate[0]);}
  if(roots.size()<100)throw new AssertionError("Missing roots");
  X509Certificate cert=(X509Certificate)roots.getCertificate("mozilla-0");
  try(InputStream in=new FileInputStream(args[0])){
   KeyStore combined=TrustedRoots.load(in,new X509Certificate[]{cert});
   if(!cert.equals(combined.getCertificate("system-0")))throw new AssertionError("System root lost");
  }
  try{TrustedRoots.load(new ByteArrayInputStream(new byte[0]),new X509Certificate[0]);throw new AssertionError("Empty bundle accepted");}catch(CertificateException|IOException expected){}
  byte[] bytes=java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0]));
  for(int size:new int[]{4,8,bytes.length-1}){
   try{TrustedRoots.load(new ByteArrayInputStream(java.util.Arrays.copyOf(bytes,size)),new X509Certificate[0]);throw new AssertionError("Truncated bundle accepted");}catch(CertificateException|IOException expected){}
  }
  TrustManagerFactory factory=TrustManagerFactory.getInstance("PKIX");factory.init(roots);
  try{TrustedRoots.manager(factory).checkServerTrusted(new X509Certificate[0],"RSA");throw new AssertionError("Empty chain accepted");}catch(CertificateException|IllegalArgumentException expected){}
  System.out.println("Mozilla trust store tests passed: "+roots.size()+" roots");
 }
}

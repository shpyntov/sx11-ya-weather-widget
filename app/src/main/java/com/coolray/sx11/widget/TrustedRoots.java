package com.coolray.sx11.widget;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
final class TrustedRoots {
    static KeyStore load(InputStream bundle, X509Certificate[] system)throws GeneralSecurityException,IOException{
        KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());
        store.load(null,null);
        int i=0;
        for(X509Certificate cert:system)store.setCertificateEntry("system-"+i++,cert);
        int count=0;
        DataInputStream in=new DataInputStream(bundle);
        if(in.readInt()!=0x43413031)throw new CertificateException("Invalid DER bundle header");
        int expected=in.readInt();
        if(expected<100||expected>300)throw new CertificateException("Invalid CA count: "+expected);
        CertificateFactory parser=CertificateFactory.getInstance("X.509");
        for(int index=0;index<expected;index++){
            int length=in.readInt();
            if(length<128||length>32768)throw new CertificateException("Invalid DER length at "+index);
            byte[] der=new byte[length];
            in.readFully(der);
            java.security.cert.Certificate cert=parser.generateCertificate(new ByteArrayInputStream(der));
            if(!(cert instanceof X509Certificate)||((X509Certificate)cert).getBasicConstraints()<0)throw new CertificateException("Non-CA in Mozilla bundle");
            store.setCertificateEntry("mozilla-"+count++,cert);
        }
        if(in.read()!=-1)throw new CertificateException("Trailing DER bundle data");
        if(count!=expected)throw new CertificateException("Incomplete Mozilla CA bundle: "+count);
        return store;
    }
    static X509TrustManager manager(TrustManagerFactory factory)throws GeneralSecurityException{
        for(TrustManager manager:factory.getTrustManagers())if(manager instanceof X509TrustManager)return (X509TrustManager)manager;
        throw new GeneralSecurityException("No X509 trust manager");
    }
}

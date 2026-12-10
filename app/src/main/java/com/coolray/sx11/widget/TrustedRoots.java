package com.coolray.sx11.widget;
import java.io.*;
import java.security.*;
import java.security.cert.*;
import javax.net.ssl.*;
final class TrustedRoots {
    static KeyStore load(InputStream pem, X509Certificate[] system)throws GeneralSecurityException,IOException{
        KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());
        store.load(null,null);
        int i=0;
        for(X509Certificate cert:system)store.setCertificateEntry("system-"+i++,cert);
        int count=0;
        for(java.security.cert.Certificate cert:CertificateFactory.getInstance("X.509").generateCertificates(pem)){
            if(!(cert instanceof X509Certificate)||((X509Certificate)cert).getBasicConstraints()<0)throw new CertificateException("Non-CA in Mozilla bundle");
            store.setCertificateEntry("mozilla-"+count++,cert);
        }
        if(count<100)throw new CertificateException("Incomplete Mozilla CA bundle: "+count);
        return store;
    }
    static X509TrustManager manager(TrustManagerFactory factory)throws GeneralSecurityException{
        for(TrustManager manager:factory.getTrustManagers())if(manager instanceof X509TrustManager)return (X509TrustManager)manager;
        throw new GeneralSecurityException("No X509 trust manager");
    }
}

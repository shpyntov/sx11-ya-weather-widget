package com.coolray.sx11.widget;
import javax.net.ssl.*;
import java.security.*;
import org.conscrypt.Conscrypt;
final class CompatibleTls {
    private static SSLSocketFactory factory;
    private static volatile String status="TLS: не инициализирован";
    static String status(){return status;}
    static Provider provider() throws GeneralSecurityException {
        if(!Conscrypt.isAvailable())throw new GeneralSecurityException("Conscrypt unavailable");
        Provider p=Conscrypt.newProviderBuilder().provideTrustManager(false).build();
        if(p.getService("SSLContext","TLSv1.2")==null)throw new NoSuchAlgorithmException("Conscrypt SSLContext.TLSv1.2");
        return p;
    }
    static SSLSocketFactory create(Provider provider,KeyStore roots)throws GeneralSecurityException {
        TrustManagerFactory combined=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        combined.init(roots);
        SSLContext context=SSLContext.getInstance("TLSv1.2",provider);
        context.init(null,new TrustManager[]{TrustedRoots.manager(combined)},null);
        return new LegacyTls(context.getSocketFactory());
    }
    static synchronized SSLSocketFactory factory() throws GeneralSecurityException, java.io.IOException {
        if(factory==null){
            status="TLS: системные CA";
            TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init((KeyStore)null);
            status="TLS: регистрация Conscrypt";
            Provider provider=provider();
            status="TLS: загрузка DER";
            KeyStore roots;
            try(java.io.InputStream pem=CompatibleTls.class.getResourceAsStream("/mozilla-ca.derbundle")){
                if(pem==null)throw new java.io.IOException("Mozilla CA bundle missing");
                roots=TrustedRoots.load(pem,TrustedRoots.manager(trust).getAcceptedIssuers());
            }
            status="TLS: DER OK; всего CA: "+roots.size()+"; PKIX / SSLContext";
            factory=create(provider,roots);
            status="TLS: Conscrypt + системный TrustManager OK; всего CA: "+roots.size();
        }
        return factory;
    }
    private static final class SSLExceptionWrapper extends GeneralSecurityException {
        SSLExceptionWrapper(String message){super(message);}
    }
}

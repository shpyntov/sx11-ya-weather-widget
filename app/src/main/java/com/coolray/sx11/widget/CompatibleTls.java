package com.coolray.sx11.widget;
import javax.net.ssl.*;
import java.security.*;
import org.conscrypt.Conscrypt;
final class CompatibleTls {
    private static SSLSocketFactory factory;
    static synchronized SSLSocketFactory factory() throws GeneralSecurityException, java.io.IOException {
        if(factory==null){
            if(!Conscrypt.isAvailable())throw new SSLExceptionWrapper("Conscrypt unavailable");
            TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init((KeyStore)null);
            java.security.Provider provider=Conscrypt.newProvider();
            KeyStore roots;
            try(java.io.InputStream pem=CompatibleTls.class.getResourceAsStream("/mozilla-ca.derbundle")){
                if(pem==null)throw new java.io.IOException("Mozilla CA bundle missing");
                roots=TrustedRoots.load(pem,TrustedRoots.manager(trust).getAcceptedIssuers());
            }
            TrustManagerFactory combined=TrustManagerFactory.getInstance("PKIX",provider);
            combined.init(roots);
            SSLContext context=SSLContext.getInstance("TLS",provider);
            context.init(null,new TrustManager[]{TrustedRoots.manager(combined)},null);
            factory=new LegacyTls(context.getSocketFactory());
        }
        return factory;
    }
    private static final class SSLExceptionWrapper extends GeneralSecurityException {
        SSLExceptionWrapper(String message){super(message);}
    }
}

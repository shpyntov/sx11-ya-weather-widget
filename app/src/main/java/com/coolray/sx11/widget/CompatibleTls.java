package com.coolray.sx11.widget;
import javax.net.ssl.*;
import java.security.*;
import org.conscrypt.Conscrypt;
final class CompatibleTls {
    private static SSLSocketFactory factory;
    static synchronized SSLSocketFactory factory() throws GeneralSecurityException {
        if(factory==null){
            if(!Conscrypt.isAvailable())throw new SSLExceptionWrapper("Conscrypt unavailable");
            TrustManagerFactory trust=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init((KeyStore)null);
            SSLContext context=SSLContext.getInstance("TLS",Conscrypt.newProvider());
            context.init(null,trust.getTrustManagers(),null);
            factory=new LegacyTls(context.getSocketFactory());
        }
        return factory;
    }
    private static final class SSLExceptionWrapper extends GeneralSecurityException {
        SSLExceptionWrapper(String message){super(message);}
    }
}

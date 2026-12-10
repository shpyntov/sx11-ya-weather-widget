package com.coolray.sx11.widget;
import javax.net.ssl.*;
import java.net.*;
import java.io.*;
final class LegacyTls extends SSLSocketFactory {
    private final SSLSocketFactory delegate;
    LegacyTls(SSLSocketFactory delegate){this.delegate=delegate;}
    static String[] protocols(String[] supported)throws SSLException{
        for(String p:supported)if("TLSv1.2".equals(p))return new String[]{"TLSv1.2"};
        throw new SSLException("TLS 1.2 is not supported");
    }
    private Socket configure(Socket socket)throws IOException{
        try{
            SSLSocket ssl=(SSLSocket)socket;
            ssl.setEnabledProtocols(protocols(ssl.getSupportedProtocols()));
            return ssl;
        }catch(IOException|RuntimeException e){try{socket.close();}catch(IOException ignored){}throw e;}
    }
    public String[] getDefaultCipherSuites(){return delegate.getDefaultCipherSuites();}
    public String[] getSupportedCipherSuites(){return delegate.getSupportedCipherSuites();}
    public Socket createSocket()throws IOException{return configure(delegate.createSocket());}
    public Socket createSocket(Socket s,String host,int port,boolean close)throws IOException{return configure(delegate.createSocket(s,host,port,close));}
    public Socket createSocket(String host,int port)throws IOException{return configure(delegate.createSocket(host,port));}
    public Socket createSocket(String host,int port,InetAddress local,int localPort)throws IOException{return configure(delegate.createSocket(host,port,local,localPort));}
    public Socket createSocket(InetAddress host,int port)throws IOException{return configure(delegate.createSocket(host,port));}
    public Socket createSocket(InetAddress host,int port,InetAddress local,int localPort)throws IOException{return configure(delegate.createSocket(host,port,local,localPort));}
}

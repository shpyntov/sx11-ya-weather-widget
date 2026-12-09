package com.coolray.sx11.widget;

import android.content.Context;
import android.location.Location;
import java.io.*;
import java.util.zip.GZIPInputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** Streaming lookup: bounded memory, never reads assets on the UI thread. */
final class OfflineCities {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private static volatile Result last;
    private static boolean busy;
    private static final class Result {
        final double lat,lon; final String name;
        Result(double lat,double lon,String name){this.lat=lat;this.lon=lon;this.name=name;}
    }
    private static boolean same(Result r,double lat,double lon){
        return r!=null&&Math.abs(r.lat-lat)<0.001&&Math.abs(r.lon-lon)<0.001;
    }
    static String nearest(Context c,double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180)return "";
        Result r=last;
        if(same(r,lat,lon))return r.name;
        if(android.os.Looper.myLooper()!=android.os.Looper.getMainLooper())return lookup(lat,lon,c);
        final Context app=c.getApplicationContext();
        synchronized(OfflineCities.class){
            if(!busy){busy=true;worker.execute(()->{
                try{lookup(lat,lon,app);}
                finally{synchronized(OfflineCities.class){busy=false;}new android.os.Handler(android.os.Looper.getMainLooper()).post(()->ClockWidget.refresh(app));}
            });}
        }
        return "";
    }
    private static String lookup(double lat,double lon,Context c){
        Result r=last;if(same(r,lat,lon))return r.name;
        String name="";float best=25000;float[] d=new float[1];
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(c.getAssets().open("geonames.bin.gz")),32768))){
            int n=in.readInt();if(n<1000||n>2000000)throw new IOException("Invalid GeoNames count");
            byte[] buf=new byte[65535];
            for(int i=0;i<n;i++){
                int a=in.readInt(),b=in.readInt(),len=in.readUnsignedShort();
                if(a/100000.0>lat+0.24)break;
                in.readFully(buf,0,len);
                if(a/100000.0<lat-0.24)continue;
                Location.distanceBetween(lat,lon,a/100000.0,b/100000.0,d);
                if(d[0]<=best){best=d[0];name=new String(buf,0,len,"UTF-8");}
            }
        }catch(IOException e){android.util.Log.e("OfflineCities","GeoNames asset unavailable",e);}
        last=new Result(lat,lon,name);return name;
    }
}

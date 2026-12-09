package com.coolray.sx11.widget;

import android.content.Context;
import android.location.Location;
import java.io.*;
import java.util.zip.GZIPInputStream;

/** GeoNames populated places; nearest centre, not administrative boundaries. */
final class OfflineCities {
    private static volatile Data data;
    private static final class Data {
        final int[] lat,lon,offset;
        final byte[] names;
        Data(int[] lat,int[] lon,int[] offset,byte[] names){this.lat=lat;this.lon=lon;this.offset=offset;this.names=names;}
    }
    private static synchronized Data load(Context c) throws IOException {
        if(data!=null)return data;
        DataInputStream in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(c.getAssets().open("geonames.bin.gz"))));
        try{
            int n=in.readInt();
            if(n<1000||n>2000000)throw new IOException("Invalid GeoNames count");
            int[] lat=new int[n],lon=new int[n],offset=new int[n+1];
            ByteArrayOutputStream names=new ByteArrayOutputStream();
            for(int i=0;i<n;i++){
                lat[i]=in.readInt();lon[i]=in.readInt();
                byte[] b=new byte[in.readUnsignedShort()];in.readFully(b);
                names.write(b);offset[i+1]=names.size();
            }
            data=new Data(lat,lon,offset,names.toByteArray());return data;
        }finally{in.close();}
    }
    static String nearest(Context c,double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180)return "";
        try{
            Data a=load(c);
            int low=(int)((lat-0.24)*100000),high=(int)((lat+0.24)*100000);
            int l=0,r=a.lat.length;
            while(l<r){int m=(l+r)>>>1;if(a.lat[m]<low)l=m+1;else r=m;}
            float best=25000;int index=-1;float[] d=new float[1];
            for(int i=l;i<a.lat.length&&a.lat[i]<=high;i++){
                Location.distanceBetween(lat,lon,a.lat[i]/100000.0,a.lon[i]/100000.0,d);
                if(d[0]<=best){best=d[0];index=i;}
            }
            return index<0?"":new String(a.names,a.offset[index],a.offset[index+1]-a.offset[index],"UTF-8");
        }catch(IOException e){android.util.Log.e("OfflineCities","GeoNames asset unavailable",e);return "";}
    }
}

package com.coolray.sx11.widget;
import android.content.*;
import android.location.*;
import java.io.*;
final class LocationProvider {
    static Location locate(Context c) throws Exception {
        SharedPreferences p=Weather.prefs(c);
        long age=System.currentTimeMillis()-p.getLong("gps_checked",0);
        if(RefreshPolicy.fresh(System.currentTimeMillis(),p.getLong("gps_time",0))&&age>=0&&age<300000L&&p.contains("gps_lat")&&p.contains("gps_lon")){
            Location saved=new Location("saved");
            saved.setLatitude(Double.parseDouble(p.getString("gps_lat","0")));
            saved.setLongitude(Double.parseDouble(p.getString("gps_lon","0")));
            saved.setTime(p.getLong("gps_time",0));return saved;
        }
        LocationManager m=(LocationManager)c.getSystemService(Context.LOCATION_SERVICE);
        Location best=null;
        java.util.List<String> providers=m.getProviders(true);
        for(String provider:providers){
            try{Location l=m.getLastKnownLocation(provider);
            if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}catch(SecurityException ignored){}
        }
        if(best==null||!RefreshPolicy.fresh(System.currentTimeMillis(),best.getTime())){
            final java.util.concurrent.CountDownLatch latch=new java.util.concurrent.CountDownLatch(1);
            final java.util.concurrent.atomic.AtomicReference<Location> result=new java.util.concurrent.atomic.AtomicReference<>();
            LocationListener listener=new LocationListener(){
                public void onLocationChanged(Location l){result.set(l);latch.countDown();}
                public void onProviderEnabled(String provider){}
                public void onProviderDisabled(String provider){}
                public void onStatusChanged(String provider,int status,android.os.Bundle extras){}
            };
            boolean registered=false;
            try{
                for(String provider:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER}){
                    if(!providers.contains(provider))continue;
                    try{m.requestLocationUpdates(provider,0,0,listener,android.os.Looper.getMainLooper());registered=true;}catch(IllegalArgumentException|SecurityException ignored){}
                }
                if(registered)latch.await(45,java.util.concurrent.TimeUnit.SECONDS);
                if(result.get()!=null)best=result.get();
            }finally{if(registered)m.removeUpdates(listener);}
        }
        if(best!=null&&RefreshPolicy.fresh(System.currentTimeMillis(),best.getTime())){
            p.edit().putString("gps_lat",Double.toString(best.getLatitude())).putString("gps_lon",Double.toString(best.getLongitude())).putLong("gps_time",best.getTime()).putLong("gps_checked",System.currentTimeMillis()-best.getTime()<300000L?System.currentTimeMillis():0L).apply();
            return best;
        }
        throw new IOException("Нет координат. Проверьте GPS и разрешение геолокации");
    }
}

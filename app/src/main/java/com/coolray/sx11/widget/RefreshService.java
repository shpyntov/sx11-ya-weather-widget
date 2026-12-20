package com.coolray.sx11.widget;
import android.app.Service;
import android.content.*;
import android.os.*;
public class RefreshService extends Service {
    static void schedule(Context c){
        if(Build.VERSION.SDK_INT>=21){ModernRefreshJob.schedule(c);return;}
        c.startService(new Intent(c,RefreshService.class));
    }
    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent i,int flags,int id){
        Weather.request(this,false,()->{stopSelf(id);if(Weather.reconnectPending(this))schedule(this);});
        return START_NOT_STICKY;
    }
}

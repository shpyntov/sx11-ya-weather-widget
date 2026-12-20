package com.coolray.sx11.widget;
import android.app.job.*;
import android.content.*;
public class ModernRefreshJob extends JobService {
    private static volatile boolean running;
    static void schedule(Context c){
        if(running)return;
        JobScheduler scheduler=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(scheduler!=null)scheduler.schedule(new JobInfo.Builder(581,new ComponentName(c,ModernRefreshJob.class)).setMinimumLatency(1000).setOverrideDeadline(60000).build());
    }
    public boolean onStartJob(JobParameters p){running=true;Weather.request(this,false,()->{running=false;jobFinished(p,false);if(Weather.reconnectPending(this))schedule(this);});return true;}
    public boolean onStopJob(JobParameters p){running=false;return true;}
}

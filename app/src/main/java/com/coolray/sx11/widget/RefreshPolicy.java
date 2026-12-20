package com.coolray.sx11.widget;
final class RefreshPolicy {
    static boolean fresh(long now,long fix){return fix>0&&now>=fix&&now-fix<300000L;}
    static long delayMillis(int minutes, boolean failed) { return (failed ? 30L : minutes)*60000L; }
    static boolean current(long now,long success,int minutes){
        return success>0&&now>=success&&now-success<minutes*60000L;
    }
    static boolean shouldAttempt(long now,long success,long attempt,int minutes,boolean failed,boolean reconnect,boolean online,boolean changed,boolean interrupted){
        if(!online)return false;
        if(!changed&&current(now,success,minutes))return false;
        if(reconnect||changed||interrupted)return true;
        return !failed||attempt<=0||now<attempt||now-attempt>=delayMillis(minutes,true);
    }
    static boolean reconnected(boolean wasOnline,boolean online){return !wasOnline&&online;}
}

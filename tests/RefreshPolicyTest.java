package com.coolray.sx11.widget;
public class RefreshPolicyTest {
 public static void main(String[] args){
  for(int minutes:new int[]{120,180,360,720,1440}){
   if(RefreshPolicy.delayMillis(minutes,false)!=minutes*60000L)throw new AssertionError("normal interval");
   if(RefreshPolicy.delayMillis(minutes,true)!=1800000L)throw new AssertionError("retry interval");
  }
  long now=1000000L;
  if(!RefreshPolicy.fresh(now,now)||!RefreshPolicy.fresh(now,now-299999)||RefreshPolicy.fresh(now,now-300000)||RefreshPolicy.fresh(now,now+1)||RefreshPolicy.fresh(now,0))throw new AssertionError("GPS freshness");
  long t=100000000L, hour=3600000L, minute=60000L;
  check(!RefreshPolicy.shouldAttempt(t,t-hour,t-minute,180,false,true,true,false,false),"fresh on reconnect");
  check(RefreshPolicy.shouldAttempt(t,t-3*hour,t-minute,180,true,true,true,false,false),"expired reconnect bypasses failure retry");
  check(!RefreshPolicy.shouldAttempt(t,0,t-minute,180,true,false,true,false,false),"failure waits on stable connection");
  check(RefreshPolicy.shouldAttempt(t,0,t-30*minute,180,true,false,true,false,false),"retry due");
  check(RefreshPolicy.shouldAttempt(t,0,t-minute,180,true,true,true,false,false),"missing forecast on reconnect");
  check(!RefreshPolicy.shouldAttempt(t,0,0,180,false,true,false,true,true),"offline never attempts");
  check(!RefreshPolicy.shouldAttempt(t,t-minute,t-minute,180,false,true,true,false,false),"successful fetch restarts interval");
  check(RefreshPolicy.shouldAttempt(t,t-hour,t-minute,180,false,false,true,true,false),"new city");
  check(RefreshPolicy.shouldAttempt(t,t-4*hour,t-minute,180,true,false,true,false,true),"interrupted stale cycle");
  check(RefreshPolicy.reconnected(false,true)&&!RefreshPolicy.reconnected(true,true)&&!RefreshPolicy.reconnected(true,false),"network transitions");
  for(int minutes:new int[]{120,180,360,720,1440}){
   check(!RefreshPolicy.shouldAttempt(t,t-minutes*minute+1,0,minutes,false,true,true,false,false),"before interval");
   check(RefreshPolicy.shouldAttempt(t,t-minutes*minute,0,minutes,false,false,true,false,false),"at interval");
  }
  System.out.println("Refresh policy tests passed");
 }
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
}

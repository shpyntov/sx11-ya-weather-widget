package com.coolray.sx11.widget;
public class RefreshPolicyTest {
 public static void main(String[] args){
  for(int minutes:new int[]{120,180,360,720,1440}){
   if(RefreshPolicy.delayMillis(minutes,false)!=minutes*60000L)throw new AssertionError("normal interval");
   if(RefreshPolicy.delayMillis(minutes,true)!=1800000L)throw new AssertionError("retry interval");
  }
  long now=1000000L;
  if(!RefreshPolicy.fresh(now,now)||!RefreshPolicy.fresh(now,now-299999)||RefreshPolicy.fresh(now,now-300000)||RefreshPolicy.fresh(now,now+1)||RefreshPolicy.fresh(now,0))throw new AssertionError("GPS freshness");
  System.out.println("Refresh policy tests passed");
 }
}

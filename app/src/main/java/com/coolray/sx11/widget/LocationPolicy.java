package com.coolray.sx11.widget;
final class LocationPolicy {
 static boolean valid(double lat,double lon,long now,long time){
  return !Double.isNaN(lat)&&!Double.isNaN(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&RefreshPolicy.fresh(now,time);
 }
 static boolean prefer(long time,float accuracy,long oldTime,float oldAccuracy){
  if(time-oldTime>30000)return true;
  if(oldTime-time>30000)return false;
  return accuracy<oldAccuracy||(accuracy==oldAccuracy&&time>oldTime);
 }
}

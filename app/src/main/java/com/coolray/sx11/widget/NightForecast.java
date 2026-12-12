package com.coolray.sx11.widget;
import java.util.*;
final class NightForecast {
 static String minimum(long now,String zone,long[] times,double[] temperatures){
  if(zone==null||zone.isEmpty()||times.length!=temperatures.length)return "";
  TimeZone tz=TimeZone.getTimeZone(zone);
  if("GMT".equals(tz.getID())&&!"GMT".equals(zone)&&!"UTC".equals(zone)&&!zone.startsWith("Etc/"))return "";
  Calendar start=Calendar.getInstance(tz);start.setTimeInMillis(now);
  if(start.get(Calendar.HOUR_OF_DAY)<6)start.add(Calendar.DATE,-1);
  start.set(Calendar.HOUR_OF_DAY,22);start.set(Calendar.MINUTE,0);start.set(Calendar.SECOND,0);start.set(Calendar.MILLISECOND,0);
  Calendar end=(Calendar)start.clone();end.add(Calendar.DATE,1);end.set(Calendar.HOUR_OF_DAY,6);
  double min=Double.POSITIVE_INFINITY;
  for(long hour=start.getTimeInMillis();hour<end.getTimeInMillis();hour+=3600000L){
   boolean found=false;
   for(int i=0;i<times.length;i++)if(times[i]*1000L==hour&&!Double.isNaN(temperatures[i])&&!Double.isInfinite(temperatures[i])){
    min=Math.min(min,temperatures[i]);found=true;break;
   }
   if(!found)return "";
  }
  return Double.isInfinite(min)?"":"Ночью "+Math.round(min)+"°";
 }
}

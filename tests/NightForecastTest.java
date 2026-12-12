package com.coolray.sx11.widget;
import java.util.*;
public class NightForecastTest {
 static long time(int day,int hour,String zone){
  Calendar c=Calendar.getInstance(TimeZone.getTimeZone(zone));c.clear();c.set(2026,Calendar.DECEMBER,day,hour,0,0);return c.getTimeInMillis();
 }
 static void eq(String expected,String actual){if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  String zone="Europe/Moscow";long start=time(12,22,zone);
  long[] times=new long[8];double[] temps={-2,-3,-4,-5,-7,-8,-9,-10};
  for(int i=0;i<8;i++)times[i]=start/1000+i*3600;
  eq("Ночью -10°",NightForecast.minimum(time(12,12,zone),zone,times,temps));
  eq("Ночью -10°",NightForecast.minimum(time(13,2,zone),zone,times,temps));
  eq("",NightForecast.minimum(time(13,6,zone),zone,times,temps));
  eq("",NightForecast.minimum(time(12,12,zone),"Invalid/Zone",times,temps));
  eq("",NightForecast.minimum(time(12,12,zone),zone,Arrays.copyOf(times,7),Arrays.copyOf(temps,7)));
  temps[3]=Double.NaN;eq("",NightForecast.minimum(time(12,12,zone),zone,times,temps));
  System.out.println("Night forecast tests passed");
 }
}

package com.coolray.sx11.widget;
public class RefreshPolicyTest {
 public static void main(String[] args){
  for(int minutes:new int[]{120,180,360,720,1440}){
   if(RefreshPolicy.delayMillis(minutes,false)!=minutes*60000L)throw new AssertionError("normal interval");
   if(RefreshPolicy.delayMillis(minutes,true)!=1800000L)throw new AssertionError("retry interval");
  }
  System.out.println("Refresh policy tests passed");
 }
}

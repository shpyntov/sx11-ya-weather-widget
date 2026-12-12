package com.coolray.sx11.widget;
public class LocationPolicyTest {
 public static void main(String[] args){
  long now=1000000L;
  if(!LocationPolicy.valid(55,34,now,now-1000))throw new AssertionError("fresh");
  if(LocationPolicy.valid(55,34,now,now-300000))throw new AssertionError("stale");
  if(LocationPolicy.valid(91,34,now,now)||LocationPolicy.valid(55,181,now,now)||LocationPolicy.valid(Double.NaN,34,now,now)||LocationPolicy.valid(55,34,now,now+1))throw new AssertionError("invalid");
  if(!LocationPolicy.prefer(now,10,now-1000,100))throw new AssertionError("accuracy");
  if(LocationPolicy.prefer(now,100,now-1000,10))throw new AssertionError("inferior accuracy");
  if(!LocationPolicy.prefer(now,100,now-31000,10))throw new AssertionError("freshness priority");
  System.out.println("Location policy tests passed");
 }
}

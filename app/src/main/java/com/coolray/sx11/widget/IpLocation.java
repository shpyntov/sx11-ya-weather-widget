package com.coolray.sx11.widget;
import android.location.Location;
import org.json.JSONObject;
import java.io.IOException;
final class IpLocation {
 static Location parse(JSONObject j)throws Exception{
  double lat=j.getDouble("latitude"),lon=j.getDouble("longitude");
  if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180||(lat==0&&lon==0))throw new IOException("Некорректные координаты IP");
  if(j.optString("city","").trim().isEmpty())throw new IOException("GeoJS: город не определён");
  Location l=new Location("ip-geojs");l.setLatitude(lat);l.setLongitude(lon);l.setTime(System.currentTimeMillis());return l;
 }
 static Location locate()throws Exception{return parse(WeatherHttp.get("https://get.geojs.io/v1/ip/geo.json"));}
}

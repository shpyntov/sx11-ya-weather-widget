package com.coolray.sx11.widget;
import android.content.Context;
import org.json.JSONArray;
final class WeatherSnapshot {
    static void save(Context c,String[] values){
        JSONArray a=new JSONArray();for(String v:values)a.put(v);
        c.getSharedPreferences("weather_snapshot",0).edit().putString("data",a.toString()).commit();
    }
    static String[] load(Context c){
        try{JSONArray a=new JSONArray(c.getSharedPreferences("weather_snapshot",0).getString("data",""));String[] v=new String[5];for(int i=0;i<5;i++)v[i]=a.getString(i);return v;}catch(Exception e){return null;}
    }
}

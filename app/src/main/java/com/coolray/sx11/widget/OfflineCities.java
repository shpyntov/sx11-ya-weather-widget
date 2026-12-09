package com.coolray.sx11.widget;

import android.content.Context;
import android.location.Location;

/** Small bundled seed dataset, approximate city centres, not administrative boundaries. */
final class OfflineCities {
    private static final String[] NAMES={"Вязьма","Смоленск","Сафоново","Гагарин","Дорогобуж","Ярцево","Рославль","Десногорск","Сычёвка","Угра","Тёмкино","Холм-Жирковский","Москва","Можайск","Ржев","Тверь","Калуга","Обнинск","Брянск","Псков","Великие Луки","Санкт-Петербург","Великий Новгород","Орёл","Тула","Рязань","Владимир","Ярославль","Кострома","Иваново","Нижний Новгород","Воронеж","Курск","Белгород","Минск","Витебск","Орша","Могилёв"};
    private static final double[][] POINTS={{55.21,34.30},{54.78,32.04},{55.11,33.24},{55.55,35.00},{54.92,33.30},{55.06,32.69},{53.95,32.86},{54.15,33.29},{55.83,34.28},{54.78,34.33},{55.11,35.00},{55.51,33.47},{55.75,37.62},{55.50,36.03},{56.26,34.33},{56.86,35.91},{54.51,36.26},{55.10,36.61},{53.25,34.37},{57.82,28.33},{56.34,30.55},{59.93,30.31},{58.52,31.27},{52.97,36.07},{54.19,37.62},{54.63,39.74},{56.13,40.41},{57.63,39.87},{57.77,40.93},{57.00,40.97},{56.33,44.00},{51.67,39.20},{51.73,36.19},{50.60,36.59},{53.90,27.56},{55.19,30.20},{54.51,30.43},{53.90,30.34}};
    static String nearest(Context c,double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)||Math.abs(lat)>90||Math.abs(lon)>180)return "";
        float best=25000;String name="";float[] d=new float[1];
        for(int i=0;i<NAMES.length;i++){
            Location.distanceBetween(lat,lon,POINTS[i][0],POINTS[i][1],d);
            if(d[0]<=best){best=d[0];name=NAMES[i];}
        }
        return name;
    }
}

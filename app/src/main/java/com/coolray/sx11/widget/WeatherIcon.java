package com.coolray.sx11.widget;
import android.graphics.*;

final class WeatherIcon {
    static String open(int code, boolean day) {
        switch(code) {
            case 0: return day?"sun":"moon";
            case 1: case 2: return day?"partly":"partly-night";
            case 3: return "cloud";
            case 45: case 48: return "fog";
            case 51: case 53: case 55: case 56: case 57: case 61: case 63: case 65: case 66: case 67: case 80: case 81: case 82: return "rain";
            case 71: case 73: case 75: case 77: case 85: case 86: return "snow";
            case 95: case 96: case 99: return "storm";
            default: return "";
        }
    }
    static String yandex(String condition, boolean day) {
        if(condition.equals("clear"))return day?"sun":"moon";
        if(condition.equals("partly-cloudy")||condition.equals("cloudy"))return day?"partly":"partly-night";
        if(condition.equals("overcast"))return "cloud";
        if(condition.contains("thunderstorm"))return "storm";
        if(condition.contains("snow")||condition.equals("hail"))return "snow";
        if(condition.contains("rain")||condition.contains("drizzle")||condition.contains("showers"))return "rain";
        if(condition.contains("fog"))return "fog";
        return "";
    }
    private static final java.util.Map<String,Bitmap> icons=new java.util.HashMap<>();
    static synchronized Bitmap create(String kind){Bitmap b=icons.get(kind);if(b==null){b=draw(kind);icons.put(kind,b);}return b;}
    private static Bitmap draw(String kind) {
        Bitmap b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        if(kind.equals("unavailable")){
            p.setColor(0xff8595a5); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4); p.setStrokeJoin(Paint.Join.ROUND);
            Path cloud=new Path(); cloud.moveTo(25,70); cloud.cubicTo(5,70,5,43,24,41); cloud.cubicTo(21,13,65,10,69,39); cloud.cubicTo(92,35,98,70,75,70); cloud.close(); c.drawPath(cloud,p);
            p.setStyle(Paint.Style.FILL); for(int x=36;x<=60;x+=12)c.drawCircle(x,53,2.5f,p); return b;
        }
        if(kind.isEmpty())return b;
        boolean partial=kind.startsWith("partly"), night=kind.equals("moon")||kind.equals("partly-night");
        if(kind.equals("sun")||night||partial){
            float x=partial?30:48,y=partial?30:48,r=partial?15:23;
            p.setColor(night?0xffd5e4fa:0xffffcf55);
            if(night){
                Path moon=new Path(); moon.moveTo(x+r*.35f,y-r); moon.cubicTo(x-r*1.6f,y-r*.8f,x-r*1.5f,y+r*1.3f,x+r*.55f,y+r*.85f); moon.cubicTo(x-r*.35f,y+r*.2f,x-r*.35f,y-r*.4f,x+r*.35f,y-r); moon.close();c.drawPath(moon,p);
            }else{
                c.drawCircle(x,y,r,p);p.setStrokeWidth(4);p.setStrokeCap(Paint.Cap.ROUND);
                for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(x+(float)Math.cos(a)*(r+5),y+(float)Math.sin(a)*(r+5),x+(float)Math.cos(a)*(r+12),y+(float)Math.sin(a)*(r+12),p);}
            }
            if(!partial)return b;
        }
        float dy=partial?12:0;
        p.setColor(kind.equals("storm")?0xff8493a8:0xffd2dce8);
        c.drawCircle(30,43+dy,17,p);c.drawCircle(51,33+dy,23,p);c.drawCircle(72,46+dy,15,p);
        c.drawRoundRect(new RectF(13,43+dy,87,64+dy),12,12,p);
        p.setStrokeWidth(4);p.setStrokeCap(Paint.Cap.ROUND);
        if(kind.equals("rain")){p.setColor(0xff70bfff);for(int i=0;i<3;i++)c.drawLine(31+i*19,71,24+i*19,86,p);}
        if(kind.equals("snow")){p.setColor(0xffeef7ff);for(int i=0;i<3;i++){float x=27+i*21;for(int a=0;a<3;a++){double t=a*Math.PI/3;float dx=(float)Math.cos(t)*6,dy2=(float)Math.sin(t)*6;c.drawLine(x-dx,79-dy2,x+dx,79+dy2,p);}}}
        if(kind.equals("fog")){p.setColor(0xffa9bacb);c.drawLine(18,73,78,73,p);c.drawLine(27,83,69,83,p);}
        if(kind.equals("storm")){p.setColor(0xffffcf55);Path bolt=new Path();bolt.moveTo(49,62);bolt.lineTo(37,78);bolt.lineTo(49,78);bolt.lineTo(43,94);bolt.lineTo(64,72);bolt.lineTo(51,72);bolt.close();c.drawPath(bolt,p);}
        return b;
    }
}

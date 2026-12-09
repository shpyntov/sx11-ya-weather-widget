package com.coolray.sx11.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;

final class GlassHighlight {
    static final int DEFAULT_COLOR = 0x181818;
    static final int DEFAULT_OPACITY = 75;
    static final int DEFAULT_SHINE = 25;
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("appearance", Context.MODE_PRIVATE);
    }
    private static Bitmap cached;
    private static String cachedKey;
    static synchronized Bitmap create(Context c) {
        SharedPreferences p = prefs(c);
        String key=p.getAll().toString();
        if(cached!=null&&key.equals(cachedKey))return cached;
        cachedKey=key;
        return cached=create(p.getInt("color", DEFAULT_COLOR), p.getInt("opacity", DEFAULT_OPACITY),
                p.getInt("shine", DEFAULT_SHINE), p.getBoolean("frame",false), p.getInt("frame_brightness",35), p.getInt("frame_width",2), p.getInt("frame_corner",12));
    }
    static Bitmap create(int color, int opacity, int shine, boolean frame, int brightness, int width, int corner) {
        Bitmap b = Bitmap.createBitmap(640, 174, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(b);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor((Math.round(opacity * 2.55f) << 24) | (color & 0xffffff));
        canvas.drawRect(0, 0, 640, 174, paint);
        paint.setShader(new LinearGradient(0, 0, 0, 174,
                (Math.round(shine * 2.55f) << 24) | 0x999999,
                0x00999999, Shader.TileMode.CLAMP));
        Path reflection = new Path();
        reflection.moveTo(0, 0);
        reflection.lineTo(350, 0);
        reflection.lineTo(205, 174);
        reflection.lineTo(0, 174);
        reflection.close();
        canvas.drawPath(reflection, paint);
        if (frame && brightness > 0) {
            paint.setShader(null);
            float w = Math.max(1,Math.min(8,width))*174f/130f;
            float cut = Math.max(0,Math.min(24,corner))*174f/130f;
            Path rim = new Path();
            rim.moveTo(cut+w,w); rim.lineTo(640-cut-w,w);
            rim.lineTo(640-w,cut+w); rim.lineTo(640-w,174-cut-w);
            rim.lineTo(640-cut-w,174-w); rim.lineTo(cut+w,174-w);
            rim.lineTo(w,174-cut-w); rim.lineTo(w,cut+w); rim.close();
            int alpha=Math.round(Math.max(0,Math.min(100,brightness))*2.55f);
            paint.setShader(new LinearGradient(0,0,640,174,
                new int[]{(alpha<<24)|0xeeeeee,(alpha<<24)|0x555555,(alpha<<24)|0xbbbbbb},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(w);
            paint.setStrokeJoin(Paint.Join.BEVEL);
            canvas.drawPath(rim,paint);
        }
        return b;
    }
}

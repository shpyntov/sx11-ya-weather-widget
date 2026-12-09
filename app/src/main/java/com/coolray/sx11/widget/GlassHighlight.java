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
    static Bitmap create(Context c) {
        SharedPreferences p = prefs(c);
        return create(p.getInt("color", DEFAULT_COLOR), p.getInt("opacity", DEFAULT_OPACITY),
                p.getInt("shine", DEFAULT_SHINE));
    }
    static Bitmap create(int color, int opacity, int shine) {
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
        return b;
    }
}

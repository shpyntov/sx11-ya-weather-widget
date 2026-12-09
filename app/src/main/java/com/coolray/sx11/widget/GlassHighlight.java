package com.coolray.sx11.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Single static graphite glass texture, without borders or animation. */
final class GlassHighlight {
    private GlassHighlight() {}
    static Bitmap create() {
        Bitmap bitmap = Bitmap.createBitmap(640, 174, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 174,
                new int[] {0xE020242D, 0xC0181C25, 0x70191E28},
                new float[] {0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, 640, 174, paint);
        paint.setShader(new LinearGradient(0, 0, 0, 174,
                0x326F7888, 0x046F7888, Shader.TileMode.CLAMP));
        Path reflection = new Path();
        reflection.moveTo(0, 0);
        reflection.lineTo(350, 0);
        reflection.lineTo(205, 174);
        reflection.lineTo(0, 174);
        reflection.close();
        canvas.drawPath(reflection, paint);
        return bitmap;
    }
}

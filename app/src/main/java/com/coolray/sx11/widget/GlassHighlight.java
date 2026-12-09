package com.coolray.sx11.widget;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Static reflection, scaled by ImageView; no animation or background work. */
final class GlassHighlight {
    private GlassHighlight() {}
    static Bitmap create() {
        Bitmap bitmap = Bitmap.createBitmap(640, 174, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, 174,
                0x49FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        Path reflection = new Path();
        reflection.moveTo(3, 3);
        reflection.lineTo(378, 3);
        reflection.lineTo(250, 171);
        reflection.lineTo(3, 171);
        reflection.close();
        canvas.drawPath(reflection, paint);
        paint.setShader(null);
        paint.setColor(0x80FFFFFF);
        paint.setStrokeWidth(1);
        canvas.drawLine(4, 3, 636, 3, paint);
        return bitmap;
    }
}

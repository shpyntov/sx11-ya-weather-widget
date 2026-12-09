package com.coolray.sx11.widget;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.clock_widget);
        ((android.widget.ImageView) findViewById(R.id.glass_highlight)).setImageBitmap(GlassHighlight.create());
        TextView hint = (TextView) findViewById(R.id.weather_status);
        hint.setText(R.string.install_hint);
    }
}

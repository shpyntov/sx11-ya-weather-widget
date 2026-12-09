package com.coolray.sx11.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

/** Часы обновляются самим TextClock внутри лаунчера, без фонового сервиса. */
public class ClockWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.clock_widget);
            views.setImageViewBitmap(R.id.glass_highlight, GlassHighlight.create());
            manager.updateAppWidget(id, views);
        }
    }
}

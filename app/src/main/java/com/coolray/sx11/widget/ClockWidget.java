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
            manager.updateAppWidget(id, new RemoteViews(context.getPackageName(), R.layout.clock_widget));
        }
    }
}

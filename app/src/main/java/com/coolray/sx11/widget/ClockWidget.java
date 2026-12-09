package com.coolray.sx11.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.ComponentName;
import android.widget.RemoteViews;

public class ClockWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        update(context, manager, ids);
    }
    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        update(context, manager, manager.getAppWidgetIds(new ComponentName(context, ClockWidget.class)));
    }
    private static void update(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        android.graphics.Bitmap bitmap = GlassHighlight.create(context);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.clock_widget);
            views.setImageViewBitmap(R.id.glass_highlight, bitmap);
            manager.updateAppWidget(id, views);
        }
    }
}

package com.coolray.sx11.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.ComponentName;
import android.widget.RemoteViews;

public class ClockWidget extends AppWidgetProvider {
    @Override public void onReceive(Context context, android.content.Intent intent) {
        super.onReceive(context,intent);
        if("android.net.conn.CONNECTIVITY_CHANGE".equals(intent.getAction())){
            Weather.observeNetwork(context);
            refresh(context);
            if(AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context,ClockWidget.class)).length>0)RefreshService.schedule(context);
        }
    }
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        update(context, manager, ids);
        RefreshService.schedule(context);
    }
    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        update(context, manager, manager.getAppWidgetIds(new ComponentName(context, ClockWidget.class)));
    }
    private static void update(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        android.graphics.Bitmap bitmap = GlassHighlight.create(context);
        String[] weather=Weather.display(context);
        android.graphics.Bitmap icon=WeatherIcon.create(weather[4]);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.clock_widget);
            views.setImageViewBitmap(R.id.glass_highlight, bitmap);
            views.setViewVisibility(R.id.weather_icon,weather[4].isEmpty()?android.view.View.GONE:android.view.View.VISIBLE);
            views.setImageViewBitmap(R.id.weather_icon,icon);
            views.setTextViewText(R.id.weather_temp,weather[0]);
            views.setTextViewText(R.id.weather_place,weather[1]);
            views.setTextViewText(R.id.weather_status,weather[2]);
            views.setTextViewText(R.id.weather_feels,weather[3]);
            manager.updateAppWidget(id, views);
        }
    }
}

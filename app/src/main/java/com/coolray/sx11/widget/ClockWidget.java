package com.coolray.sx11.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.ComponentName;
import android.widget.RemoteViews;

public class ClockWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        update(context, manager, ids);
        Weather.request(context, false);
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
            android.content.SharedPreferences p = Weather.prefs(context);
            views.setTextViewText(R.id.weather_source,p.getString("source","Open-Meteo.com"));
            String icon=p.getString("icon","");
            views.setViewVisibility(R.id.weather_icon,p.contains("temp")&&!icon.isEmpty()?android.view.View.VISIBLE:android.view.View.GONE);
            views.setImageViewBitmap(R.id.weather_icon,WeatherIcon.create(icon));
            views.setTextViewText(R.id.weather_temp,p.getString("temp","—°"));
            views.setTextViewText(R.id.weather_place,p.getString("place",""));
            views.setTextViewText(R.id.weather_status,p.getString("desc",p.getString("error","Укажите город")));
            views.setTextViewText(R.id.weather_feels,p.getString("feels","")+(p.contains("error")&&p.contains("temp")?" • кеш":""));
            manager.updateAppWidget(id, views);
        }
    }
}

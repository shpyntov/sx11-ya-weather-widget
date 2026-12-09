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
            refresh(context);
            if(AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context,ClockWidget.class)).length>0)Weather.request(context,false);
        }
    }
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
            long age=System.currentTimeMillis()-p.getLong("updated",0);
            boolean valid=p.contains("temp") && age>=0 && age<6*60*60*1000L;
            String icon=valid?p.getString("icon",""):"unavailable";
            views.setViewVisibility(R.id.weather_icon,!icon.isEmpty()?android.view.View.VISIBLE:android.view.View.GONE);
            views.setImageViewBitmap(R.id.weather_icon,WeatherIcon.create(icon));
            views.setTextViewText(R.id.weather_temp,valid?p.getString("temp","—°"):"—°");
            views.setTextViewText(R.id.weather_place,p.getString("place",p.getString("city","")));
            views.setTextViewText(R.id.weather_status,valid?p.getString("desc",""):"");
            views.setTextViewText(R.id.weather_feels,valid?p.getString("feels",""):"");
            manager.updateAppWidget(id, views);
        }
    }
}

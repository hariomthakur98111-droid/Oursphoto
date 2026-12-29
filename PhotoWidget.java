package com.maya.box;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.RemoteViews;
import java.io.File;

public class PhotoWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Bitmap b = BitmapFactory.decodeFile(new File(c.getFilesDir(), "widget.jpg").getPath());
        if (b != null) v.setImageViewBitmap(R.id.photo, b);
        v.setOnClickPendingIntent(R.id.photo, PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        m.updateAppWidget(ids, v);
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, PhotoWidget.class));
        if (ids.length > 0) new PhotoWidget().onUpdate(c, m, ids);
    }
}

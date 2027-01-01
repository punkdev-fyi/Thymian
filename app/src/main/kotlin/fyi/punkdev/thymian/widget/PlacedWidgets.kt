package fyi.punkdev.thymian.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

/** The Thymian widgets on the home screen now. With none, nothing may refresh (specification 8.4). */
object PlacedWidgets {
    fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, ThymianWidgetProvider::class.java))

    fun isAnyPlaced(context: Context): Boolean = ids(context).isNotEmpty()
}

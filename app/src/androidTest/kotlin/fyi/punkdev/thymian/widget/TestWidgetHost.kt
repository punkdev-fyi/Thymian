package fyi.punkdev.thymian.widget

import android.Manifest
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry

/**
 * Places and removes real Thymian widgets as a home screen would, so tests see
 * the system's own callbacks. Shared by every test that needs a placed widget.
 */
class TestWidgetHost(
    private val context: Context,
) {
    private val widgetProvider = ComponentName(context, ThymianWidgetProvider::class.java)
    private val appWidgetManager = AppWidgetManager.getInstance(context)
    private val appWidgetHost = AppWidgetHost(context, HOST_ID)

    fun placedWidgetCount(): Int = appWidgetManager.getAppWidgetIds(widgetProvider).size

    fun place(): Int {
        val appWidgetId = appWidgetHost.allocateAppWidgetId()
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        uiAutomation.adoptShellPermissionIdentity(Manifest.permission.BIND_APPWIDGET)
        try {
            check(appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, widgetProvider)) { "the widget could not be placed" }
        } finally {
            uiAutomation.dropShellPermissionIdentity()
        }
        return appWidgetId
    }

    fun remove(appWidgetId: Int) = appWidgetHost.deleteAppWidgetId(appWidgetId)

    fun removeAll() = appWidgetHost.deleteHost()

    private companion object {
        const val HOST_ID = 7_411
    }
}

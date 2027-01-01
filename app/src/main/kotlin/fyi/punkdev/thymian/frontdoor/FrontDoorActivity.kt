package fyi.punkdev.thymian.frontdoor

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.widget.TextView
import fyi.punkdev.thymian.R
import fyi.punkdev.thymian.domain.frontdoor.FrontDoorDestination
import fyi.punkdev.thymian.settings.WidgetSettingsActivity
import fyi.punkdev.thymian.widget.PlacedWidgets
import fyi.punkdev.thymian.widget.ThymianWidgetProvider

/**
 * The home screen icon. HyperOS hides the widgets of an app that has never been
 * opened, and a widget only app had no way to be opened, so this gives it one.
 * With a widget placed it opens that widget's settings; with none it explains
 * how to add one and, where the launcher allows, adds it directly.
 */
class FrontDoorActivity : Activity() {
    private lateinit var appWidgetManager: AppWidgetManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetManager = AppWidgetManager.getInstance(this)

        when (val destination = FrontDoorDestination.choose(placedWidgetIds())) {
            is FrontDoorDestination.WidgetSettings -> openAndFinish(destination)
            FrontDoorDestination.AddWidget -> showAddWidget()
        }
    }

    override fun onResume() {
        super.onResume()
        // This screen only shows while no widget is placed, so any widget found on return is new, whether it
        // came from the button's dialog or was added by hand before the icon was tapped again (specification 8.6).
        FrontDoorDestination.newlyPlacedWidget(placedBefore = emptyList(), placedNow = placedWidgetIds())?.let { newWidgetId ->
            Log.i(LOG_TAG, "event=front_door_widget_added")
            openAndFinish(FrontDoorDestination.WidgetSettings(newWidgetId))
        }
    }

    private fun placedWidgetIds(): List<Int> = PlacedWidgets.ids(this).toList()

    private fun openAndFinish(destination: FrontDoorDestination) {
        Log.i(LOG_TAG, "event=front_door_opened destination=settings")
        startActivity(intentFor(this, destination))
        finish()
    }

    private fun showAddWidget() {
        Log.i(LOG_TAG, "event=front_door_opened destination=add_widget")
        setContentView(R.layout.activity_front_door)
        keepClearOfSystemBars(findViewById(R.id.front_door_scroll))
        val addWidgetButton = findViewById<View>(R.id.front_door_add_widget)
        val canAddFromHere = appWidgetManager.isRequestPinAppWidgetSupported
        findViewById<TextView>(R.id.front_door_explanation).setText(explanationFor(canAddFromHere))
        if (canAddFromHere) {
            addWidgetButton.setOnClickListener {
                val requestAccepted =
                    appWidgetManager.requestPinAppWidget(
                        ComponentName(this, ThymianWidgetProvider::class.java),
                        null,
                        null,
                    )
                Log.i(LOG_TAG, "event=front_door_add_requested accepted=$requestAccepted")
            }
        } else {
            // Some launchers cannot add a widget for an app; the explanation still says how to do it by hand.
            addWidgetButton.visibility = View.GONE
        }
    }

    private fun keepClearOfSystemBars(scrollingContent: View) {
        scrollingContent.setOnApplyWindowInsetsListener { insetView, windowInsets ->
            val barInsets = windowInsets.getInsets(WindowInsets.Type.systemBars())
            insetView.setPadding(barInsets.left, barInsets.top, barInsets.right, barInsets.bottom)
            windowInsets
        }
    }

    companion object {
        private const val LOG_TAG = "Thymian"

        /** The add screen's text, which mentions the button only where the home screen app supports it (specification 8.12). */
        fun explanationFor(canAddFromHere: Boolean): Int =
            if (canAddFromHere) R.string.front_door_explanation else R.string.front_door_explanation_by_hand

        /** The screen [destination] leads to, started within the front door's own task. */
        fun intentFor(
            context: Context,
            destination: FrontDoorDestination,
        ): Intent =
            when (destination) {
                is FrontDoorDestination.WidgetSettings -> {
                    Intent(context, WidgetSettingsActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, destination.appWidgetId)
                }

                FrontDoorDestination.AddWidget -> {
                    Intent(context, FrontDoorActivity::class.java)
                }
            }
    }
}

package fyi.punkdev.thymian.weather

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import fyi.punkdev.thymian.composition.CompositionRoot
import fyi.punkdev.thymian.domain.RefreshPolicy
import fyi.punkdev.thymian.domain.diagnostics.DiagnosticEvent
import fyi.punkdev.thymian.domain.weather.AutomaticRefreshCause
import fyi.punkdev.thymian.domain.weather.RefreshOutcome
import fyi.punkdev.thymian.domain.weather.RefreshRetryPolicy
import fyi.punkdev.thymian.domain.weather.RefreshTrigger
import fyi.punkdev.thymian.widget.PlacedWidgets
import fyi.punkdev.thymian.widget.WidgetUpdater
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Runs one weather refresh off the main thread, records the outcome in the
 * diagnostics history and re-renders every widget, unless the refresh throttle
 * refuses it. Scheduled every 30 minutes (CWD7) from the settings screen and
 * after a reboot or update, never from widget callbacks (deviation D10).
 */
class WeatherRefreshWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : Worker(appContext, workerParameters) {
    // One at a time: the schedule and a requested refresh are separate work, and the one that started first
    // could otherwise finish last and put an old place's weather over the new one's.
    override fun doWork(): Result = synchronized(refreshLock) { refresh() }

    private fun refresh(): Result {
        if (!PlacedWidgets.isAnyPlaced(applicationContext)) {
            Log.i(LOG_TAG, "event=weather_refresh outcome=skipped reason=no_widget_placed")
            return Result.success()
        }
        val trigger =
            RefreshTrigger.entries.firstOrNull { entry -> entry.name == inputData.getString(TRIGGER_KEY) } ?: RefreshTrigger.AUTOMATIC
        val history = CompositionRoot.diagnosticsHistory(applicationContext)
        if (trigger == RefreshTrigger.AUTOMATIC) {
            // Before the throttle, so a throttled run still counts as the schedule having run.
            CompositionRoot
                .backgroundWatch(applicationContext)
                .periodicRunStarted(Instant.now(), CompositionRoot.backgroundObservations(applicationContext))
        }
        val throttle = CompositionRoot.refreshThrottle(applicationContext)
        val requestedAtMillis = inputData.getLong(REQUESTED_AT_KEY, NOT_REQUESTED)
        if (requestedAtMillis != NOT_REQUESTED && throttle.isAnswered(Instant.ofEpochMilli(requestedAtMillis))) {
            Log.i(LOG_TAG, "event=weather_refresh outcome=already_answered trigger=$trigger")
            return Result.success()
        }
        if (!throttle.tryStart(trigger)) {
            // A request queued by an older version names no cause.
            val cause = AutomaticRefreshCause.entries.firstOrNull { entry -> entry.name == inputData.getString(CAUSE_KEY) }
            val askedBy = "trigger=${cause ?: trigger}"
            Log.i(LOG_TAG, "event=weather_refresh outcome=throttled $askedBy")
            history.recordEvent(DiagnosticEvent(Instant.now(), "throttled", askedBy))
            return Result.success()
        }
        val outcome = CompositionRoot.refreshWeather(applicationContext).refresh(CompositionRoot.locationPreference(applicationContext))
        Log.i(LOG_TAG, "event=weather_refresh trigger=$trigger ${describe(outcome)}")
        history.record(Instant.now(), outcome)
        WidgetUpdater.renderAll(applicationContext, reason = "weather_refresh")
        // Only the schedule retries: a one off refresh waiting to retry would hold its place in the queue,
        // and a touch on the weather would then be dropped until it ran.
        if (inputData.getBoolean(RETRIES_KEY, false) && RefreshRetryPolicy.shouldRetry(outcome, retriesSoFar = runAttemptCount)) {
            Log.i(LOG_TAG, "event=weather_refresh_retry_scheduled minutes=${RefreshRetryPolicy.RETRY_DELAY.toMinutes()}")
            return Result.retry()
        }
        return Result.success()
    }

    private fun describe(outcome: RefreshOutcome): String =
        when (outcome) {
            is RefreshOutcome.Refreshed -> {
                "outcome=refreshed location_source=${outcome.snapshot.locationSource} " +
                    "condition=${outcome.snapshot.currentWeather.condition} place_named=${outcome.snapshot.placeName != null}"
            }

            is RefreshOutcome.LocationUnavailable -> {
                "outcome=location_unavailable reason=${outcome.reason}"
            }

            is RefreshOutcome.WeatherUnavailable -> {
                "outcome=weather_unavailable failure=${outcome.failure} location_source=${outcome.locationSource}"
            }
        }

    companion object {
        private const val LOG_TAG = "Thymian"
        internal const val REFRESH_NOW_WORK_NAME = "weather_refresh_now"
        internal const val PERIODIC_WORK_NAME = "weather_refresh_periodic"
        private const val TRIGGER_KEY = "trigger"
        private const val CAUSE_KEY = "cause"
        private const val RETRIES_KEY = "retries"
        private const val REQUESTED_AT_KEY = "requested_at_epoch_millis"
        private const val NOT_REQUESTED = -1L
        private val refreshLock = Any()

        /**
         * Schedules the 30 minute refresh (CWD7) with no network constraint: offline, the
         * attempt fails fast, is recorded and re-renders, so the stale symbol and diagnostics
         * stay truthful (CWD39, deviation D11). `UPDATE` brings an existing schedule in line
         * with this request without shifting its timing. `KEEP` was used until 24 November 2026,
         * and it left the Pixel's schedule holding the network requirement D11 had removed.
         */
        fun ensurePeriodic(context: Context) {
            val request =
                PeriodicWorkRequest
                    .Builder(WeatherRefreshWorker::class.java, RefreshPolicy.REFRESH_INTERVAL.toMinutes(), TimeUnit.MINUTES)
                    .setInputData(
                        Data
                            .Builder()
                            .putString(TRIGGER_KEY, RefreshTrigger.AUTOMATIC.name)
                            .putString(CAUSE_KEY, AutomaticRefreshCause.SCHEDULE.name)
                            .putBoolean(RETRIES_KEY, true)
                            .build(),
                    ).setBackoffCriteria(BackoffPolicy.LINEAR, RefreshRetryPolicy.RETRY_DELAY.toMinutes(), TimeUnit.MINUTES)
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        /** Stops the schedule and any refresh waiting to run, once no widget is left (specification 8.4). */
        fun cancelAll(context: Context) {
            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            workManager.cancelUniqueWork(REFRESH_NOW_WORK_NAME)
        }

        /** When the periodic refresh next runs, or null when it is not scheduled. Blocking. */
        fun nextPeriodicRefresh(context: Context): Instant? =
            WorkManager
                .getInstance(context)
                .getWorkInfosForUniqueWork(PERIODIC_WORK_NAME)
                .get()
                .firstOrNull { workInfo -> !workInfo.state.isFinished }
                ?.nextScheduleTimeMillis
                ?.takeIf { millis -> millis in 1 until Long.MAX_VALUE }
                ?.let { millis -> Instant.ofEpochMilli(millis) }

        /**
         * Queues one refresh. One the user asked for waits behind any already queued or running,
         * which may have started with the old settings (specification 8.5); by its turn a later
         * one may have answered it. An automatic one is dropped when another is there already.
         */
        fun refreshNow(
            context: Context,
            trigger: RefreshTrigger,
            cause: AutomaticRefreshCause? = null,
        ) {
            val isRequested = trigger == RefreshTrigger.USER_REQUESTED
            val request =
                OneTimeWorkRequest
                    .Builder(WeatherRefreshWorker::class.java)
                    .setInputData(
                        Data
                            .Builder()
                            .putString(TRIGGER_KEY, trigger.name)
                            .putString(CAUSE_KEY, cause?.name)
                            .putLong(REQUESTED_AT_KEY, if (isRequested) System.currentTimeMillis() else NOT_REQUESTED)
                            .build(),
                    ).build()
            val whenAnotherIsQueued = if (isRequested) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP
            WorkManager.getInstance(context).enqueueUniqueWork(REFRESH_NOW_WORK_NAME, whenAnotherIsQueued, request)
        }
    }
}

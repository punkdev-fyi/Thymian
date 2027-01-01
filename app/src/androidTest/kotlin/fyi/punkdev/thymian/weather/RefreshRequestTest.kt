package fyi.punkdev.thymian.weather

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import fyi.punkdev.thymian.domain.weather.RefreshTrigger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** A tap or a save is never dropped because another refresh is waiting or running (specification 8.5). */
@RunWith(AndroidJUnit4::class)
class RefreshRequestTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val workManager = WorkManager.getInstance(context)

    @Before
    fun queueAnEarlierRefresh() {
        val earlierRefresh = OneTimeWorkRequest.Builder(WeatherRefreshWorker::class.java).setInitialDelay(1, TimeUnit.HOURS).build()
        workManager
            .enqueueUniqueWork(WeatherRefreshWorker.REFRESH_NOW_WORK_NAME, ExistingWorkPolicy.REPLACE, earlierRefresh)
            .result
            .get()
    }

    @After
    fun clearTheQueue() {
        workManager.cancelUniqueWork(WeatherRefreshWorker.REFRESH_NOW_WORK_NAME).result.get()
    }

    private fun waitingRefreshes(): Int =
        workManager
            .getWorkInfosForUniqueWork(WeatherRefreshWorker.REFRESH_NOW_WORK_NAME)
            .get()
            .count { workInfo -> !workInfo.state.isFinished }

    @Test
    fun `a refresh that was asked for waits its turn behind another`() {
        WeatherRefreshWorker.refreshNow(context, RefreshTrigger.USER_REQUESTED)

        assertEquals(2, waitingRefreshes())
    }

    @Test
    fun `an automatic refresh does not pile up behind another`() {
        WeatherRefreshWorker.refreshNow(context, RefreshTrigger.AUTOMATIC)

        assertEquals(1, waitingRefreshes())
    }
}

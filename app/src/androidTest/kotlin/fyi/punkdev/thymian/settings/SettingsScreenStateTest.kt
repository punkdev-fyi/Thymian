package fyi.punkdev.thymian.settings

import android.content.Context
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.RadioGroup
import android.widget.SeekBar
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import fyi.punkdev.thymian.R
import fyi.punkdev.thymian.composition.CompositionRoot
import fyi.punkdev.thymian.domain.location.LocationMode
import fyi.punkdev.thymian.domain.settings.SettingDeclarations
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** The settings screen keeps unsaved choices when it is rebuilt, and its preview is only a picture (specification 8.10, 8.11). */
@RunWith(AndroidJUnit4::class)
class SettingsScreenStateTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val testWidgetId = 987_655
    private val openSettings =
        Intent(context, WidgetSettingsActivity::class.java)
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, testWidgetId)

    @After
    fun removeTestSettings() {
        CompositionRoot.widgetSettingsStore(context).delete(testWidgetId)
    }

    private fun WidgetSettingsActivity.opacitySlider(): SeekBar =
        findViewById<View>(R.id.settings_controls)
            .findViewWithTag<ViewGroup>(SettingDeclarations.BACKGROUND_OPACITY_PERCENT.key)
            .getChildAt(1) as SeekBar

    private fun descendantsOf(view: View): List<View> =
        listOf(view) +
            if (view is ViewGroup) (0 until view.childCount).flatMap { index -> descendantsOf(view.getChildAt(index)) } else emptyList()

    private fun WidgetSettingsActivity.locationModes(): RadioGroup =
        descendantsOf(findViewById(R.id.settings_location)).filterIsInstance<RadioGroup>().single()

    @Test
    fun `rotating the phone keeps unsaved choices and saves nothing`() {
        val storedBefore = CompositionRoot.locationPreference(context)
        ActivityScenario.launch<WidgetSettingsActivity>(openSettings).use { scenario ->
            var chosenIndex = -1
            scenario.onActivity { activity ->
                activity.opacitySlider().progress = 30
                val modes = activity.locationModes()
                // Whichever of the two is not stored now, so the change is unsaved on any phone.
                chosenIndex = if (storedBefore.mode == LocationMode.AUTOMATIC) 1 else 0
                modes.check(modes.getChildAt(chosenIndex).id)
            }

            scenario.recreate()

            scenario.onActivity { activity ->
                assertEquals(30, activity.opacitySlider().progress)
                val modes = activity.locationModes()
                assertEquals(modes.getChildAt(chosenIndex).id, modes.checkedRadioButtonId)
            }
        }
        assertEquals(
            SettingDeclarations.BACKGROUND_OPACITY_PERCENT.defaultValue,
            CompositionRoot.widgetSettingsStore(context).load(testWidgetId)[SettingDeclarations.BACKGROUND_OPACITY_PERCENT],
        )
        assertEquals(storedBefore, CompositionRoot.locationPreference(context))
    }

    @Test
    fun `touching the preview does nothing`() {
        ActivityScenario.launch<WidgetSettingsActivity>(openSettings).use { scenario ->
            scenario.onActivity { activity ->
                val touchable = descendantsOf(activity.findViewById(R.id.settings_preview)).filter { view -> view.hasOnClickListeners() }

                assertFalse("touchable views in the preview: ${touchable.size}", touchable.isNotEmpty())
            }
        }
    }
}

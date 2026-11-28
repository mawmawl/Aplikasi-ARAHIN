package com.example.arahin

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.arahin.design.MAP_TEST_TAG
import com.example.arahin.design.MapViewState
import com.example.arahin.design.OsmMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The two-finger zoom, driven as a real gesture.
 *
 * `adb shell input` only knows one pointer, so a pinch cannot be checked from a shell script; this
 * test injects two pointers into the actual composable and asserts the map's own view state moved.
 *
 * The precise focal-point property ("whatever is under the fingers stays under them") is asserted
 * exactly in `MapMathTest`: a synthetic gesture feeds one pointer per frame, which moves the centroid,
 * and recentring around a moving centroid is the correct behaviour — so asserting "the centre did not
 * move" here would test the wrong thing.
 */
@RunWith(AndroidJUnit4::class)
class OsmMapPinchTest {

    @get:Rule
    val rule = createComposeRule()

    private val startLat = -7.4249
    private val startLng = 109.2396

    private fun map(view: MapViewState) {
        rule.setContent {
            OsmMap(
                modifier = Modifier.size(360.dp, 640.dp).testTag(MAP_TEST_TAG),
                view = view,
                markers = emptyList(),
            )
        }
    }

    @Test
    fun two_fingers_apart_zoom_in() {
        val view = MapViewState(startLat, startLng, 14f)
        map(view)
        rule.onNodeWithTag(MAP_TEST_TAG).performTouchInput {
            val cx = centerX
            val cy = centerY
            down(0, Offset(cx - 40f, cy))
            down(1, Offset(cx + 40f, cy))
            // Fingers move apart: 80 px → 320 px, a four-times zoom.
            moveTo(0, Offset(cx - 160f, cy))
            moveTo(1, Offset(cx + 160f, cy))
            up(0)
            up(1)
        }
        rule.waitForIdle()
        assertTrue("zoom must increase, was ${view.zoom}", view.zoom > 14.5f)
    }

    @Test
    fun two_fingers_together_zoom_out() {
        val view = MapViewState(startLat, startLng, 14f)
        map(view)
        rule.onNodeWithTag(MAP_TEST_TAG).performTouchInput {
            val cx = centerX
            val cy = centerY
            down(0, Offset(cx - 160f, cy))
            down(1, Offset(cx + 160f, cy))
            moveTo(0, Offset(cx - 40f, cy))
            moveTo(1, Offset(cx + 40f, cy))
            up(0)
            up(1)
        }
        rule.waitForIdle()
        assertTrue("zoom must decrease, was ${view.zoom}", view.zoom < 13.5f)
    }

    @Test
    fun one_finger_still_pans() {
        val view = MapViewState(startLat, startLng, 15f)
        map(view)
        rule.onNodeWithTag(MAP_TEST_TAG).performTouchInput {
            down(0, Offset(centerX, centerY))
            moveTo(0, Offset(centerX - 200f, centerY))
            up(0)
        }
        rule.waitForIdle()
        // Dragging the map left shows what was to the east: the centre moves east.
        assertTrue("centre lng must move east, was ${view.lng}", view.lng > startLng + 0.0005)
        assertEquals("zoom must not change while panning", 15f, view.zoom, 0.01f)
    }
}
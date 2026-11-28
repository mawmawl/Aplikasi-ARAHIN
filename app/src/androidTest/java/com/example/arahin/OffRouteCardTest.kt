package com.example.arahin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.WarmForestPalette
import com.example.arahin.screens.OFF_ROUTE_TEST_TAG
import com.example.arahin.screens.OffRouteCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The off-route card, rendered on a device: when the rider leaves the drawn line the screen has to say so
 * and offer a recalculation, instead of announcing a turn kilometres away.
 *
 * The exact wording of the distance belongs to `DirectionsTest` (the formatter); this test proves the card
 * reaches the screen and that its button really recalculates.
 */
class OffRouteCardTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showCard(metres: Double, onRecalculate: () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalPalette provides WarmForestPalette) {
                // A real screen gives the card a parent with size; without one the glass surface has no
                // bounds to draw in.
                Box(Modifier.fillMaxSize().background(Color(0xFFEDEFE9))) {
                    OffRouteCard(
                        metresAway = metres,
                        onRecalculate = onRecalculate,
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(16.dp),
                    )
                }
            }
        }
    }

    @Test
    fun off_route_card_is_shown_and_recalculates_on_tap() {
        var recalculated = 0
        showCard(1320.0) { recalculated++ }
        compose.onNodeWithTag(OFF_ROUTE_TEST_TAG).assertIsDisplayed()
        // Unmerged: the card's texts sit under a clickable button, so the merged tree hides them.
        compose.onNodeWithText("Kamu di luar rute", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Hitung ulang", useUnmergedTree = true).assertExists().performClick()
        assertEquals(1, recalculated)
    }

    @Test
    fun a_short_stray_is_named_in_metres() {
        showCard(210.0) {}
        compose.onNodeWithText("210 m", substring = true, useUnmergedTree = true).assertExists()
    }
}
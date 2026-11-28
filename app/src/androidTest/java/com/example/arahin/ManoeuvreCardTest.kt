package com.example.arahin

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.runtime.CompositionLocalProvider
import com.example.arahin.data.RouteStep
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.WarmForestPalette
import com.example.arahin.screens.MANOEUVRE_TEST_TAG
import com.example.arahin.screens.ManoeuvreCard
import org.junit.Rule
import org.junit.Test

/**
 * The turn-by-turn card, rendered on a device. The emulator has no working DNS, so the route itself
 * cannot be fetched here; what this proves is the other half — that a real OSRM manoeuvre reaches the
 * screen as the sentence and distance a rider reads.
 */
class ManoeuvreCardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun left_turn_shows_sentence_road_and_distance() {
        compose.setContent {
            CompositionLocalProvider(LocalPalette provides WarmForestPalette) {
                ManoeuvreCard(
                    step = RouteStep(
                        distanceMeters = 420.0,
                        type = "turn",
                        modifier = "left",
                        roadName = "Jalan Jenderal Sudirman",
                    ),
                    metresLeft = 350.0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        compose.onNodeWithTag(MANOEUVRE_TEST_TAG).assertIsDisplayed()
        compose.onNodeWithText("Belok kiri ke Jalan Jenderal Sudirman").assertIsDisplayed()
        compose.onNodeWithText("dalam 350 m").assertIsDisplayed()
    }

    @Test
    fun arrival_says_arrived_not_a_turn() {
        compose.setContent {
            CompositionLocalProvider(LocalPalette provides WarmForestPalette) {
                ManoeuvreCard(
                    step = RouteStep(0.0, "arrive", "", ""),
                    metresLeft = 15.0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        compose.onNodeWithText("Tiba di tujuan").assertIsDisplayed()
        compose.onNodeWithText("sekarang").assertIsDisplayed()
    }

    @Test
    fun long_stretch_reads_in_kilometres() {
        compose.setContent {
            CompositionLocalProvider(LocalPalette provides WarmForestPalette) {
                ManoeuvreCard(
                    step = RouteStep(2600.0, "turn", "right", "Jalan Raya Baturraden"),
                    metresLeft = 1249.0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        compose.onNodeWithText("Belok kanan ke Jalan Raya Baturraden").assertIsDisplayed()
        compose.onNodeWithText("dalam 1,2 km").assertIsDisplayed()
    }
}
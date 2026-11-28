package com.example.arahin.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arahin.data.ArahinState
import com.example.arahin.data.Locations
import com.example.arahin.design.Glass
import com.example.arahin.design.HSpace
import com.example.arahin.design.LocalPalette
import com.example.arahin.design.Text
import com.example.arahin.design.VIcon
import com.example.arahin.design.tabular
import kotlinx.coroutines.launch

/**
 * Location permission, asked for from the screens that actually need a position.
 *
 * @return a lambda that opens the system dialog. The state is updated with the answer and the fix is
 * refreshed, so the next screen already has a real position instead of the town centre.
 */
@Composable
fun rememberLocationGate(state: ArahinState): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        val granted = Locations.hasPermission(context)
        state.noteLocationPermission(granted)
        if (granted) scope.launch { state.refreshLocation(context) }
    }
    return {
        launcher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }
}

/**
 * One line saying where the distances start from, with the permission button while it is missing.
 * Every screen that measures a distance shows this, so "from my location" is never a silent claim.
 */
@Composable
fun OriginStrip(
    state: ArahinState,
    request: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Glass(modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VIcon("crosshair", 15.dp, if (state.userFix != null) p.green else p.ink2, 1.7f)
            HSpace(10.dp)
            Text(
                when {
                    state.locationBusy -> "Mencari lokasi…"
                    !state.locationPermission -> "Jarak dari pusat Purwokerto"
                    state.userFix == null -> "Lokasi belum terbaca"
                    else -> "Dari ${state.originLabel.lowercase()} · ${state.originDetail}"
                },
                tabular(11), p.ink2, Modifier.weight(1f),
            )
            if (!state.locationPermission) {
                HSpace(8.dp)
                Text(
                    "Gunakan lokasi", tabular(11, FontWeight.SemiBold), p.metric,
                    Modifier.padding(start = 2.dp).clickable { request() },
                )
            }
        }
    }
}
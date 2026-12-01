package org.meshtastic.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CancellationException
import org.koin.compose.koinInject
import org.meshtastic.core.repository.Location
import org.meshtastic.core.repository.LocationRepository

@Composable
fun LoracApp() {
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Keep listening for the phone's location while the app is open, and remember the latest fix.
    val locationRepository: LocationRepository = koinInject()
    var latestLocation by remember { mutableStateOf<Location?>(null) }
    LaunchedEffect(Unit) {
        try {
            locationRepository.getLocations().collect { latestLocation = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No location available (for example, permission not granted). Messages will say "Loc: unavailable".
        }
    }

    BackHandler(enabled = showAdvanced) { showAdvanced = false }

    if (showAdvanced) {
        MainScreen() // the original app, untouched
    } else {
        Scaffold(
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Text("🆘") },
                        label = { Text("Channels") },
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Text("📡") },
                        label = { Text("Board") },
                    )
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                if (selectedTab == 0) {
                    ChannelsTab(location = latestLocation)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Board Connection tab (coming soon)")
                        Button(onClick = { showAdvanced = true }) { Text("Advanced") }
                    }
                }
            }
        }
    }
}
package org.meshtastic.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.DeviceAddress
import org.meshtastic.core.repository.Location
import org.meshtastic.core.ui.viewmodel.UIViewModel

@Composable
fun BoardTab(location: Location?, onOpenAdvanced: () -> Unit) {
    val uiViewModel: UIViewModel = koinViewModel()
    val connectionState by uiViewModel.connectionState.collectAsStateWithLifecycle()
    val address by uiViewModel.currentDeviceAddressFlow.collectAsStateWithLifecycle()

    val hasBoard = DeviceAddress.parse(address) != null
    val isConnected = connectionState == ConnectionState.Connected

    val statusText =
        when {
            isConnected -> "Connected"
            connectionState == ConnectionState.Connecting -> "Connecting..."
            else -> "Not connected"
        }
    val statusColor =
        when {
            isConnected -> Color(0xFF66BB6A)
            connectionState == ConnectionState.Connecting -> Color(0xFFFFB300)
            else -> Color(0xFFEF5350)
        }
    val boardText = if (hasBoard) "Selected board: $address" else "No board selected"
    val gpsText =
        if (location == null) {
            "GPS: waiting for a fix..."
        } else {
            val accuracy = location.accuracyMeters?.let { ", accuracy ${it.toInt()} m" } ?: ""
            "GPS: " + String.format(Locale.US, "%.5f, %.5f", location.latitude, location.longitude) + accuracy
        }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Board connection", fontSize = 28.sp)
        Text(statusText, fontSize = 24.sp, color = statusColor)
        Text(boardText)
        Text(gpsText)

        if (!isConnected) {
            BoardButton("Connect to board", Color(0xFF1565C0), Color.White) { onOpenAdvanced() }
            Text("In the screen that opens, pick your board under Connections, then press back.")
        }
        if (hasBoard) {
            BoardButton("Disconnect", Color(0xFF616161), Color.White) { uiViewModel.setDeviceAddress("n") }
        }
        BoardButton("Advanced", Color(0xFF37474F), Color.White) { onOpenAdvanced() }
    }
}

@Composable
private fun BoardButton(label: String, container: Color, content: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(72.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        Text(label, fontSize = 20.sp)
    }
}
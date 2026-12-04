package org.meshtastic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.Message
import org.meshtastic.core.model.MessageStatus
import org.meshtastic.core.model.NodeAddress
import org.meshtastic.core.repository.Location
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.PacketRepository
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.ui.viewmodel.UIViewModel

@Composable
fun ChannelsTab(location: Location?) {
    val uiViewModel: UIViewModel = koinViewModel()
    val sendMessage: SendMessageUseCase = koinInject()
    val packetRepository: PacketRepository = koinInject()
    val nodeRepository: NodeRepository = koinInject()
    val scope = rememberCoroutineScope()
    val connectionState by uiViewModel.connectionState.collectAsStateWithLifecycle()

    // Messages on the primary channel (the same conversation the buttons send to).
    val messages by
    remember {
        packetRepository.getMessagesFrom(contact = "0${NodeAddress.ID_BROADCAST}", limit = 30) { id ->
            nodeRepository.getNode(id ?: NodeAddress.ID_BROADCAST)
        }
    }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var status by remember { mutableStateOf("") }
    var confirmSos by remember { mutableStateOf(false) }

    fun send(text: String) {
        val fullText = text + locationSuffix(location)
        scope.launch {
            status =
                try {
                    when (sendMessage(fullText)) {
                        is SendMessageOutcome.Queued -> "Queued for sending: $fullText"
                        SendMessageOutcome.Refused -> "Could not send: $fullText"
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "Error: ${e.message}"
                }
        }
    }

    val radioText =
        when {
            connectionState == ConnectionState.Connected -> "Radio: Connected"
            connectionState == ConnectionState.Connecting -> "Radio: Connecting..."
            else -> "Radio: Not connected (messages will wait)"
        }

    val gpsText =
        if (location == null) {
            "GPS: waiting for a fix..."
        } else {
            "GPS: " + String.format(Locale.US, "%.5f, %.5f", location.latitude, location.longitude)
        }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("LORAC", fontSize = 28.sp)
        Text(radioText)
        Text(gpsText)

        EmergencyButton("🚐  Need evacuation", Color(0xFFC62828), Color.White) { confirmSos = true }
        EmergencyButton("🟠  Need medical aid", Color(0xFFEF6C00), Color.White) { send("Need medical aid") }
        EmergencyButton("🟡  Need resources", Color(0xFFFBC02D), Color.Black) { send("Need resources") }
        EmergencyButton("🟢  I am safe", Color(0xFF2E7D32), Color.White) { send("I am safe") }

        if (status.isNotEmpty()) Text(status)

        Text("Messages", fontSize = 22.sp)
        if (messages.isEmpty()) {
            Text("No messages yet.")
        } else {
            messages.sortedByDescending { it.displayTime }.take(15).forEach { MessageRow(it) }
        }
    }

    if (confirmSos) {
        AlertDialog(
            onDismissRequest = { confirmSos = false },
            title = { Text("Request evacuation?") },
            text = { Text("This will broadcast a request for transport to an evacuation center to everyone in range.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSos = false
                        send("EVAC REQUEST: Need transport to evacuation center")
                    },
                ) {
                    Text("SEND REQUEST")
                }
            },
            dismissButton = { TextButton(onClick = { confirmSos = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MessageRow(message: Message) {
    val sender =
        if (message.fromLocal) {
            "You"
        } else {
            message.node.user?.long_name.orEmpty().ifBlank { "Unknown" }
        }
    val label =
        when (message.status) {
            MessageStatus.QUEUED -> " (waiting to send)"
            MessageStatus.ENROUTE -> " (sent)"
            MessageStatus.DELIVERED -> " (delivered)"
            MessageStatus.ERROR -> " (failed)"
            else -> ""
        }
    val background = if (message.fromLocal) Color(0xFF263238) else Color(0xFF1B5E20)

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(background).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("$sender - ${message.time}$label", fontSize = 13.sp, color = Color(0xFFCFD8DC))
        Text(message.text, fontSize = 17.sp, color = Color.White)
    }
}

/** Text added to every message: the latest known position, or "unavailable". Plain ASCII so small screens can show it. */
private fun locationSuffix(location: Location?): String {
    if (location == null) return " | Loc: unavailable"
    val coords = String.format(Locale.US, "%.5f,%.5f", location.latitude, location.longitude)
    val accuracy = location.accuracyMeters?.let { " acc${it.toInt()}m" } ?: ""
    val ageSeconds = ((System.currentTimeMillis() - location.timeMillis) / 1000).coerceAtLeast(0)
    val age = if (ageSeconds >= 60) " ${ageSeconds / 60}m ago" else ""
    return " | Loc: $coords$accuracy$age"
}

@Composable
private fun EmergencyButton(label: String, container: Color, content: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(96.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        Text(label, fontSize = 22.sp)
    }
}
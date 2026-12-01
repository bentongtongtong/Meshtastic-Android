package org.meshtastic.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.repository.usecase.SendMessageOutcome
import org.meshtastic.core.repository.usecase.SendMessageUseCase
import org.meshtastic.core.ui.viewmodel.UIViewModel

@Composable
fun ChannelsTab() {
    val uiViewModel: UIViewModel = koinViewModel()
    val sendMessage: SendMessageUseCase = koinInject()
    val scope = rememberCoroutineScope()
    val connectionState by uiViewModel.connectionState.collectAsStateWithLifecycle()

    var status by remember { mutableStateOf("") }
    var confirmSos by remember { mutableStateOf(false) }

    fun send(text: String) {
        scope.launch {
            status =
                try {
                    when (sendMessage(text)) {
                        is SendMessageOutcome.Queued -> "Queued for sending: $text"
                        SendMessageOutcome.Refused -> "Could not send: $text"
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

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("LORAC", fontSize = 28.sp)
        Text(radioText)

        EmergencyButton("🚐  Need evacuation", Color(0xFFC62828), Color.White) { confirmSos = true }
        EmergencyButton("🟠  Need medical aid", Color(0xFFEF6C00), Color.White) { send("Need medical aid") }
        EmergencyButton("🟡  Need resources", Color(0xFFFBC02D), Color.Black) { send("Need resources") }
        EmergencyButton("🟢  I am safe", Color(0xFF2E7D32), Color.White) { send("I am safe") }

        if (status.isNotEmpty()) Text(status)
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
                    Text("SEND SOS")
                }
            },
            dismissButton = { TextButton(onClick = { confirmSos = false }) { Text("Cancel") } },
        )
    }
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
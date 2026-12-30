package com.example.dualaudio

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    private val viewModel: DiagnosticsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { DiagnosticsScreen() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    @Composable
    private fun DiagnosticsScreen() {
        val state by viewModel.state.collectAsState()
        LazyColumn(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Text("Diagnostics", style = MaterialTheme.typography.headlineMedium) }
            items(state.checks) { CheckCard(it) }
            item {
                Action("Refresh") { viewModel.refresh() }
                Action("Turn on notification access") {
                    open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                }
                Action("Open sound settings") { open(Settings.ACTION_SOUND_SETTINGS) }
                Action("Copy report") { copyReport() }
            }
            item {
                Text("Focus test takes audio focus, so other apps will usually pause.")
                Action(if (state.holdingFocus) "Release focus" else "Start focus test") {
                    viewModel.toggleFocusTest()
                }
                state.focusLog.forEach { Text(it) }
            }
        }
    }

    @Composable
    private fun CheckCard(check: Check) {
        val color = when (check.status) {
            Status.SUPPORTED -> Color(0xFF81C784)
            Status.UNSUPPORTED -> Color(0xFFE57373)
            Status.UNKNOWN -> Color(0xFFFFD54F)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(check.title, style = MaterialTheme.typography.titleMedium)
                Text(check.status.name, color = color)
                Text(check.detail)
            }
        }
    }

    @Composable
    private fun Action(label: String, onClick: () -> Unit) {
        if (label.startsWith("Start") || label.startsWith("Release")) {
            OutlinedButton(onClick, Modifier.fillMaxWidth()) { Text(label) }
        } else {
            Button(onClick, Modifier.fillMaxWidth()) { Text(label) }
        }
    }

    private fun open(action: String) {
        try {
            startActivity(Intent(action))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "This screen is not available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyReport() {
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("diagnostics", viewModel.report()))
        Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show()
    }
}

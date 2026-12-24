package com.medicamp.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val pages = listOf(
    "About" to listOf(
        "MEDCAMP" to "An app for running free medical camps: registration, QR passes, attendance, doctor visits, blood tests and reminders.",
        "Who uses it" to "Camp administrators and volunteers."
    ),
    "Terms" to listOf(
        "Authorised use" to "Only staff approved by the camp organisers may sign in. Keep your password private.",
        "Patient data" to "Use participant details only for camp work. Do not copy or share them for any other purpose.",
        "Medical advice" to "The app records camp activity. It does not give medical advice or diagnosis.",
        "Accuracy" to "Check the participant's name and ID before confirming any record."
    ),
    "Privacy" to listOf(
        "What is stored" to "Participant name, age, gender, mobile number, address details, health conditions, blood group, chosen departments and attendance. Staff name, email and activity.",
        "Where" to "In the camp's Google Firebase project.",
        "Sharing" to "Passes and messages go to WhatsApp or other apps only when a staff member sends or prints them.",
        "Camera" to "Used to scan QR passes.",
        "Your requests" to "To correct or delete your details, contact the camp organisers."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About MEDCAMP") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                pages.forEachIndexed { i, page -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(page.first) }) }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                pages[tab].second.forEach { (heading, body) ->
                    Column {
                        Text(heading, style = MaterialTheme.typography.titleMedium)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Developed by Nadeem", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+917306062238"))) }
                }) { Text("Contact: +91 7306062238") }
            }
        }
    }
}

package com.ringdo.app.presentation.create

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.ringdo.app.data.local.entity.RecurrenceType
import com.ringdo.app.presentation.components.VoiceAudioSection
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateReminderScreen(
    onNavigateBack: () -> Unit,
    viewModel: CreateReminderViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val dateFormat = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
    val callerFocus = remember { FocusRequester() }
    val taskFocus = remember { FocusRequester() }

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) onNavigateBack()
    }
    LaunchedEffect(state.saveError) {
        state.saveError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditMode) "Edit Reminder" else "New Reminder") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sentence builder header
            Text(
                "Build your reminder",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Visual sentence row
            SentenceBuilder(
                callerName = state.callerName.ifBlank { "Who?" },
                title = state.title.ifBlank { "Task?" },
                triggerTime = dateFormat.format(Date(state.triggerAtMillis)),
                recurrence = state.recurrenceType.name.lowercase().replaceFirstChar { it.uppercase() },
                onCallerClick = { callerFocus.requestFocus() },
                onTaskClick = { taskFocus.requestFocus() },
                onTimeClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = state.triggerAtMillis }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            TimePickerDialog(context, { _, h, min ->
                                val newCal = Calendar.getInstance().apply {
                                    set(y, m, d, h, min, 0)
                                }
                                viewModel.setTriggerTime(newCal.timeInMillis)
                            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                onRecurrenceClick = {
                    val types = RecurrenceType.values()
                    val next = types[(types.indexOf(state.recurrenceType) + 1) % types.size]
                    viewModel.setRecurrence(next)
                }
            )

            // Quick task presets
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Take Meds", "Drink Water", "Call Mom", "Meeting").forEach { quick ->
                    AssistChip(
                        onClick = {
                            viewModel.setTitle(quick)
                            if (state.callerName.isBlank()) viewModel.setCallerName("Reminder")
                            if (state.ttsMessage.isBlank()) viewModel.setTtsMessage("Time to $quick")
                        },
                        label = { Text(quick) }
                    )
                }
            }

            // Caller name field
            OutlinedTextField(
                value = state.callerName,
                onValueChange = viewModel::setCallerName,
                label = { Text("Caller Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(callerFocus),
                singleLine = true
            )

            // Task title field
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::setTitle,
                label = { Text("Task / Reminder Title") },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(taskFocus),
                singleLine = true
            )

            // TTS message field
            OutlinedTextField(
                value = state.ttsMessage,
                onValueChange = viewModel::setTtsMessage,
                label = { Text("Voice Message (read aloud when answered)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )

            // Custom Pre-Audio (Record or Pick Audio File)
            VoiceAudioSection(
                voiceUri = state.voiceUri,
                onVoiceUriChanged = viewModel::setVoiceUri
            )

            // Recurrence
            Text("Repeat", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecurrenceType.values().forEach { type ->
                    FilterChip(
                        selected = state.recurrenceType == type,
                        onClick = { viewModel.setRecurrence(type) },
                        label = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = viewModel::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !state.isSaving
            ) {
                if (state.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        if (state.isEditMode) "Save Changes" else "Schedule Reminder",
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SentenceBuilder(
    callerName: String,
    title: String,
    triggerTime: String,
    recurrence: String,
    onCallerClick: () -> Unit,
    onTaskClick: () -> Unit,
    onTimeClick: () -> Unit,
    onRecurrenceClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Remind", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = onCallerClick, label = { Text(callerName, fontWeight = FontWeight.Bold) })
                Text("to", style = MaterialTheme.typography.bodyMedium)
                AssistChip(onClick = onTaskClick, label = { Text(title) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("at", style = MaterialTheme.typography.bodyMedium)
                AssistChip(onClick = onTimeClick, label = { Text(triggerTime) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("repeating", style = MaterialTheme.typography.bodyMedium)
                AssistChip(onClick = onRecurrenceClick, label = { Text(recurrence) })
            }
        }
    }
}

package com.ringdo.app.presentation.fakecall

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.ringdo.app.data.local.entity.FakeCallPreset
import com.ringdo.app.presentation.components.VoiceAudioSection
import com.ringdo.app.presentation.theme.LocalIsRingDoDark
import com.ringdo.app.presentation.theme.ManropeFontFamily
import com.ringdo.app.presentation.theme.RingDoCardStyle
import com.ringdo.app.service.ShakeTriggerService
import com.ringdo.app.service.SoundTriggerService
import com.ringdo.app.service.VolumeButtonTriggerService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FakeCallScreen(viewModel: FakeCallViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val recentPresets by viewModel.recentPresets.collectAsState()
    val context = LocalContext.current

    var countdownSeconds by remember { mutableFloatStateOf(30f) }
    var showNewPresetDialog by remember { mutableStateOf(false) }
    var presetToDelete by remember { mutableStateOf<FakeCallPreset?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftPhone by remember { mutableStateOf("") }
    var draftPhotoUri by remember { mutableStateOf<String?>(null) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact()
    ) { contactUri ->
        if (contactUri != null) {
            val picked = readContactDetails(context, contactUri)
            if (picked != null) {
                draftName = picked.name
                draftPhone = picked.phone
                draftPhotoUri = picked.photoUri
                showNewPresetDialog = true
            } else {
                Toast.makeText(context, "Could not read contact details", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactPickerLauncher.launch(null)
        } else {
            Toast.makeText(context, "Contacts permission is needed to pick a contact", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchContactPicker() {
        val hasContacts = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasContacts) {
            contactPickerLauncher.launch(null)
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val preset = uiState.selectedPreset ?: return@rememberLauncherForActivityResult
            context.startForegroundService(
                Intent(context, SoundTriggerService::class.java).apply {
                    action = SoundTriggerService.ACTION_ARM
                    putExtra("caller_name", preset.callerName)
                    putExtra("phone_number", preset.phoneNumber)
                    putExtra("caller_photo_uri", preset.callerPhotoUri)
                    putExtra("script_text", preset.scriptText)
                    putExtra("voice_uri", preset.voiceUri)
                }
            )
            viewModel.arm()
        } else {
            Toast.makeText(context, "Microphone permission is required for Cough / Clap trigger", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        item {
            Text(
                "Get yourself out of any situation",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ── Caller Presets ───────────────────────────────────────────────────
        item {
            Text("Choose Caller", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recentPresets, key = { it.id }) { preset ->
                    PresetChip(
                        preset = preset,
                        isSelected = uiState.selectedPreset?.id == preset.id,
                        onClick = { viewModel.selectPreset(preset) },
                        onDeleteClick = { presetToDelete = preset }
                    )
                }
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            draftName = ""
                            draftPhone = ""
                            draftPhotoUri = null
                            showNewPresetDialog = true
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "New preset")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("New", style = MaterialTheme.typography.labelSmall)
                    }
                }
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { launchContactPicker() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Contacts,
                                contentDescription = "Pick from Contacts",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Contacts", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            uiState.selectedPreset?.let { selected ->
                Spacer(modifier = Modifier.height(12.dp))
                VoiceAudioSection(
                    voiceUri = selected.voiceUri,
                    onVoiceUriChanged = { uri -> viewModel.updateSelectedPresetVoice(uri) }
                )
            }
        }

        // ── Trigger Mode (2×2 Bento Grid + Sound Trigger) ───────────────────
        item {
            Text("How to Trigger", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))

            val exactLabel = (uiState.triggerMode as? FakeTriggerMode.ExactTime)?.let {
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(it.triggerAtMillis))
            } ?: "Pick time"

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTriggerTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Timer,
                        title = "Countdown",
                        subtitle = "${countdownSeconds.roundToInt()}s delay",
                        isSelected = uiState.triggerMode is FakeTriggerMode.Countdown,
                        onClick = { viewModel.setTriggerMode(FakeTriggerMode.Countdown(countdownSeconds.toLong() * 1000)) }
                    )
                    BentoTriggerTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Schedule,
                        title = "Exact Time",
                        subtitle = exactLabel,
                        isSelected = uiState.triggerMode is FakeTriggerMode.ExactTime,
                        onClick = {
                            val cal = Calendar.getInstance()
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val target = Calendar.getInstance().apply {
                                        set(Calendar.HOUR_OF_DAY, hour)
                                        set(Calendar.MINUTE, minute)
                                        set(Calendar.SECOND, 0)
                                        if (timeInMillis <= System.currentTimeMillis()) {
                                            add(Calendar.DAY_OF_YEAR, 1)
                                        }
                                    }
                                    viewModel.setTriggerMode(FakeTriggerMode.ExactTime(target.timeInMillis))
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false
                            ).show()
                        }
                    )
                }

                // Inline Countdown Slider when Countdown is selected
                AnimatedVisibility(visible = uiState.triggerMode is FakeTriggerMode.Countdown) {
                    val isDark = LocalIsRingDoDark.current
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RingDoCardStyle.Shape,
                        border = RingDoCardStyle.border(selected = true),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RingDoCardStyle.glassBrush(MaterialTheme.colorScheme.primary))
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Ring delay",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${countdownSeconds.roundToInt()}s",
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = countdownSeconds,
                                onValueChange = {
                                    countdownSeconds = it
                                    viewModel.setTriggerMode(FakeTriggerMode.Countdown(it.toLong() * 1000))
                                },
                                valueRange = 5f..300f,
                                steps = 58,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text("5s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("5min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoTriggerTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Vibration,
                        title = "Shake ×2",
                        subtitle = "Shake quickly",
                        isSelected = uiState.triggerMode == FakeTriggerMode.ShakeTrigger,
                        onClick = { viewModel.setTriggerMode(FakeTriggerMode.ShakeTrigger) }
                    )
                    BentoTriggerTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.AutoMirrored.Filled.VolumeDown,
                        title = "Volume ×3",
                        subtitle = "Vol Down 3x",
                        isSelected = uiState.triggerMode == FakeTriggerMode.VolumeTrigger,
                        onClick = { viewModel.setTriggerMode(FakeTriggerMode.VolumeTrigger) }
                    )
                }

                TriggerModeCard(
                    icon = Icons.Default.Mic,
                    title = "Cough / Clap",
                    subtitle = "Two loud sounds trigger the call",
                    isSelected = uiState.triggerMode == FakeTriggerMode.SoundTrigger,
                    onClick = { viewModel.setTriggerMode(FakeTriggerMode.SoundTrigger) }
                )
            }
        }

        // ── Safety Share ─────────────────────────────────────────────────────
        item {
            val isDark = LocalIsRingDoDark.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RingDoCardStyle.Shape,
                border = RingDoCardStyle.border(selected = uiState.safetyShareEnabled),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RingDoCardStyle.glassBrush())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (uiState.safetyShareEnabled) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text("Safety Share", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Auto-SMS your location when call fires",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = uiState.safetyShareEnabled,
                        onCheckedChange = { viewModel.setSafetyShare(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.secondary
                        )
                    )
                }
            }
        }

        // ── ARM & Test Buttons ───────────────────────────────────────────────
        item {
            val armScale by animateFloatAsState(
                targetValue = if (uiState.isArmed) 0.95f else 1f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy), label = "armScale"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        if (uiState.isArmed) {
                            context.stopService(Intent(context, ShakeTriggerService::class.java))
                            context.stopService(Intent(context, SoundTriggerService::class.java))
                            context.stopService(Intent(context, VolumeButtonTriggerService::class.java))
                            viewModel.disarm()
                        } else {
                            val preset = uiState.selectedPreset ?: return@Button
                            when (uiState.triggerMode) {
                                FakeTriggerMode.ShakeTrigger -> {
                                    context.startForegroundService(
                                        Intent(context, ShakeTriggerService::class.java).apply {
                                            action = ShakeTriggerService.ACTION_ARM
                                            putExtra(ShakeTriggerService.EXTRA_CALLER_NAME, preset.callerName)
                                            putExtra(ShakeTriggerService.EXTRA_PHONE_NUMBER, preset.phoneNumber)
                                            putExtra(ShakeTriggerService.EXTRA_PHOTO_URI, preset.callerPhotoUri)
                                            putExtra(ShakeTriggerService.EXTRA_SCRIPT_TEXT, preset.scriptText)
                                            putExtra(ShakeTriggerService.EXTRA_VOICE_URI, preset.voiceUri)
                                            putExtra(ShakeTriggerService.EXTRA_PRESET_ID, preset.id)
                                        }
                                    )
                                    viewModel.arm()
                                }
                                FakeTriggerMode.VolumeTrigger -> {
                                    context.startForegroundService(
                                        Intent(context, VolumeButtonTriggerService::class.java).apply {
                                            action = VolumeButtonTriggerService.ACTION_ARM
                                            putExtra(VolumeButtonTriggerService.EXTRA_CALLER_NAME, preset.callerName)
                                            putExtra(VolumeButtonTriggerService.EXTRA_PHONE_NUMBER, preset.phoneNumber)
                                            putExtra(VolumeButtonTriggerService.EXTRA_PHOTO_URI, preset.callerPhotoUri)
                                            putExtra(VolumeButtonTriggerService.EXTRA_SCRIPT_TEXT, preset.scriptText)
                                            putExtra(VolumeButtonTriggerService.EXTRA_VOICE_URI, preset.voiceUri)
                                        }
                                    )
                                    viewModel.arm()
                                }
                                FakeTriggerMode.SoundTrigger -> {
                                    val hasMic = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasMic) {
                                        context.startForegroundService(
                                            Intent(context, SoundTriggerService::class.java).apply {
                                                action = SoundTriggerService.ACTION_ARM
                                                putExtra("caller_name", preset.callerName)
                                                putExtra("phone_number", preset.phoneNumber)
                                                putExtra("caller_photo_uri", preset.callerPhotoUri)
                                                putExtra("script_text", preset.scriptText)
                                                putExtra("voice_uri", preset.voiceUri)
                                            }
                                        )
                                        viewModel.arm()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                else -> viewModel.arm()
                            }
                        }
                    },
                    enabled = uiState.selectedPreset != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .scale(armScale),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isArmed)
                            MaterialTheme.colorScheme.secondary
                        else
                            MaterialTheme.colorScheme.primary,
                        contentColor = if (uiState.isArmed)
                            MaterialTheme.colorScheme.onSecondary
                        else
                            MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        if (uiState.isArmed) Icons.Default.PhoneLocked else Icons.Default.Call,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (uiState.isArmed) "DISARM" else "ARM NOW",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.triggerNow() },
                    enabled = uiState.selectedPreset != null,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(50),
                    border = RingDoCardStyle.border()
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Test Call Now")
                }

                AnimatedVisibility(visible = uiState.isArmed) {
                    Text(
                        uiState.armedServiceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                if (uiState.selectedPreset == null) {
                    Text(
                        "Tap + New or select a caller above to arm",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showNewPresetDialog) {
        NewPresetDialog(
            initialName = draftName,
            initialPhone = draftPhone,
            initialPhotoUri = draftPhotoUri,
            onPickContact = { launchContactPicker() },
            onDismiss = { showNewPresetDialog = false },
            onSave = { name, phone, photoUri, script, voiceUri ->
                viewModel.saveNewPreset(name, phone, photoUri, script, voiceUri)
                showNewPresetDialog = false
            }
        )
    }

    presetToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            title = { Text("Delete Caller") },
            text = { Text("Remove \"${target.callerName}\" from your caller presets?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePreset(target)
                        presetToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

private data class PickedContact(val name: String, val phone: String, val photoUri: String?)

private fun readContactDetails(context: Context, contactUri: Uri): PickedContact? {
    val resolver = context.contentResolver
    var contactId: String? = null
    var name = ""
    var photoUri: String? = null

    resolver.query(
        contactUri,
        arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.PHOTO_URI
        ),
        null, null, null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            contactId = cursor.getString(0)
            name = cursor.getString(1).orEmpty()
            photoUri = cursor.getString(2)
        }
    }

    if (contactId == null || name.isBlank()) return null

    var phone = ""
    resolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
        arrayOf(contactId),
        null
    )?.use { phoneCursor ->
        if (phoneCursor.moveToFirst()) {
            phone = phoneCursor.getString(0).orEmpty()
        }
    }

    return PickedContact(name = name, phone = phone, photoUri = photoUri)
}

@Composable
private fun NewPresetDialog(
    initialName: String = "",
    initialPhone: String = "",
    initialPhotoUri: String? = null,
    onPickContact: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String?) -> Unit
) {
    var callerName by remember(initialName) { mutableStateOf(initialName) }
    var phoneNumber by remember(initialPhone) { mutableStateOf(initialPhone) }
    var scriptText by remember { mutableStateOf("") }
    var voiceUri by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Caller") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickContact,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Contacts, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pick from Contacts")
                }
                OutlinedTextField(
                    value = callerName,
                    onValueChange = { callerName = it },
                    label = { Text("Caller Name (e.g. Mom, Boss)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = scriptText,
                    onValueChange = { scriptText = it },
                    label = { Text("Voice Script (spoken on answer)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                VoiceAudioSection(
                    voiceUri = voiceUri,
                    onVoiceUriChanged = { voiceUri = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(callerName, phoneNumber, initialPhotoUri, scriptText, voiceUri) },
                enabled = callerName.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BentoTriggerTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsRingDoDark.current
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RingDoCardStyle.Shape,
        border = RingDoCardStyle.border(selected = isSelected),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isSelected) RingDoCardStyle.glassBrush(MaterialTheme.colorScheme.primary)
                    else RingDoCardStyle.glassBrush()
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TriggerModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    val isDark = LocalIsRingDoDark.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RingDoCardStyle.Shape,
        border = RingDoCardStyle.border(selected = isSelected),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isSelected) RingDoCardStyle.glassBrush(MaterialTheme.colorScheme.primary)
                    else RingDoCardStyle.glassBrush()
                )
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    icon, contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RadioButton(selected = isSelected, onClick = onClick)
            }
            extra()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PresetChip(
    preset: FakeCallPreset,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onDeleteClick
        )
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            if (preset.callerPhotoUri != null) {
                AsyncImage(
                    model = preset.callerPhotoUri,
                    contentDescription = preset.callerName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            CircleShape
                        )
                        .then(if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.callerName.firstOrNull()?.uppercase() ?: "?",
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .background(MaterialTheme.colorScheme.error, CircleShape)
                        .clickable(onClick = onDeleteClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Delete ${preset.callerName}",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(preset.callerName.take(10), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

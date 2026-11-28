package com.ringdo.app.presentation.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ringdo.app.presentation.theme.ThemePreferences
import com.ringdo.app.util.OemBatteryHelper
import com.ringdo.app.util.SafetySharePreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val darkTheme by ThemePreferences.darkModeOverride.collectAsState()
    var safetyShareEnabled by remember { mutableStateOf(SafetySharePreferences.isEnabled(context)) }
    var safetyContactName by remember { mutableStateOf(SafetySharePreferences.getContactName(context)) }
    var safetyContactPhone by remember { mutableStateOf(SafetySharePreferences.getContactPhone(context)) }
    var showSafetyContactDialog by remember { mutableStateOf(false) }

    val safetyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val smsGranted = grants[Manifest.permission.SEND_SMS] == true
        if (smsGranted) {
            safetyShareEnabled = true
            SafetySharePreferences.setEnabled(context, true)
        } else {
            safetyShareEnabled = false
            SafetySharePreferences.setEnabled(context, false)
            Toast.makeText(
                context,
                "SMS permission is required for Safety Share alerts",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val oemName = remember { OemBatteryHelper.oemDisplayName() }
    val isAggressiveOem = remember { OemBatteryHelper.isAggressiveOem() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── OEM Warning Banner (shown only on aggressive OEMs) ─────────────
            if (isAggressiveOem) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column {
                            Text(
                                "$oemName detected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                "$oemName aggressively kills background apps. " +
                                "Complete the steps below to ensure reminders fire reliably.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // ── Reliability (most important section — always first) ────────────
            SectionHeader("⚡ Alarm Reliability")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = { Icon(Icons.Default.BatteryChargingFull, contentDescription = null) },
                        title = "Battery Optimisation",
                        subtitle = "Tap → find RingDo → set to Unrestricted / No restrictions",
                        badge = if (isAggressiveOem) "Required" else null,
                        onClick = { OemBatteryHelper.openBatteryOptimisation(context) }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Default.AutoMode, contentDescription = null) },
                        title = "Auto-Start Permission",
                        subtitle = "Allow RingDo to start automatically on boot",
                        badge = if (isAggressiveOem) "Required" else null,
                        onClick = { OemBatteryHelper.openAutoStart(context) }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HorizontalDivider()
                        SettingsRow(
                            icon = { Icon(Icons.Default.Fullscreen, contentDescription = null) },
                            title = "Full-Screen Call Permission",
                            subtitle = "Allow incoming call screen to pop up over lock screen",
                            badge = "Required",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                } catch (e: Exception) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    )
                                }
                            }
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider()
                        SettingsRow(
                            icon = { Icon(Icons.Default.Alarm, contentDescription = null) },
                            title = "Alarms & Reminders",
                            subtitle = "Allow exact alarm scheduling",
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                } catch (e: Exception) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            }
                        )
                    }
                    HorizontalDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        title = "Notification Channels",
                        subtitle = "Manage ringtones and alert styles",
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            )
                        }
                    )
                }
            }

            // ── Appearance ────────────────────────────────────────────────────
            SectionHeader("🎨 Appearance")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column {
                        Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when (darkTheme) {
                                true -> "Bento Spatial Glass (Dark)"
                                false -> "Warm Editorial Daylight (Light)"
                                null -> "Follow System (Auto)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val options = listOf(
                            null to "System",
                            true to "Dark",
                            false to "Light"
                        )
                        options.forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                selected = darkTheme == value,
                                onClick = { ThemePreferences.setDarkMode(context, value) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            // ── Safety Share ──────────────────────────────────────────────────
            SectionHeader("🛡️ Safety Share")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Send Location", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "SMS your GPS location to a trusted contact when fake call fires",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        Switch(
                            checked = safetyShareEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val hasSms = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.SEND_SMS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val hasLoc = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasSms && hasLoc) {
                                        safetyShareEnabled = true
                                        SafetySharePreferences.setEnabled(context, true)
                                    } else {
                                        safetyPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.SEND_SMS,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    }
                                } else {
                                    safetyShareEnabled = false
                                    SafetySharePreferences.setEnabled(context, false)
                                }
                            }
                        )
                    }
                    if (safetyShareEnabled) {
                        HorizontalDivider()
                        SettingsRow(
                            icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                            title = "Safety Contact",
                            subtitle = if (safetyContactName.isNotBlank())
                                "$safetyContactName ($safetyContactPhone)"
                            else "Tap to add trusted contact",
                            onClick = { showSafetyContactDialog = true }
                        )
                    }
                }
            }

            // ── About ─────────────────────────────────────────────────────────
            SectionHeader("ℹ️ About")
            Card(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsRow(
                        icon = { Icon(Icons.Default.Policy, contentDescription = null) },
                        title = "Privacy Policy",
                        subtitle = "Offline-first — all reminders stay on your device",
                        onClick = {
                            Toast.makeText(context, "All data is stored locally on your phone.", Toast.LENGTH_SHORT).show()
                        }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = { Icon(Icons.Default.Info, contentDescription = null) },
                        title = "Version",
                        subtitle = "Koe v1.0.0 — Open Source",
                        onClick = {}
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showSafetyContactDialog) {
        var name by remember { mutableStateOf(safetyContactName) }
        var phone by remember { mutableStateOf(safetyContactPhone) }
        AlertDialog(
            onDismissRequest = { showSafetyContactDialog = false },
            title = { Text("Trusted Safety Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Contact Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        safetyContactName = name.trim()
                        safetyContactPhone = phone.trim()
                        SafetySharePreferences.setContact(context, safetyContactName, safetyContactPhone)
                        showSafetyContactDialog = false
                    },
                    enabled = name.isNotBlank() && phone.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSafetyContactDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: (@Composable () -> Unit)? = null,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                badge?.let {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        )
    }
}

package app.smsbombshield.ui

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.smsbombshield.core.ShieldPrefs
import app.smsbombshield.data.AppDatabase
import app.smsbombshield.data.BombEvent
import app.smsbombshield.data.EventType
import app.smsbombshield.system.CallSetup
import app.smsbombshield.system.EvidenceExporter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ShieldApp() {
    val context = LocalContext.current
    val prefs = remember { ShieldPrefs(context) }
    val db = remember { AppDatabase.get(context) }
    val events by db.events().observeRecent().collectAsState(initial = emptyList())

    // Ticks every second so the countdown and permission states stay fresh.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val refresh: () -> Unit = { version++ }

    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Shield", "Log", "Report")

    val roleManager = context.getSystemService(RoleManager::class.java)
    var promptDismissed by remember { mutableStateOf(false) }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { refresh() }
    val phonePermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refresh() }
    val callConfigured = CallSetup.isConfigured(context)
    if (!callConfigured && !promptDismissed) {
        val truecaller = remember { CallSetup.isTruecallerInstalled(context) }
        AlertDialog(
            onDismissRequest = { promptDismissed = true },
            title = { Text("Set up call rejection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (truecaller) {
                            "Truecaller is installed, and it probably holds the default caller ID & spam role. " +
                                "Only one app can. Choose how SMS Bomb Shield should reject calls during a flood."
                        } else {
                            "SMS Bomb Shield needs to be your default caller ID & spam app, or have phone " +
                                "permissions, to reject calls during a flood."
                        },
                    )
                    Text("• Keep Truecaller: uses phone permissions. Truecaller stays as your caller ID app.")
                    Text("• Make default: SMS Bomb Shield replaces Truecaller's caller ID.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    promptDismissed = true
                    phonePermsLauncher.launch(CallSetup.PHONE_PERMISSIONS)
                }) { Text(if (truecaller) "Keep Truecaller" else "Use phone permissions") }
            },
            dismissButton = {
                Row {
                    if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                        TextButton(onClick = {
                            promptDismissed = true
                            roleLauncher.launch(
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
                            )
                        }) { Text("Make default") }
                    }
                    TextButton(onClick = { promptDismissed = true }) { Text("Not now") }
                }
            },
        )
    }

    Scaffold { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }
            // `version` is passed so prefs-backed state recomposes right after an action.
            when (tab) {
                0 -> ShieldTab(prefs, now, version, refresh)
                1 -> LogTab(events)
                else -> ReportTab(events)
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun ShieldTab(prefs: ShieldPrefs, now: Long, version: Int, refresh: () -> Unit) {
    val active = prefs.isBombActive(now)
    var allowInput by remember { mutableStateOf("") }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (active) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.secondaryContainer,
            ),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (active) "Bomb Mode ON" else "Bomb Mode off",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (active) {
                    val left = ((prefs.bombUntil - now) / 1000).coerceAtLeast(0)
                    Text("Auto-expires in ${left / 60}m ${left % 60}s")
                    Button(onClick = { prefs.deactivate(); refresh() }) { Text("Turn off") }
                } else {
                    Text("Starts automatically when 10+ calls or SMS arrive within 5 minutes.")
                    Button(onClick = { prefs.activate(); refresh() }) { Text("Turn on for 30 min") }
                }
            }
        }

        SetupCard(now, refresh)

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Settings", style = MaterialTheme.typography.titleMedium)
                SwitchRow("Auto-detect floods", prefs.autoDetect) { prefs.autoDetect = it; refresh() }
                SwitchRow("Reject unknown calls in Bomb Mode", prefs.rejectCalls) {
                    prefs.rejectCalls = it; refresh()
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Trusted senders", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Known bank sender IDs (HDFC, ICICI, SBI, Axis, Kotak and others) are always allowed, " +
                        "even in Bomb Mode. Add other senders here; they are never counted or silenced.",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = allowInput,
                        onValueChange = { allowInput = it },
                        singleLine = true,
                        label = { Text("Sender ID or number") },
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        enabled = allowInput.isNotBlank(),
                        onClick = {
                            prefs.allowList = prefs.allowList + allowInput.trim()
                            allowInput = ""
                            refresh()
                        },
                    ) { Text("Add") }
                }
                prefs.allowList.sorted().forEach { entry ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(entry, Modifier.weight(1f))
                        OutlinedButton(onClick = { prefs.allowList = prefs.allowList - entry; refresh() }) {
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SetupCard(now: Long, refresh: () -> Unit) {
    val context = LocalContext.current
    val permsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refresh() }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { refresh() }

    val perms = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.POST_NOTIFICATIONS,
    )
    // `now` is read so these checks re-run every tick.
    val permsOk = now > 0 && perms.all {
        ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    val roleManager = context.getSystemService(RoleManager::class.java)
    val roleOk = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
    val phoneOk = now > 0 && CallSetup.hasPhonePermissions(context)
    val phonePermsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refresh() }
    val listenerOk = NotificationManagerCompat.getEnabledListenerPackages(context)
        .contains(context.packageName)

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Setup", style = MaterialTheme.typography.titleMedium)
            SetupRow("SMS, contacts and notification permissions", permsOk) {
                permsLauncher.launch(perms)
            }
            SetupRow("Reject calls via phone permissions (keeps Truecaller)", phoneOk) {
                phonePermsLauncher.launch(CallSetup.PHONE_PERMISSIONS)
            }
            SetupRow("…or as default caller ID app (replaces Truecaller). Either one is enough.", roleOk) {
                if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                    roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                }
            }
            SetupRow("Notification access (silence SMS alerts)", listenerOk) {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
    }
}

@Composable
private fun SetupRow(label: String, done: Boolean, onFix: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text((if (done) "✔ " else "✖ ") + label, Modifier.weight(1f))
        if (!done) OutlinedButton(onClick = onFix) { Text("Grant") }
    }
}

@Composable
private fun LogTab(events: List<BombEvent>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.getDefault()) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${events.size} events (newest first)", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = {
                scope.launch { AppDatabase.get(context).events().clear() }
            }) { Text("Clear") }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(events, key = { it.id }) { e ->
                Card {
                    Column(Modifier.padding(12.dp)) {
                        val tag = buildString {
                            append(if (e.type == EventType.CALL) "CALL" else "SMS")
                            if (e.suppressed) append(" · suppressed")
                            if (e.sensitive) append(" · bank")
                        }
                        Text("${e.sender}  —  $tag", style = MaterialTheme.typography.titleSmall)
                        Text(fmt.format(Date(e.timestamp)), style = MaterialTheme.typography.bodySmall)
                        e.body?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportTab(events: List<BombEvent>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(EvidenceExporter.summary(events.reversed()))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    val share = EvidenceExporter.shareIntent(context)
                    context.startActivity(Intent.createChooser(share, "Share evidence"))
                }
            },
        ) { Text("Export evidence (CSV)") }

        val topSender = events.groupingBy { it.sender }.eachCount().maxByOrNull { it.value }?.key
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val text = "Spam ${topSender ?: "<number>"} SMS/call flood harassment"
                context.startActivity(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:1909")).putExtra("sms_body", text),
                )
            },
        ) { Text("Report top sender to 1909 (SMS)") }
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { context.open("https://sancharsaathi.gov.in") },
        ) { Text("Sanchar Saathi / Chakshu") }
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { context.open("https://cybercrime.gov.in") },
        ) { Text("File at cybercrime.gov.in") }
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))) },
        ) { Text("Call 1930 (cyber fraud helpline)") }
    }
}

private fun Context.open(url: String) =
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

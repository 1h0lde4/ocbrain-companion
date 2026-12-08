package ai.ocbrain.companion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SnippetFolder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import ai.ocbrain.companion.connection.PairingClient
import ai.ocbrain.companion.connection.SecureCredentialStore
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Destination(
    val label: String,
    val icon: ImageVector
) {
    HOME("Home", Icons.Filled.Home),
    PROJECTS("Projects", Icons.Filled.FolderOpen),
    DISCUSSIONS("Discussions", Icons.AutoMirrored.Filled.Message),
    FILES("Files", Icons.Filled.SnippetFolder),
    SETTINGS("Settings", Icons.Filled.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanionApp() {
    var destination by rememberSaveable { mutableStateOf(Destination.HOME.name) }
    var pairingMessage by rememberSaveable { mutableStateOf("No PC is paired.") }
    var pairingBusy by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pairedPcInfo by remember { mutableStateOf(SecureCredentialStore.pairedPc(context)) }

    val scannerLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val qrContents = result.contents
        if (qrContents.isNullOrBlank()) {
            pairingMessage = "QR scanning was cancelled."
        } else {
            scope.launch {
                pairingBusy = true
                pairingMessage = "Verifying the PC identity and completing pairing…"
                try {
                    withContext(Dispatchers.IO) {
                        PairingClient(context).pair(qrContents)
                    }
                    pairedPcInfo = SecureCredentialStore.pairedPc(context)
                    val pcName = pairedPcInfo?.get("pc_name") ?: "OCBrain PC"
                    pairingMessage = "Paired with $pcName. The PC recognizes this device; Workspace sync is not connected yet."
                    destination = Destination.HOME.name
                } catch (error: Exception) {
                    pairingMessage = error.message ?: "Pairing failed. Generate a new QR code on the PC."
                } finally {
                    pairingBusy = false
                }
            }
        }
    }

    val launchScanner: () -> Unit = {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Scan the QR displayed by OCBrain on your PC")
            setBeepEnabled(false)
            setOrientationLocked(false)
        }
        scannerLauncher.launch(options)
    }

    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchScanner()
        } else {
            pairingMessage = "Local network access was not granted. OCBrain Companion cannot connect to the PC without it."
        }
    }

    val beginScan: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) {
            localNetworkPermissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            launchScanner()
        }
    }

    val connectionLabel = pairedPcInfo?.get("pc_name")?.takeIf { it.isNotBlank() }
        ?.let { "Paired: $it" } ?: "Not paired"
    val selected = Destination.valueOf(destination)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("OCBrain", fontWeight = FontWeight.SemiBold)
                        Text(
                            "COMPANION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                connectionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = selected == item,
                        onClick = { destination = item.name },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (selected) {
                Destination.HOME -> HomeScreen(
                    pairedPcName = pairedPcInfo?.get("pc_name"),
                    onOpenSettings = { destination = Destination.SETTINGS.name }
                )
                Destination.PROJECTS -> EmptyWorkspaceScreen(
                    title = "Projects",
                    subtitle = "Your OCBrain projects will appear here after you connect a PC.",
                    icon = Icons.Outlined.FolderOpen
                )
                Destination.DISCUSSIONS -> EmptyWorkspaceScreen(
                    title = "Discussions",
                    subtitle = "Sessions, discussions, messages and task history will load from your PC.",
                    icon = Icons.AutoMirrored.Outlined.Message
                )
                Destination.FILES -> EmptyWorkspaceScreen(
                    title = "Files & artifacts",
                    subtitle = "Project files and provenance-bearing artifacts will appear here after connection.",
                    icon = Icons.Filled.SnippetFolder
                )
                Destination.SETTINGS -> SettingsScreen(
                    onScan = beginScan,
                    onClearPairing = {
                        SecureCredentialStore.clear(context)
                        pairedPcInfo = null
                        pairingMessage = "Local pairing credentials cleared. The PC device record must also be revoked by the owner."
                    },
                    pairingMessage = pairingMessage,
                    pairingBusy = pairingBusy,
                    pairedPcInfo = pairedPcInfo
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(pairedPcName: String?, onOpenSettings: () -> Unit) {
    Text(
        "Your OCBrain workspace, on mobile.",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        "Connect to your OCBrain PC to access the same projects, discussions, files and execution results.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Devices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    "  PC connection",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                pairedPcName?.let { "Paired with $it. Workspace synchronization is not connected yet." }
                    ?: "No PC is paired. Scan the QR displayed by OCBrain on your PC to connect.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onOpenSettings) {
                Text("Connection settings")
            }
        }
    }

    Text(
        "Workspace",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
    )
    EmptyInfoCard(
        title = "No workspace loaded",
        body = "Projects, sessions, discussions, tasks, files and artifacts are read from the PC. This app does not create a parallel workspace."
    )
    Text(
        "Execution authority stays on your PC.",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun EmptyWorkspaceScreen(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Not connected",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun SettingsScreen(
    onScan: () -> Unit,
    onClearPairing: () -> Unit,
    pairingMessage: String,
    pairingBusy: Boolean,
    pairedPcInfo: Map<String, String>?
) {
    Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Pair with your OCBrain PC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "On the PC, open the OCBrain tray menu and choose “Pair Android Companion”. Scan the QR displayed by OCBrain here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onScan,
                enabled = !pairingBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (pairingBusy) "Pairing…" else "Scan PC pairing QR")
            }
            Text(
                pairingMessage,
                style = MaterialTheme.typography.bodySmall,
                color = if (pairingMessage.contains("failed", ignoreCase = true) ||
                    pairingMessage.contains("not granted", ignoreCase = true)
                ) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            pairedPcInfo?.let {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Paired PC: " + it["pc_name"].orEmpty(), fontWeight = FontWeight.SemiBold)
                Text("Device ID: " + it["device_id"].orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Permissions: " + it["permissions"].orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onClearPairing) {
                    Text("Clear pairing on this phone")
                }
            }
        }
    }
    SettingsCard(
        icon = Icons.Outlined.Lock,
        title = "Connectivity under your control",
        body = "Local network is the default. Internet access will require an endpoint or private VPN that you configure. Nothing is enabled automatically."
    )
    SettingsCard(
        icon = Icons.Outlined.Security,
        title = "No mandatory external service",
        body = "No hosted relay, cloud account, subscription, Firebase push service, analytics or vendor service is required."
    )
    SettingsCard(
        icon = Icons.Outlined.CloudOff,
        title = "Connection state",
        body = "Disconnected. The app makes no network requests in this build."
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Text(
        "OCBrain Companion 0.1.0-dev",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsCard(icon: ImageVector, title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyInfoCard(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

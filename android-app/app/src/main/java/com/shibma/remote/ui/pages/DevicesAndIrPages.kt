package com.shibma.remote.ui.pages

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shibma.remote.core.model.DeviceIconType
import com.shibma.remote.core.model.RemoteAction
import com.shibma.remote.core.model.TransportType
import com.shibma.remote.core.model.TvProfile
import com.shibma.remote.protocol.bt.BtConnectionStatus
import com.shibma.remote.protocol.ir.IrBrandDatabase
import com.shibma.remote.ui.RemoteUiState
import com.shibma.remote.ui.RemoteViewModel
import com.shibma.remote.ui.components.ThemedPanel
import com.shibma.remote.ui.theme.LocalRemoteVisualTokens

@Composable
fun DevicesPage(
    state: RemoteUiState,
    viewModel: RemoteViewModel,
    contentPadding: PaddingValues,
    onOpenBluetoothDialog: () -> Unit,
    onOpenIrLab: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    var editingProfile by remember { mutableStateOf<TvProfile?>(null) }
    var showNewDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Actions: Auto-Scan Wi-Fi, Add TV, Bluetooth, IR Lab
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.discoverTvs() },
                enabled = !state.isDiscovering,
                modifier = Modifier.weight(1.25f).height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.isDiscovering) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tokens.onAccent)
                    Spacer(Modifier.width(8.dp))
                    Text("Scanning...", fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan Wi-Fi TVs", fontSize = 12.sp)
                }
            }
            OutlinedButton(
                onClick = { showNewDialog = true },
                modifier = Modifier.weight(0.95f).height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add TV", fontSize = 12.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenBluetoothDialog,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Bluetooth TVs", fontSize = 11.5.sp)
            }
            OutlinedButton(
                onClick = onOpenIrLab,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.SettingsInputAntenna, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("IR Brand Setup", fontSize = 11.5.sp)
            }
        }

        state.discoveryMessage?.let { msg ->
            Text(msg, fontSize = 11.5.sp, color = tokens.accent, modifier = Modifier.padding(horizontal = 4.dp))
        }

        if (state.discoveredTvs.isNotEmpty()) {
            Text("Found on Wi-Fi", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            state.discoveredTvs.forEach { tv ->
                ThemedPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.connectDiscoveredTv(tv) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (tv.type == TransportType.ATV_V2) Icons.Default.Tv else Icons.Default.Wifi, contentDescription = null, tint = tokens.accent)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tv.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tv.host}:${tv.port} • ${tv.detail}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (tv.type == TransportType.ATV_V2) "Pair / Connect" else "Connect", color = tokens.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Text("Saved TVs (${state.profiles.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))

        state.profiles.forEach { profile ->
            val isActive = profile.id == state.activeProfileId
            ThemedPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectProfile(profile.id) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isActive) Modifier.border(BorderStroke(1.2.dp, tokens.accent), RoundedCornerShape(tokens.cardCornerRadius))
                            else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isActive) tokens.accent.copy(alpha = 0.22f) else tokens.glassElevatedFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Tv, contentDescription = null, tint = if (isActive) tokens.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.name, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val detail = when (profile.transport) {
                            TransportType.ATV_V2 -> "${profile.transport.label} • ${profile.host.ifBlank { "No IP" }}${if (profile.atvPaired) " (Paired)" else ""}"
                            TransportType.WIFI_ADB -> "ADB • ${profile.host.ifBlank { "No IP" }}:${profile.adbPort}"
                            TransportType.BLUETOOTH_HID -> "Bluetooth • ${profile.btName.ifBlank { "Not paired" }}"
                            TransportType.IR_BLASTER -> "IR • ${IrBrandDatabase.findCodeSet(profile.irCodeSetId)?.label ?: profile.irBrandId}"
                        }
                        Text(detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { editingProfile = profile }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit TV", modifier = Modifier.size(18.dp))
                    }
                    if (state.profiles.size > 1) {
                        IconButton(onClick = { viewModel.deleteProfile(profile.id) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete TV", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Quick Connect / Pair button for active TV
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.connectActiveProfile() },
                enabled = !state.isConnecting && !state.pairingBusy,
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    when {
                        state.isConnecting -> "Connecting..."
                        state.pairingBusy -> "Starting Pair..."
                        state.isConnected -> "Reconnect ${state.activeProfile.name}"
                        state.activeProfile.transport == TransportType.ATV_V2 && !state.activeProfile.atvPaired -> "Pair with 6-Digit PIN"
                        else -> "Connect ${state.activeProfile.name}"
                    },
                    fontSize = 12.5.sp
                )
            }
            if (state.isConnected && state.activeProfile.transport != TransportType.IR_BLASTER) {
                OutlinedButton(
                    onClick = { viewModel.disconnectCurrent() },
                    modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Disconnect", fontSize = 12.sp)
                }
            }
        }
    }

    if (showNewDialog || editingProfile != null) {
        val base = editingProfile ?: TvProfile(name = "Bedroom TV", brandId = "samsung", irBrandId = "samsung", irCodeSetId = "samsung_necx2_1")
        TvProfileEditorDialog(
            initial = base,
            isNew = editingProfile == null,
            onDismiss = {
                showNewDialog = false
                editingProfile = null
            },
            onSave = { updated ->
                viewModel.upsertProfile(updated, makeActive = true)
                showNewDialog = false
                editingProfile = null
            }
        )
    }
}

@Composable
private fun TvProfileEditorDialog(
    initial: TvProfile,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (TvProfile) -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    var name by remember { mutableStateOf(initial.name) }
    var host by remember { mutableStateOf(initial.host) }
    var adbPort by remember { mutableStateOf(initial.adbPort.toString()) }
    var transport by remember { mutableStateOf(initial.transport) }
    var iconType by remember { mutableStateOf(initial.iconType) }
    var irPowerFallback by remember { mutableStateOf(initial.irPowerFallback) }
    var bridgeEnabled by remember { mutableStateOf(initial.shibmaBridgeEnabled) }
    var bridgePort by remember { mutableStateOf(initial.shibmaBridgePort.toString()) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.rimLight),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (isNew) "Add TV Profile" else "Edit TV Profile", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("TV Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Connection Type", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TransportType.entries) { t ->
                        FilterChip(selected = transport == t, onClick = { transport = t }, label = { Text(t.shortLabel, fontSize = 12.sp) })
                    }
                }

                Text("Device Type", fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DeviceIconType.entries) { ic ->
                        FilterChip(selected = iconType == ic, onClick = { iconType = ic }, label = { Text(ic.label, fontSize = 11.sp) })
                    }
                }

                if (transport == TransportType.ATV_V2 || transport == TransportType.WIFI_ADB || bridgeEnabled) {
                    OutlinedTextField(value = host, onValueChange = { host = it.trim() }, label = { Text("TV IP Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (transport == TransportType.WIFI_ADB) {
                    OutlinedTextField(value = adbPort, onValueChange = { adbPort = it.filter(Char::isDigit) }, label = { Text("ADB Port (default 5555)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("IR Power Fallback", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Use IR to wake TV when Wi-Fi is asleep", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = irPowerFallback, onCheckedChange = { irPowerFallback = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shibma Launcher UDP Bridge", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Smooth Air Mouse & Hold-Drag on Shibma Launcher", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = bridgeEnabled, onCheckedChange = { bridgeEnabled = it })
                }
                if (bridgeEnabled) {
                    OutlinedTextField(value = bridgePort, onValueChange = { bridgePort = it.filter(Char::isDigit) }, label = { Text("UDP Bridge Port (default 5566)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onSave(
                            initial.copy(
                                name = name.ifBlank { "My TV" },
                                host = host,
                                adbPort = adbPort.toIntOrNull() ?: 5555,
                                transport = transport,
                                iconType = iconType,
                                irPowerFallback = irPowerFallback,
                                shibmaBridgeEnabled = bridgeEnabled,
                                shibmaBridgePort = bridgePort.toIntOrNull() ?: 5566
                            )
                        )
                    }) { Text("Save") }
                }
            }
        }
    }
}

@Composable
fun IrLabPage(
    state: RemoteUiState,
    viewModel: RemoteViewModel,
    contentPadding: PaddingValues
) {
    val tokens = LocalRemoteVisualTokens.current
    val active = state.activeProfile
    var selectedBrandId by remember(active.irBrandId) { mutableStateOf(active.irBrandId) }
    val brand = IrBrandDatabase.findBrand(selectedBrandId)

    var customAction by remember { mutableStateOf(RemoteAction.POWER) }
    var prontoInput by remember { mutableStateOf(active.customProntoCodes[RemoteAction.POWER.name].orEmpty()) }
    var prontoFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!state.irAvailable) {
            ThemedPanel(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Note: This phone does not have a built-in IR blaster. You can still browse or save IR profiles, and use TV PIN, ADB, or Bluetooth to control your TV.",
                    fontSize = 12.sp,
                    color = Color(0xFFF59E0B),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        ThemedPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Choose Your TV Brand", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IrBrandDatabase.BRANDS, key = { it.id }) { b ->
                        FilterChip(
                            selected = selectedBrandId == b.id,
                            onClick = { selectedBrandId = b.id },
                            label = { Text(b.name, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        Text("2. Test & Pick Code Set (${brand.name})", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp))
        brand.codeSets.forEach { cs ->
            val isSaved = active.irCodeSetId == cs.id
            ThemedPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cs.label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("${cs.protocol.displayName} • Address 0x${cs.address.toString(16).uppercase()} • ${cs.commands.size} keys", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isSaved) Icon(Icons.Default.Check, contentDescription = "Active", tint = tokens.accent)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.testIrCodeSet(cs.id, RemoteAction.POWER) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("Test Power", fontSize = 11.5.sp)
                        }
                        OutlinedButton(onClick = { viewModel.testIrCodeSet(cs.id, RemoteAction.MUTE) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("Test Mute", fontSize = 11.5.sp)
                        }
                        Button(onClick = { viewModel.applyIrCodeSet(brand.id, cs.id) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text(if (isSaved) "Saved" else "Use Set", fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        ThemedPanel(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Custom Pronto Hex Code", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Paste a raw Pronto code (starts with 0000) to override any button for ${active.name}.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(RemoteAction.POWER, RemoteAction.MUTE, RemoteAction.TV_INPUT, RemoteAction.VOL_UP, RemoteAction.VOL_DOWN, RemoteAction.OK)) { act ->
                        FilterChip(
                            selected = customAction == act,
                            onClick = {
                                customAction = act
                                prontoInput = active.customProntoCodes[act.name].orEmpty()
                                prontoFeedback = null
                            },
                            label = { Text(act.label, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = prontoInput,
                    onValueChange = { prontoInput = it },
                    label = { Text("0000 006D ...") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                prontoFeedback?.let { Text(it, fontSize = 11.sp, color = tokens.accent) }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.saveCustomProntoCode(customAction, prontoInput).fold(
                                onSuccess = { prontoFeedback = "Saved custom code for ${customAction.label}" },
                                onFailure = { prontoFeedback = it.message ?: "Invalid Pronto hex" }
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save Code", fontSize = 12.sp) }
                    if (active.customProntoCodes.containsKey(customAction.name)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.removeCustomProntoCode(customAction)
                                prontoInput = ""
                                prontoFeedback = "Removed override"
                            },
                            modifier = Modifier.weight(0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Clear", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
fun AtvPinDialog(
    tvName: String,
    busy: Boolean,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit
) {
    val tokens = LocalRemoteVisualTokens.current
    var pin by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.accent.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Enter Pairing Code", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Look at $tvName and enter the 6-character code shown on screen (letters A–F and numbers 0–9).", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw -> pin = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6) },
                    label = { Text("6-Character Code (e.g. A1B2C3)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onSubmit(pin) }, enabled = pin.length == 6 && !busy) {
                        Text(if (busy) "Pairing..." else "Pair TV")
                    }
                }
            }
        }
    }
}

@Composable
fun BluetoothDevicesDialog(
    btStatus: BtConnectionStatus,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onConnectDevice: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalRemoteVisualTokens.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tokens.rimLight),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (btStatus.connectedDeviceName != null) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth, contentDescription = null, tint = if (btStatus.connectedDeviceName != null) Color(0xFF4ADE80) else tokens.accent)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bluetooth TVs", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(btStatus.connectedDeviceName?.let { "Connected: $it" } ?: "Pick a paired Android TV / Box", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                if (btStatus.connectedDeviceName != null) {
                    OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Disconnect ${btStatus.connectedDeviceName}")
                    }
                }
                if (btStatus.bondedDevices.isEmpty()) {
                    Text("No paired Bluetooth devices found. Pair your TV first in Android Bluetooth Settings.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 300.dp)) {
                        items(btStatus.bondedDevices, key = { it.second }) { (name, mac) ->
                            val active = btStatus.connectedDeviceName == name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) Color(0x224ADE80) else tokens.glassFill)
                                    .border(1.dp, if (active) Color(0xFF4ADE80) else tokens.rimDark.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    .clickable { onConnectDevice(mac) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Tv, contentDescription = null, tint = if (active) Color(0xFF4ADE80) else tokens.accent)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(mac, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(if (active) "Active" else "Connect", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color(0xFF4ADE80) else tokens.accent)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text("Pair New", fontSize = 12.sp)
                    }
                    Button(onClick = onDismiss, modifier = Modifier.weight(0.7f), shape = RoundedCornerShape(14.dp)) {
                        Text("Done", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

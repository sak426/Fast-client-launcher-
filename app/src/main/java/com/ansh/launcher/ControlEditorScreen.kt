package com.ansh.launcher

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import kotlin.math.roundToInt

// ======================================================
// 1. CUSTOM CONTROLS MANAGER DIALOG (Add / Select / Import)
// ======================================================
@Composable
fun CustomControlsDialog(
    presets: List<ControlPreset>,
    activePresetIndex: Int,
    onSelectPreset: (Int) -> Unit,
    onAddPreset: (ControlPreset) -> Unit,
    onDeletePreset: (Int) -> Unit,
    onOpenEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var newPresetName by remember { mutableStateOf("") }

    val jsonImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    val parsed = AnshStorage.jsonToPreset(JSONObject(text), "Imported Control")
                    if (parsed != null) {
                        onAddPreset(parsed.copy(id = "preset_${System.currentTimeMillis()}"))
                        Toast.makeText(context, "Imported '${parsed.name}'", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Invalid control JSON format", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Could not read control file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AnshColors.CardBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Custom Game Controls", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(7.dp))
                        .clickable { jsonImporter.launch(arrayOf("application/json", "*/*")) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AnshColors.OrangeGlow, modifier = Modifier.size(14.dp))
                    Text("Import .json", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                // Saved control layouts list
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AnshColors.BgDark)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(presets) { idx, preset ->
                            val isSelected = idx == activePresetIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AnshColors.CardBgElevated else AnshColors.CardBg)
                                    .border(
                                        1.dp,
                                        if (isSelected) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectPreset(idx) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                    Text("${preset.buttons.size} buttons", color = AnshColors.TextMuted, fontSize = 10.sp)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (isSelected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(16.dp))
                                    }
                                    if (presets.size > 1) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete",
                                            tint = AnshColors.OfflineDot,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeletePreset(idx) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add New Control Layout Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnshInputBox(
                            value = newPresetName,
                            onValueChange = { newPresetName = it },
                            placeholder = "New layout name (e.g. PvP 4-Finger)"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.OrangeAccent)
                            .clickable {
                                val clean = newPresetName.trim()
                                if (clean.isNotEmpty()) {
                                    onAddPreset(
                                        ControlPreset(
                                            id = "preset_${System.currentTimeMillis()}",
                                            name = clean,
                                            buttons = AnshControlDefaults.defaultButtons()
                                        )
                                    )
                                    newPresetName = ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text("+ Add", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onOpenEditor()
                }
            ) {
                Text("Edit Control", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = AnshColors.TextSecondary)
            }
        }
    )
}

// ======================================================
// 2. FULLSCREEN BLACK CONTROL EDITOR (Mojo / MJ Launcher Style)
// ======================================================
@Composable
fun BlackScreenControlEditor(
    preset: ControlPreset,
    onSavePreset: (ControlPreset) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val editButtons = remember(preset.id) {
        mutableStateListOf<ControlButtonData>().apply { addAll(preset.buttons) }
    }
    var selectedButtonId by remember { mutableStateOf<String?>(null) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showEditSelectedDialog by remember { mutableStateOf(false) }

    val selectedButton = editButtons.firstOrNull { it.id == selectedButtonId }

    fun saveNow(showToast: Boolean = true) {
        val updated = preset.copy(buttons = editButtons.toList())
        onSavePreset(updated)
        AnshStorage.saveControlPresetToFile(context, updated)
        if (showToast) {
            Toast.makeText(context, "Controls saved (${updated.name})", Toast.LENGTH_SHORT).show()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val screenWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val screenHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Draggable Game Control Buttons on Pure Black Screen
        editButtons.forEach { btn ->
            key(btn.id) {
                val isSelected = btn.id == selectedButtonId
                val xPx = (btn.xFraction * screenWidthPx).roundToInt()
                val yPx = (btn.yFraction * screenHeightPx).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = btn.widthDp.dp, height = btn.heightDp.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(btn.bgColorHex).copy(alpha = btn.opacity))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) AnshColors.OrangeAccent else Color.White.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            selectedButtonId = btn.id
                        }
                        .pointerInput(btn.id, screenWidthPx, screenHeightPx) {
                            detectDragGestures(
                                onDragStart = { selectedButtonId = btn.id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val idx = editButtons.indexOfFirst { it.id == btn.id }
                                    if (idx >= 0) {
                                        val cur = editButtons[idx]
                                        val newX = (cur.xFraction + dragAmount.x / screenWidthPx).coerceIn(0f, 0.92f)
                                        val newY = (cur.yFraction + dragAmount.y / screenHeightPx).coerceIn(0f, 0.88f)
                                        editButtons[idx] = cur.copy(xFraction = newX, yFraction = newY)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = btn.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // TOP-CENTER MOJO / MJ LAUNCHER STYLE SETTINGS ICON BUTTON
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Settings Gear Button (Opens Mojo/MJ-style Control Menu)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF161922).copy(alpha = 0.92f))
                    .border(1.dp, AnshColors.OrangeAccent.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                    .clickable { showSettingsMenu = true }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = "Control Settings",
                    tint = AnshColors.OrangeAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Quick Edit Button pill when a button is tapped/selected
            if (selectedButton != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(AnshColors.OrangeAccent)
                        .clickable { showEditSelectedDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("Edit '${selectedButton.label}'", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Subtle Bottom Hint
        Text(
            text = "${preset.name} • Drag any button to move • Tap Settings ⚙️ for options",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }

    // MOJO / MJ LAUNCHER STYLE SETTINGS MENU POPUP
    if (showSettingsMenu) {
        AlertDialog(
            onDismissRequest = { showSettingsMenu = false },
            containerColor = AnshColors.CardBg,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Control Editor Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Layout: ${preset.name}", color = AnshColors.TextMuted, fontSize = 11.sp)
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = AnshColors.TextSecondary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { showSettingsMenu = false }
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ControlMenuOptionRow(
                        icon = Icons.Rounded.Add,
                        title = "Add New Button",
                        subtitle = "Place a new custom button on screen",
                        accent = AnshColors.OrangeAccent,
                        onClick = {
                            val newBtn = ControlButtonData(
                                id = "btn_${System.currentTimeMillis()}",
                                label = "NEW",
                                keyCode = "KEY_F",
                                xFraction = 0.46f,
                                yFraction = 0.44f,
                                widthDp = 56f,
                                heightDp = 56f,
                                opacity = 0.78f
                            )
                            editButtons.add(newBtn)
                            selectedButtonId = newBtn.id
                            showSettingsMenu = false
                            showEditSelectedDialog = true
                        }
                    )

                    ControlMenuOptionRow(
                        icon = Icons.Rounded.Tune,
                        title = if (selectedButton != null) "Edit Selected (${selectedButton.label})" else "Edit Button Properties",
                        subtitle = "Change name, keybind, size & transparency",
                        accent = Color(0xFF38BDF8),
                        onClick = {
                            if (selectedButton == null && editButtons.isNotEmpty()) {
                                selectedButtonId = editButtons.first().id
                            }
                            showSettingsMenu = false
                            if (selectedButtonId != null) {
                                showEditSelectedDialog = true
                            }
                        }
                    )

                    ControlMenuOptionRow(
                        icon = Icons.Rounded.Save,
                        title = "Save Layout",
                        subtitle = "Save permanently to Ansh Launcher",
                        accent = AnshColors.GreenInstalled,
                        onClick = {
                            saveNow(showToast = true)
                            showSettingsMenu = false
                        }
                    )

                    ControlMenuOptionRow(
                        icon = Icons.Rounded.Refresh,
                        title = "Reset to Default Controls",
                        subtitle = "Restore standard WASD + PvP mobile layout",
                        accent = Color(0xFFFACC15),
                        onClick = {
                            editButtons.clear()
                            editButtons.addAll(AnshControlDefaults.defaultButtons())
                            selectedButtonId = null
                            showSettingsMenu = false
                            Toast.makeText(context, "Reset to default layout", Toast.LENGTH_SHORT).show()
                        }
                    )

                    ControlMenuOptionRow(
                        icon = Icons.Rounded.Close,
                        title = "Save & Exit Editor",
                        subtitle = "Return to Ansh Launcher",
                        accent = AnshColors.OfflineDot,
                        onClick = {
                            saveNow(showToast = true)
                            showSettingsMenu = false
                            onExit()
                        }
                    )
                }
            },
            confirmButton = {}
        )
    }

    // EDIT INDIVIDUAL BUTTON PROPERTIES DIALOG
    if (showEditSelectedDialog && selectedButton != null) {
        var labelInput by remember(selectedButton.id) { mutableStateOf(selectedButton.label) }
        var keyCodeInput by remember(selectedButton.id) { mutableStateOf(selectedButton.keyCode) }
        var widthVal by remember(selectedButton.id) { mutableStateOf(selectedButton.widthDp) }
        var heightVal by remember(selectedButton.id) { mutableStateOf(selectedButton.heightDp) }
        var opacityVal by remember(selectedButton.id) { mutableStateOf(selectedButton.opacity) }
        var keyDropdownOpen by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEditSelectedDialog = false },
            containerColor = AnshColors.CardBg,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Edit Button", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AnshColors.OfflineDot.copy(alpha = 0.2f))
                            .clickable {
                                editButtons.removeAll { it.id == selectedButton.id }
                                selectedButtonId = null
                                showEditSelectedDialog = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = AnshColors.OfflineDot, modifier = Modifier.size(14.dp))
                        Text("Delete", color = AnshColors.OfflineDot, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Button Name", color = AnshColors.TextSecondary, fontSize = 11.sp)
                    AnshInputBox(value = labelInput, onValueChange = { labelInput = it }, placeholder = "e.g. JUMP, PRI, F5")

                    Text("Key Mapping", color = AnshColors.TextSecondary, fontSize = 11.sp)
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AnshColors.CardBgElevated)
                                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { keyDropdownOpen = true }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(keyCodeInput, color = Color.White, fontSize = 12.sp)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = AnshColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(
                            expanded = keyDropdownOpen,
                            onDismissRequest = { keyDropdownOpen = false },
                            modifier = Modifier.background(AnshColors.CardBgElevated).height(200.dp)
                        ) {
                            AnshControlDefaults.availableKeyCodes.forEach { kc ->
                                DropdownMenuItem(
                                    text = { Text(kc, color = Color.White, fontSize = 12.sp) },
                                    onClick = {
                                        keyCodeInput = kc
                                        keyDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Width: ${widthVal.roundToInt()} dp", color = AnshColors.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = widthVal,
                        onValueChange = { widthVal = it },
                        valueRange = 32f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = AnshColors.OrangeAccent,
                            activeTrackColor = AnshColors.OrangeAccent
                        )
                    )

                    Text("Height: ${heightVal.roundToInt()} dp", color = AnshColors.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = heightVal,
                        onValueChange = { heightVal = it },
                        valueRange = 32f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = AnshColors.OrangeAccent,
                            activeTrackColor = AnshColors.OrangeAccent
                        )
                    )

                    Text("Opacity: ${(opacityVal * 100).roundToInt()}%", color = AnshColors.TextSecondary, fontSize = 11.sp)
                    Slider(
                        value = opacityVal,
                        onValueChange = { opacityVal = it },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = AnshColors.OrangeAccent,
                            activeTrackColor = AnshColors.OrangeAccent
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idx = editButtons.indexOfFirst { it.id == selectedButton.id }
                        if (idx >= 0) {
                            editButtons[idx] = editButtons[idx].copy(
                                label = labelInput.trim().ifEmpty { "BTN" },
                                keyCode = keyCodeInput,
                                widthDp = widthVal,
                                heightDp = heightVal,
                                opacity = opacityVal
                            )
                        }
                        showEditSelectedDialog = false
                    }
                ) {
                    Text("Apply", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditSelectedDialog = false }) {
                    Text("Cancel", color = AnshColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ControlMenuOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AnshColors.CardBgElevated)
            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(subtitle, color = AnshColors.TextMuted, fontSize = 10.sp)
        }
    }
}

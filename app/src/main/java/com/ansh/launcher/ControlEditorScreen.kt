package com.ansh.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

private fun genControlId(): String = "ctrl_${UUID.randomUUID().toString().take(8)}"

private fun copyControlBgImage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "control_images").apply { mkdirs() }
        val outFile = File(dir, "bg_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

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
    var name by remember { mutableStateOf("") }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_LONG).show()

    fun add(buttons: List<ControlButtonData>) {
        val finalName = name.trim().ifEmpty { "Control ${presets.size + 1}" }
        onAddPreset(ControlPreset(genControlId(), finalName, buttons))
        name = ""
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val preset = runCatching {
                val text = context.contentResolver.openInputStream(uri)!!
                    .bufferedReader().use { it.readText() }
                AnshStorage.jsonToPreset(JSONObject(text))
            }.getOrNull()
            if (preset != null) {
                onAddPreset(preset.copy(id = genControlId()))
                toast("Imported ${preset.name}")
            } else {
                toast("Import failed: invalid JSON controlmap")
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Custom Controls", color = AnshColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

            if (presets.isEmpty()) {
                Text("No presets yet. Create one below.", color = AnshColors.TextMuted, fontSize = 12.sp)
            }

            presets.forEachIndexed { index, preset ->
                val active = index == activePresetIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(
                            1.dp,
                            if (active) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectPreset(index) }
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            preset.name,
                            color = AnshColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${preset.buttons.size} controls" + if (active) " • Active" else "",
                            color = if (active) AnshColors.OrangeGlow else AnshColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    EditorAction("Export") {
                        runCatching { AnshStorage.saveControlPresetToFile(context, preset) }
                            .onSuccess { toast("Exported: ${it.name}") }
                            .onFailure { toast("Export failed: ${it.message}") }
                    }
                    EditorAction("Delete", AnshColors.OfflineDot, presets.size > 1) {
                        onDeletePreset(index)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("New preset name", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AnshColors.TextPrimary,
                    unfocusedTextColor = AnshColors.TextPrimary,
                    focusedBorderColor = AnshColors.OrangeAccent,
                    unfocusedBorderColor = AnshColors.BorderSubtle
                )
            )

            Row(Modifier.horizontalScroll(rememberScrollState())) {
                EditorAction("+ MJ Style") { add(AnshControlDefaults.mjLauncherDefaultButtons()) }
                EditorAction("+ Pojav D-Pad") { add(AnshControlDefaults.defaultButtons()) }
                EditorAction("Import JSON") { importer.launch(arrayOf("*/*")) }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                EditorAction("Close", AnshColors.TextSecondary, onClick = onDismiss)
                EditorAction("Edit Layout", enabled = presets.isNotEmpty(), onClick = {
                    onDismiss()
                    onOpenEditor()
                })
            }
        }
    }
}

@Composable
fun BlackScreenControlEditor(
    preset: ControlPreset,
    onSavePreset: (ControlPreset) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var buttons by remember(preset.id) { mutableStateOf(preset.buttons) }
    var savedButtons by remember(preset.id) { mutableStateOf(preset.buttons) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showRightMenu by remember { mutableStateOf(false) }
    var showDefaultDialog by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(false) }

    fun snapVal(v: Float): Float = if (snapToGrid) (v * 40f).roundToInt() / 40f else v

    fun updateButton(id: String, change: (ControlButtonData) -> ControlButtonData) {
        buttons = buttons.map { if (it.id == id) change(it) else it }
    }

    fun saveNow(showToast: Boolean = true) {
        val updated = preset.copy(buttons = buttons)
        onSavePreset(updated)
        runCatching { AnshStorage.saveControlPresetToFile(context, updated) }
        savedButtons = buttons
        if (showToast) {
            Toast.makeText(context, "Saved '${updated.name}'", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestExit() {
        if (buttons != savedButtons) confirmExit = true else onExit()
    }

    val loadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val loaded = runCatching {
                val text = context.contentResolver.openInputStream(uri)!!
                    .bufferedReader().use { it.readText() }
                AnshStorage.jsonToPreset(JSONObject(text), preset.name)
            }.getOrNull()
            if (loaded != null) {
                buttons = loaded.buttons
                selectedId = null
                Toast.makeText(context, "Loaded ${loaded.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Invalid controlmap JSON", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val jsonText = AnshStorage.presetToJson(preset.copy(buttons = buttons)).toString(2)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray())
                }
            }.onSuccess {
                Toast.makeText(context, "Exported controlmap JSON", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val bgImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = selectedId
        if (uri != null && id != null) {
            val savedPath = copyControlBgImage(context, uri)
            if (savedPath != null) {
                updateButton(id) { it.copy(bgImagePath = savedPath) }
                Toast.makeText(context, "Background image set", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler {
        when {
            showRightMenu -> showRightMenu = false
            selectedId != null -> selectedId = null
            else -> requestExit()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E))
            .pointerInput(Unit) {
                detectTapGestures {
                    selectedId = null
                    showRightMenu = false
                }
            }
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        // Top-right hint + Cogwheel icon (PojavLauncher style)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 76.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showRightMenu = !showRightMenu },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Context Menu",
                    tint = Color.LightGray,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "Touch the cogwheel icon to open the context menu\nTap a button to customize: edit, resize, remove, or change its keybinds.",
                color = Color(0xFFA0A0A0),
                fontSize = 10.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Start
            )
        }

        // Render all controls on canvas
        buttons.forEach { btn ->
            key(btn.id) {
                val isSelected = btn.id == selectedId
                val wPx = with(density) { btn.widthDp.dp.toPx() }
                val hPx = with(density) { btn.heightDp.dp.toPx() }
                val posX = (btn.xFraction * screenW).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
                val posY = (btn.yFraction * screenH).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))
                val shape = if (btn.controlType == "JOYSTICK") CircleShape else RoundedCornerShape(btn.cornerRadiusDp.dp)

                val bgBitmap = remember(btn.bgImagePath) {
                    btn.bgImagePath?.takeIf { it.isNotBlank() }?.let { path ->
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                }

                // Floating DELETE & CLONE pills above selected button
                if (isSelected) {
                    Row(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (posX + wPx / 2f - with(density) { 68.dp.toPx() }).coerceIn(8f, (screenW - 200f).coerceAtLeast(8f)).roundToInt(),
                                    (posY - with(density) { 40.dp.toPx() }).coerceAtLeast(8f).roundToInt()
                                )
                            },
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF5A5D64))
                                .clickable {
                                    buttons = buttons.filterNot { it.id == btn.id }
                                    selectedId = null
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("DELETE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF5A5D64))
                                .clickable {
                                    val copy = btn.copy(
                                        id = genControlId(),
                                        xFraction = (btn.xFraction + 0.04f).coerceAtMost(0.90f),
                                        yFraction = (btn.yFraction + 0.04f).coerceAtMost(0.90f)
                                    )
                                    buttons = buttons + copy
                                    selectedId = copy.id
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("CLONE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Control Box
                Box(
                    modifier = Modifier
                        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                        .size(btn.widthDp.dp, btn.heightDp.dp)
                        .clip(shape)
                        .background(Color(btn.bgColorHex).copy(alpha = btn.opacity))
                        .border(
                            width = if (isSelected) 2.dp else btn.borderWidthDp.dp,
                            color = if (isSelected) Color(0xFF80CBC4) else Color(btn.borderColorHex),
                            shape = shape
                        )
                        .pointerInput(btn.id) {
                            detectTapGestures {
                                selectedId = btn.id
                                showRightMenu = false
                            }
                        }
                        .pointerInput(btn.id, screenW, screenH, snapToGrid) {
                            detectDragGestures(onDragStart = { selectedId = btn.id }) { change, drag ->
                                change.consume()
                                updateButton(btn.id) { c ->
                                    val maxX = (1f - c.widthDp.dp.toPx() / screenW).coerceAtLeast(0f)
                                    val maxY = (1f - c.heightDp.dp.toPx() / screenH).coerceAtLeast(0f)
                                    val nx = (c.xFraction + drag.x / screenW).coerceIn(0f, maxX)
                                    val ny = (c.yFraction + drag.y / screenH).coerceIn(0f, maxY)
                                    c.copy(xFraction = snapVal(nx), yFraction = snapVal(ny))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (bgBitmap != null) {
                        Image(
                            bitmap = bgBitmap,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            alpha = btn.opacity
                        )
                    }
                    if (btn.controlType == "JOYSTICK") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.45f)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(1.5.dp, Color(btn.borderColorHex), CircleShape)
                        )
                    } else {
                        Text(
                            text = if (btn.controlType == "DRAWER") "${btn.label} ▾" else btn.label,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom-Right Resize Handle on Selected Control
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (posX + wPx - with(density) { 4.dp.toPx() }).roundToInt(),
                                    (posY + hPx - with(density) { 4.dp.toPx() }).roundToInt()
                                )
                            }
                            .size(20.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 10.dp))
                            .background(Color(0xFF80CBC4))
                            .pointerInput(btn.id) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val dxDp = drag.x / density.density
                                    val dyDp = drag.y / density.density
                                    updateButton(btn.id) { c ->
                                        c.copy(
                                            widthDp = (c.widthDp + dxDp).coerceIn(24f, 220f),
                                            heightDp = (c.heightDp + dyDp).coerceIn(24f, 220f)
                                        )
                                    }
                                }
                            }
                    )
                }
            }
        }

        // Left-Side Scrollable Properties Panel (Exact PojavLauncher Screenshot Style)
        val selected = buttons.find { it.id == selectedId }
        if (selected != null) {
            LeftPropertiesPanel(
                button = selected,
                onChange = { updated -> updateButton(updated.id) { updated } },
                onPickBgImage = { bgImagePicker.launch(arrayOf("image/*")) },
                onClearBgImage = { updateButton(selected.id) { it.copy(bgImagePath = null) } },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp)
                    .width(235.dp)
                    .fillMaxHeight()
            )
        }

        // Right-Side Context Menu Drawer (Exact PojavLauncher Screenshot Style)
        if (showRightMenu) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(205.dp)
                    .background(Color(0xFF3A3A3A))
                    .clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
            ) {
                ContextMenuItem("Add button") {
                    val b = ControlButtonData(
                        id = genControlId(),
                        label = "NEW",
                        keyCode = "UNKNOWN",
                        xFraction = 0.48f,
                        yFraction = 0.36f,
                        widthDp = 56f,
                        heightDp = 56f,
                        bgColorHex = 0xFF141414,
                        cornerRadiusDp = 0f,
                        borderWidthDp = 0f
                    )
                    buttons = buttons + b
                    selectedId = b.id
                    showRightMenu = false
                }
                ContextMenuItem("Add button drawer") {
                    val sub1 = ControlButtonData(genControlId(), "SUB1", "KEY_1", 0f, 0f, 48f, 44f)
                    val sub2 = ControlButtonData(genControlId(), "SUB2", "KEY_2", 0f, 0f, 48f, 44f)
                    val d = ControlButtonData(
                        id = genControlId(),
                        label = "DRAWER",
                        keyCode = "UNKNOWN",
                        xFraction = 0.45f,
                        yFraction = 0.36f,
                        widthDp = 64f,
                        heightDp = 42f,
                        controlType = "DRAWER",
                        drawerOrientation = "DOWN",
                        drawerButtons = listOf(sub1, sub2)
                    )
                    buttons = buttons + d
                    selectedId = d.id
                    showRightMenu = false
                }
                ContextMenuItem("Add joystick") {
                    val j = ControlButtonData(
                        id = genControlId(),
                        label = "",
                        keyCode = "JOYSTICK_WASD",
                        xFraction = 0.10f,
                        yFraction = 0.56f,
                        widthDp = 110f,
                        heightDp = 110f,
                        controlType = "JOYSTICK",
                        cornerRadiusDp = 55f
                    )
                    buttons = buttons + j
                    selectedId = j.id
                    showRightMenu = false
                }
                ContextMenuItem("Load") {
                    showRightMenu = false
                    loadPicker.launch(arrayOf("*/*"))
                }
                ContextMenuItem("Save") {
                    saveNow(true)
                    showRightMenu = false
                }
                ContextMenuItem("Select default\ncontrolmap") {
                    showRightMenu = false
                    showDefaultDialog = true
                }
                ContextMenuItem("Export controlmap") {
                    showRightMenu = false
                    exportPicker.launch("${preset.name.replace(" ", "_")}.json")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { snapToGrid = !snapToGrid }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Grid Snap", color = Color.White, fontSize = 14.sp)
                    Text(
                        if (snapToGrid) "ON" else "OFF",
                        color = if (snapToGrid) Color(0xFF80CBC4) else Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(color = Color(0xFF4F4F4F))
                ContextMenuItem("Save & Exit") {
                    saveNow(false)
                    showRightMenu = false
                    onExit()
                }
            }
        }
    }

    if (showDefaultDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultDialog = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Select Default Controlmap", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .clickable {
                                buttons = AnshControlDefaults.mjLauncherDefaultButtons()
                                selectedId = null
                                showDefaultDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        Text("MJLauncher Default (Joystick + Orange)", color = Color.White, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .clickable {
                                buttons = AnshControlDefaults.defaultButtons()
                                selectedId = null
                                showDefaultDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        Text("Pojav Default (Classic D-Pad)", color = Color.White, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDefaultDialog = false }) {
                    Text("Cancel", color = AnshColors.OrangeAccent)
                }
            }
        )
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Unsaved Changes", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Save your control layout before exiting?", color = AnshColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    saveNow(false)
                    confirmExit = false
                    onExit()
                }) { Text("Save & Exit", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmExit = false
                    onExit()
                }) { Text("Discard", color = AnshColors.OfflineDot) }
            }
        )
    }
}

@Composable
private fun LeftPropertiesPanel(
    button: ControlButtonData,
    onChange: (ControlButtonData) -> Unit,
    onPickBgImage: () -> Unit,
    onClearBgImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentTeal = Color(0xFF80CBC4)
    val bgColors = listOf(0xFF141414, 0xFF1F2430, 0xFF000000, 0xFF374151, 0xFFD97706, 0xFF2563EB, 0xFF16A34A, 0xFFDC2626)
    val strokeColors = listOf(0xFFFF7A1A, 0xFFFFFFFF, 0xFF80CBC4, 0xFF000000, 0xFF2563EB, 0xFF16A34A, 0xFFDC2626)

    var showBgColorRow by remember { mutableStateOf(false) }
    var showStrokeColorRow by remember { mutableStateOf(false) }
    var openKeySlot by remember { mutableStateOf<Int?>(null) }
    var openOrientationMenu by remember { mutableStateOf(false) }

    val fourKeys = button.paddedFourKeys()
    val strokePct = ((button.borderWidthDp / 8f) * 100f).coerceIn(0f, 100f)
    val maxRadius = (minOf(button.widthDp, button.heightDp) / 2f).coerceAtLeast(1f)
    val radiusPct = ((button.cornerRadiusDp / maxRadius) * 100f).coerceIn(0f, 100f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF141414).copy(alpha = 0.94f))
            .border(1.dp, Color(0xFF2E2E2E), RoundedCornerShape(8.dp))
            .pointerInput(Unit) { detectTapGestures {} }
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Name
        Text("Name", color = Color(0xFFB0B0B0), fontSize = 11.sp)
        BasicTextField(
            value = button.label,
            onValueChange = { onChange(button.copy(label = it)) },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(accentTeal),
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        )
        HorizontalDivider(color = Color(0xFF666666))

        // Size (Width x Height)
        Text("Size", color = Color(0xFFB0B0B0), fontSize = 11.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                BasicTextField(
                    value = button.widthDp.roundToInt().toString(),
                    onValueChange = { v ->
                        v.toFloatOrNull()?.let { onChange(button.copy(widthDp = it.coerceIn(24f, 220f))) }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(accentTeal),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = Color(0xFF666666))
            }
            Text("x", color = Color(0xFFB0B0B0), fontSize = 12.sp)
            Column(Modifier.weight(1f)) {
                BasicTextField(
                    value = button.heightDp.roundToInt().toString(),
                    onValueChange = { v ->
                        v.toFloatOrNull()?.let { onChange(button.copy(heightDp = it.coerceIn(24f, 220f))) }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(accentTeal),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = Color(0xFF666666))
            }
        }

        // Mapping (2x2 Grid — up to 4 keys)
        if (button.controlType != "JOYSTICK") {
            Text("Mapping", color = Color(0xFFB0B0B0), fontSize = 11.sp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val slotA = rowIdx * 2
                        val slotB = rowIdx * 2 + 1
                        KeySlotBox(
                            label = fourKeys[slotA],
                            expanded = openKeySlot == slotA,
                            onOpen = { openKeySlot = slotA },
                            onDismiss = { openKeySlot = null },
                            onSelect = { chosen ->
                                val next = fourKeys.toMutableList()
                                next[slotA] = chosen
                                val cleaned = next.filter { it != "UNKNOWN" }
                                onChange(button.copy(keyCode = cleaned.firstOrNull() ?: "", keyCodes = cleaned))
                                openKeySlot = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Text(" + ", color = Color(0xFF999999), fontSize = 12.sp)
                        KeySlotBox(
                            label = fourKeys[slotB],
                            expanded = openKeySlot == slotB,
                            onOpen = { openKeySlot = slotB },
                            onDismiss = { openKeySlot = null },
                            onSelect = { chosen ->
                                val next = fourKeys.toMutableList()
                                next[slotB] = chosen
                                val cleaned = next.filter { it != "UNKNOWN" }
                                onChange(button.copy(keyCode = cleaned.firstOrNull() ?: "", keyCodes = cleaned))
                                openKeySlot = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Drawer Orientation & Sub-buttons (only for DRAWER)
        if (button.controlType == "DRAWER") {
            HorizontalDivider(color = Color(0xFF2E2E2E))
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { openOrientationMenu = true }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Drawer Direction", color = Color.White, fontSize = 12.sp)
                    Text(button.drawerOrientation, color = accentTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(
                    expanded = openOrientationMenu,
                    onDismissRequest = { openOrientationMenu = false }
                ) {
                    AnshControlDefaults.drawerOrientations.forEach { dir ->
                        DropdownMenuItem(
                            text = { Text(dir) },
                            onClick = {
                                onChange(button.copy(drawerOrientation = dir))
                                openOrientationMenu = false
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sub-buttons (${button.drawerButtons.size})", color = Color(0xFFB0B0B0), fontSize = 11.sp)
                Text(
                    "+ Add Sub",
                    color = accentTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        val sub = ControlButtonData(
                            id = genControlId(),
                            label = "S${button.drawerButtons.size + 1}",
                            keyCode = "KEY_1",
                            xFraction = 0f,
                            yFraction = 0f,
                            widthDp = 46f,
                            heightDp = 42f
                        )
                        onChange(button.copy(drawerButtons = button.drawerButtons + sub))
                    }
                )
            }
        }

        // Toggles: Toggleable, Mouse pass-thru, Swipeable
        PropSwitchRow("Toggleable", button.isToggle, accentTeal) {
            onChange(button.copy(isToggle = it))
        }
        PropSwitchRow("Mouse pass-thru", button.passThrough, accentTeal) {
            onChange(button.copy(passThrough = it))
        }
        PropSwitchRow("Swipeable", button.isSwipeable, accentTeal) {
            onChange(button.copy(isSwipeable = it))
        }

        // Background image
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onPickBgImage() }.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (button.bgImagePath != null) "Background image (Set)" else "Background image",
                color = Color(0xFFD0D0D0),
                fontSize = 12.sp
            )
            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        if (button.bgImagePath != null) {
            Text(
                "Remove image",
                color = AnshColors.OfflineDot,
                fontSize = 11.sp,
                modifier = Modifier.clickable { onClearBgImage() }
            )
        }

        // Background color
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showBgColorRow = !showBgColorRow }.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Background color", color = Color(0xFFD0D0D0), fontSize = 12.sp)
            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        if (showBgColorRow) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                bgColors.forEach { hex ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(2.dp, if (button.bgColorHex == hex) accentTeal else Color.Gray, CircleShape)
                            .clickable { onChange(button.copy(bgColorHex = hex)) }
                    )
                }
            }
        }

        // Stroke color
        Row(
            modifier = Modifier.fillMaxWidth().clickable { showStrokeColorRow = !showStrokeColorRow }.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Stroke color", color = Color(0xFFD0D0D0), fontSize = 12.sp)
            Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        if (showStrokeColorRow) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                strokeColors.forEach { hex ->
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(2.dp, if (button.borderColorHex == hex) accentTeal else Color.Gray, CircleShape)
                            .clickable { onChange(button.copy(borderColorHex = hex)) }
                    )
                }
            }
        }

        // Stroke width slider (0% - 100%)
        PropSliderRow("Stroke width", strokePct, 0f..100f, "${strokePct.roundToInt()}%", accentTeal) { pct ->
            onChange(button.copy(borderWidthDp = (pct / 100f) * 8f))
        }

        // Corner radius slider (0% - 100%)
        PropSliderRow("Corner radius", radiusPct, 0f..100f, "${radiusPct.roundToInt()}%", accentTeal) { pct ->
            onChange(button.copy(cornerRadiusDp = (pct / 100f) * maxRadius))
        }

        // Button Opacity slider (10% - 100%)
        val opPct = (button.opacity * 100f).coerceIn(10f, 100f)
        PropSliderRow("Button Opacity", opPct, 10f..100f, "${opPct.roundToInt()}%", accentTeal) { pct ->
            onChange(button.copy(opacity = pct / 100f))
        }

        // Visibility Checkboxes
        Text("Visibility", color = Color(0xFFB0B0B0), fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = button.displayInGame,
                onCheckedChange = { onChange(button.copy(displayInGame = it)) },
                colors = CheckboxDefaults.colors(checkedColor = accentTeal, checkmarkColor = Color.Black)
            )
            Text("In-game", color = Color.White, fontSize = 12.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = button.displayInMenu,
                onCheckedChange = { onChange(button.copy(displayInMenu = it)) },
                colors = CheckboxDefaults.colors(checkedColor = accentTeal, checkmarkColor = Color.Black)
            )
            Text("In menus", color = Color.White, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun KeySlotBox(
    label: String,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF232323))
                .clickable { onOpen() }
                .padding(vertical = 5.dp, horizontal = 4.dp)
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier.heightIn(max = 240.dp)
        ) {
            AnshControlDefaults.availableKeyCodes.forEach { code ->
                DropdownMenuItem(
                    text = { Text(code, fontSize = 12.sp) },
                    onClick = { onSelect(code) }
                )
            }
        }
    }
}

@Composable
private fun PropSwitchRow(label: String, checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFD0D0D0), fontSize = 12.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = accent,
                checkedTrackColor = accent.copy(alpha = 0.4f)
            )
        )
    }
}

@Composable
private fun PropSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    accent: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFD0D0D0), fontSize = 12.sp)
            Text(display, color = Color.White, fontSize = 12.sp)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color(0xFF4A4A4A)
            )
        )
    }
}

@Composable
private fun ContextMenuItem(label: String, onClick: () -> Unit) {
    Column {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        )
        HorizontalDivider(color = Color(0xFF4F4F4F))
    }
}

@Composable
private fun EditorAction(
    text: String,
    color: Color = AnshColors.OrangeAccent,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(text, color = if (enabled) color else AnshColors.TextMuted, fontSize = 12.sp)
    }
}

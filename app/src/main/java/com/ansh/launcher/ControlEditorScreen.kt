package com.ansh.launcher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private fun newId(): String = UUID.randomUUID().toString()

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
        onAddPreset(ControlPreset(newId(), finalName, buttons))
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
                onAddPreset(preset.copy(id = newId()))
                toast("Imported ${preset.name}")
            } else {
                toast("Import failed: not a valid control file")
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(AnshColors.CardBg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Custom controls", color = AnshColors.TextPrimary, fontSize = 20.sp)

            if (presets.isEmpty()) {
                Text("No presets yet. Create one below.", color = AnshColors.TextMuted)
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
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            preset.name,
                            color = AnshColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${preset.buttons.size} controls" + if (active) ", active" else "",
                            color = AnshColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Action("Export") {
                        runCatching { AnshStorage.saveControlPresetToFile(context, preset) }
                            .onSuccess { toast("Saved to ${it.absolutePath}") }
                            .onFailure { toast("Export failed: ${it.message}") }
                    }
                    Action("Delete", AnshColors.OfflineDot, presets.size > 1) {
                        onDeletePreset(index)
                    }
                }
            }

            NameField(name, "New preset name") { name = it }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                Action("+ Default") { add(AnshControlDefaults.defaultButtons()) }
                Action("+ MJ style") { add(AnshControlDefaults.mjLauncherDefaultButtons()) }
                Action("Import") { importer.launch(arrayOf("*/*")) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Action("Close", AnshColors.TextSecondary, onClick = onDismiss)
                Action("Edit layout", enabled = presets.isNotEmpty(), onClick = onOpenEditor)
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
    var buttons by remember(preset.id) { mutableStateOf(preset.buttons) }
    var savedButtons by remember(preset.id) { mutableStateOf(preset.buttons) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var snap by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val context = LocalContext.current

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun update(id: String, change: (ControlButtonData) -> ControlButtonData) {
        buttons = buttons.map { if (it.id == id) change(it) else it }
    }

    fun addControl(type: String, label: String) {
        val b = ControlButtonData(
            id = newId(),
            label = label,
            keyCode = AnshControlDefaults.availableKeyCodes.firstOrNull() ?: "",
            xFraction = 0.45f,
            yFraction = 0.4f,
            widthDp = if (type == "JOYSTICK") 120f else 54f,
            heightDp = if (type == "JOYSTICK") 120f else 54f,
            controlType = type
        )
        buttons = buttons + b
        selectedId = b.id
        menuOpen = false
    }

    fun load(layout: List<ControlButtonData>) {
        buttons = layout
        selectedId = null
        menuOpen = false
    }

    fun save() {
        onSavePreset(preset.copy(buttons = buttons))
        savedButtons = buttons
        toast("Saved")
    }

    fun exit() {
        menuOpen = false
        if (buttons != savedButtons) confirmExit = true else onExit()
    }

    BackHandler {
        when {
            menuOpen -> menuOpen = false
            selectedId != null -> selectedId = null
            else -> exit()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { selectedId = null } }
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        buttons.forEach { b ->
            key(b.id) {
                val w = with(density) { b.widthDp.dp.toPx() }
                val h = with(density) { b.heightDp.dp.toPx() }
                val shape = if (b.controlType == "JOYSTICK") CircleShape else RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (b.xFraction * screenW).coerceIn(0f, (screenW - w).coerceAtLeast(0f)).roundToInt(),
                                (b.yFraction * screenH).coerceIn(0f, (screenH - h).coerceAtLeast(0f)).roundToInt()
                            )
                        }
                        .size(b.widthDp.dp, b.heightDp.dp)
                        .clip(shape)
                        .background(Color(b.bgColorHex).copy(alpha = b.opacity))
                        .border(
                            if (b.id == selectedId) 2.dp else 1.dp,
                            if (b.id == selectedId) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                            shape
                        )
                        .pointerInput(b.id) { detectTapGestures { selectedId = b.id } }
                        .pointerInput(b.id, screenW, screenH) {
                            detectDragGestures(
                                onDragStart = { selectedId = b.id },
                                onDragEnd = {
                                    if (snap) {
                                        val grid = 8.dp.toPx()
                                        update(b.id) { c ->
                                            val x = (c.xFraction * screenW / grid).roundToInt() * grid
                                            val y = (c.yFraction * screenH / grid).roundToInt() * grid
                                            c.copy(xFraction = x / screenW, yFraction = y / screenH)
                                        }
                                    }
                                }
                            ) { change, drag ->
                                change.consume()
                                update(b.id) { c ->
                                    val maxX = (1f - c.widthDp.dp.toPx() / screenW).coerceAtLeast(0f)
                                    val maxY = (1f - c.heightDp.dp.toPx() / screenH).coerceAtLeast(0f)
                                    c.copy(
                                        xFraction = (c.xFraction.coerceIn(0f, maxX) + drag.x / screenW).coerceIn(0f, maxX),
                                        yFraction = (c.yFraction.coerceIn(0f, maxY) + drag.y / screenH).coerceIn(0f, maxY)
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (b.controlType == "JOYSTICK") {
                        Box(
                            Modifier
                                .fillMaxSize(0.45f)
                                .clip(CircleShape)
                                .background(AnshColors.TextSecondary.copy(alpha = 0.5f))
                        )
                    }
                    Text(b.label, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .background(AnshColors.CardBg)
        ) {
            Action("Menu") {
                selectedId = null
                menuOpen = true
            }
        }

        val selected = buttons.find { it.id == selectedId }
        if (selected != null && !menuOpen) {
            val atTop = selected.yFraction > 0.45f
            ButtonSettings(
                button = selected,
                onChange = { changed -> update(changed.id) { changed } },
                onDuplicate = {
                    val copy = selected.copy(
                        id = newId(),
                        xFraction = (selected.xFraction + 0.05f).coerceAtMost(0.9f)
                    )
                    buttons = buttons + copy
                    selectedId = copy.id
                },
                onDelete = {
                    buttons = buttons.filterNot { it.id == selected.id }
                    selectedId = null
                },
                onClose = { selectedId = null },
                modifier = Modifier
                    .align(if (atTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(top = if (atTop) 52.dp else 0.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight * 0.45f)
            )
        }

        if (menuOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures { menuOpen = false } }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(240.dp)
                    .fillMaxHeight()
                    .background(AnshColors.CardBg)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                MenuItem("Add button") { addControl("BUTTON", "New") }
                MenuItem("Add joystick") { addControl("JOYSTICK", "Move") }
                MenuItem("Add drawer") { addControl("DRAWER", "Drawer") }
                MenuItem(if (snap) "Snap to grid: on" else "Snap to grid: off") { snap = !snap }
                HorizontalDivider(color = AnshColors.BorderSubtle)
                MenuItem("Load default layout") { load(AnshControlDefaults.defaultButtons()) }
                MenuItem("Load MJ layout") { load(AnshControlDefaults.mjLauncherDefaultButtons()) }
                MenuItem("Export to file") {
                    runCatching {
                        AnshStorage.saveControlPresetToFile(context, preset.copy(buttons = buttons))
                    }
                        .onSuccess { toast("Saved to ${it.absolutePath}") }
                        .onFailure { toast("Export failed: ${it.message}") }
                    menuOpen = false
                }
                HorizontalDivider(color = AnshColors.BorderSubtle)
                MenuItem("Save") {
                    save()
                    menuOpen = false
                }
                MenuItem("Save and exit") {
                    save()
                    onExit()
                }
                MenuItem("Exit") { exit() }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Discard changes?", color = AnshColors.TextPrimary) },
            text = { Text("Your layout has unsaved changes.", color = AnshColors.TextSecondary) },
            confirmButton = { Action("Discard", AnshColors.OfflineDot, onClick = onExit) },
            dismissButton = { Action("Keep editing") { confirmExit = false } }
        )
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = AnshColors.TextPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(12.dp)
    )
}

@Composable
private fun ButtonSettings(
    button: ControlButtonData,
    onChange: (ControlButtonData) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier
) {
    var keyMenu by remember { mutableStateOf(false) }
    val colors = listOf(0xFF1F2430, 0xFF000000, 0xFF6B7280, 0xFFD97706, 0xFF2563EB, 0xFF16A34A, 0xFFDC2626)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AnshColors.CardBg)
            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
            .pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Action("Duplicate", onClick = onDuplicate)
            Action("Delete", AnshColors.OfflineDot, onClick = onDelete)
            Action("Done", onClick = onClose)
        }

        NameField(button.label, "Label") { onChange(button.copy(label = it)) }

        Box {
            Action("Key: ${button.keyCode}") { keyMenu = true }
            DropdownMenu(
                expanded = keyMenu,
                onDismissRequest = { keyMenu = false },
                modifier = Modifier.heightIn(max = 240.dp)
            ) {
                AnshControlDefaults.availableKeyCodes.forEach { code ->
                    DropdownMenuItem(
                        text = { Text(code) },
                        onClick = {
                            onChange(button.copy(keyCode = code))
                            keyMenu = false
                        }
                    )
                }
            }
        }

        Row {
            listOf("BUTTON", "JOYSTICK", "DRAWER").forEach { type ->
                Action(
                    type.lowercase().replaceFirstChar { it.uppercase() },
                    if (button.controlType == type) AnshColors.OrangeAccent else AnshColors.TextMuted
                ) { onChange(button.copy(controlType = type)) }
            }
        }

        LabeledSlider("Width", button.widthDp, 30f..200f, "${button.widthDp.roundToInt()} dp") {
            onChange(button.copy(widthDp = it))
        }
        LabeledSlider("Height", button.heightDp, 30f..200f, "${button.heightDp.roundToInt()} dp") {
            onChange(button.copy(heightDp = it))
        }
        LabeledSlider("Opacity", button.opacity, 0.1f..1f, "${(button.opacity * 100).roundToInt()}%") {
            onChange(button.copy(opacity = it))
        }

        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            colors.forEach { hex ->
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            2.dp,
                            if (button.bgColorHex == hex) AnshColors.TextPrimary else AnshColors.BorderSubtle,
                            CircleShape
                        )
                        .clickable { onChange(button.copy(bgColorHex = hex)) }
                )
            }
        }
    }
}

@Composable
private fun Action(
    text: String,
    color: Color = AnshColors.OrangeAccent,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(text, color = if (enabled) color else AnshColors.TextMuted)
    }
}

@Composable
private fun NameField(value: String, label: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AnshColors.TextPrimary,
            unfocusedTextColor = AnshColors.TextPrimary,
            focusedBorderColor = AnshColors.OrangeAccent,
            unfocusedBorderColor = AnshColors.BorderSubtle
        )
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit
) {
    Column {
        Text("$label: $display", color = AnshColors.TextSecondary, fontSize = 12.sp)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AnshColors.OrangeAccent,
                activeTrackColor = AnshColors.OrangeAccent
            )
        )
    }
}

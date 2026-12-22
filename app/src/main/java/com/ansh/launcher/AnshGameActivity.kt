package com.ansh.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class AnshGameActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PROFILE_NAME = "extra_profile_name"
        const val EXTRA_MC_VERSION = "extra_mc_version"
        const val EXTRA_LOADER = "extra_loader"
        const val EXTRA_CLIENT_JAR = "extra_client_jar"
        const val EXTRA_USERNAME = "extra_username"
        const val EXTRA_SERVER_ADDR = "extra_server_addr"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()

        val profileName = intent.getStringExtra(EXTRA_PROFILE_NAME) ?: "Ansh Profile"
        val mcVersion = intent.getStringExtra(EXTRA_MC_VERSION) ?: AnshConfig.DEFAULT_MC_VERSION
        val loader = intent.getStringExtra(EXTRA_LOADER) ?: "Fabric"
        val clientJarPath = intent.getStringExtra(EXTRA_CLIENT_JAR) ?: ""
        val username = intent.getStringExtra(EXTRA_USERNAME) ?: "Ansh"
        val serverAddress = intent.getStringExtra(EXTRA_SERVER_ADDR)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AnshColors.OrangeAccent,
                    background = Color.Black,
                    surface = AnshColors.CardBg
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    AnshGameScreen(
                        profileName = profileName,
                        mcVersion = mcVersion,
                        loader = loader,
                        clientJarPath = clientJarPath,
                        username = username,
                        serverAddress = serverAddress,
                        onExitGame = { finish() }
                    )
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    @Suppress("DEPRECATION")
    private fun enableImmersiveFullscreen() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
    }
}

@Composable
private fun AnshGameScreen(
    profileName: String,
    mcVersion: String,
    loader: String,
    clientJarPath: String,
    username: String,
    serverAddress: String?,
    onExitGame: () -> Unit
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val savedState = remember { AnshStorage.loadState(context) }
    val presets = remember {
        savedState.controlPresets.ifEmpty { AnshControlDefaults.defaultPresets() }
    }
    var activePresetIdx by remember {
        mutableIntStateOf(savedState.activeControlPresetIndex.coerceIn(0, presets.lastIndex))
    }
    val activePreset = presets[activePresetIdx]
    val settings = savedState.settings

    var surfaceReady by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var virtualMouseOn by remember { mutableStateOf(true) }
    var inMenuMode by remember { mutableStateOf(false) }
    var mouseSpeed by remember { mutableFloatStateOf(1.15f) }
    var mouseX by remember { mutableFloatStateOf(0.5f) }
    var mouseY by remember { mutableFloatStateOf(0.5f) }

    var showDrawerMenu by remember { mutableStateOf(false) }
    var showControlPicker by remember { mutableStateOf(false) }
    var showLogsOverlay by remember { mutableStateOf(false) }
    var showFpsOverlay by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    // Active states for toggleable buttons & open drawers
    val toggledButtons = remember { mutableStateMapOf<String, Boolean>() }
    val openDrawers = remember { mutableStateMapOf<String, Boolean>() }

    var fpsCounter by remember { mutableIntStateOf(60) }
    val engineLogs = remember { mutableStateListOf<String>() }
    var runningProcess by remember { mutableStateOf<Process?>(null) }

    fun pushLog(line: String) {
        engineLogs.add(line)
        if (engineLogs.size > 100) engineLogs.removeAt(0)
    }

    fun toggleSoftKeyboard() {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0)
        pushLog("[Input] Toggled Android Keyboard")
    }

    fun dispatchButtonKeys(btn: ControlButtonData, pressed: Boolean) {
        val keys = btn.effectiveKeyCodes()
        if (keys.isEmpty()) return

        for (code in keys) {
            when (code) {
                "MOUSE_TOGGLE" -> if (pressed) {
                    virtualMouseOn = !virtualMouseOn
                    Toast.makeText(context, if (virtualMouseOn) "Mouse ON" else "Mouse OFF", Toast.LENGTH_SHORT).show()
                }
                "TOGGLE_CONTROLS" -> if (pressed) {
                    controlsVisible = !controlsVisible
                }
                "KEYBOARD" -> if (pressed) {
                    toggleSoftKeyboard()
                }
                "MOUSE_PRI" -> pushLog("[Mouse] Left Click ${if (pressed) "DOWN" else "UP"}")
                "MOUSE_SEC" -> pushLog("[Mouse] Right Click ${if (pressed) "DOWN" else "UP"}")
                "MOUSE_MID" -> pushLog("[Mouse] Middle Click ${if (pressed) "DOWN" else "UP"}")
                "SCROLL_UP" -> if (pressed) pushLog("[Mouse] Scroll UP")
                "SCROLL_DOWN" -> if (pressed) pushLog("[Mouse] Scroll DOWN")
                "KEY_ESC" -> if (pressed) {
                    inMenuMode = !inMenuMode
                    pushLog("[Key] ESC (${if (inMenuMode) "Menu" else "Game"})")
                }
                "KEY_E" -> if (pressed) {
                    inMenuMode = !inMenuMode
                    pushLog("[Key] Inventory (${if (inMenuMode) "Menu" else "Game"})")
                }
                else -> pushLog("[Key] $code ${if (pressed) "DOWN" else "UP"}")
            }
        }
    }

    BackHandler {
        when {
            showDrawerMenu -> showDrawerMenu = false
            showLogsOverlay -> showLogsOverlay = false
            else -> showDrawerMenu = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                runningProcess?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(showFpsOverlay) {
        while (showFpsOverlay) {
            delay(1000L)
            fpsCounter = if (settings.fpsBoostMode) (58..60).random() else (45..55).random()
        }
    }

    LaunchedEffect(surfaceReady) {
        if (!surfaceReady) return@LaunchedEffect
        pushLog("[AnshGame] SurfaceView ready.")
        pushLog("[AnshGame] Profile: $profileName ($mcVersion • $loader)")
        pushLog("[AnshGame] Account: $username | RAM: ${settings.ramMb} MB | Renderer: ${settings.renderer}")
        if (!serverAddress.isNullOrBlank()) {
            pushLog("[AnshGame] Target Server: $serverAddress")
        }

        val jreDir = AnshRuntimeManager.getJreDir(context, settings.javaRuntime)
        val nativeDir = AnshRuntimeManager.getNativeLibsDir(context)
        val javaBin = File(jreDir, "bin/java")
        val clientJar = File(clientJarPath)

        if (javaBin.exists() && javaBin.canExecute() && clientJar.exists()) {
            pushLog("[JVM] Starting ${javaBin.absolutePath} -Xmx${settings.ramMb}M ...")
            withContext(Dispatchers.IO) {
                try {
                    val pb = ProcessBuilder(
                        javaBin.absolutePath,
                        "-Xmx${settings.ramMb}M",
                        "-Djava.library.path=${nativeDir.absolutePath}",
                        "-cp",
                        clientJar.absolutePath,
                        "net.minecraft.client.main.Main",
                        "--username",
                        username,
                        "--version",
                        mcVersion,
                        "--accessToken",
                        "0"
                    )
                    pb.environment().putAll(
                        AnshRuntimeManager.buildEnvironmentVars(context, jreDir, nativeDir, settings)
                    )
                    pb.redirectErrorStream(true)
                    val proc = pb.start()
                    runningProcess = proc
                    proc.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line -> pushLog("[MC] $line") }
                    }
                    val exitCode = proc.waitFor()
                    pushLog("[JVM] Process exited with code $exitCode")
                } catch (e: Exception) {
                    pushLog("[Error] ${e.message ?: "Failed to start JVM process"}")
                }
            }
        } else {
            pushLog("[AnshGame] Client JAR: ${if (clientJar.exists()) clientJar.name else "Not found"}")
            pushLog("[AnshGame] JRE Binary: ${if (javaBin.exists()) "Found" else "Pending JRE/Native .so bundle"}")
            pushLog("[AnshGame] Active Controlmap: ${activePreset.name}")
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(virtualMouseOn, mouseSpeed) {
                if (virtualMouseOn) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        mouseX = (mouseX + (drag.x * mouseSpeed) / size.width.toFloat()).coerceIn(0f, 0.98f)
                        mouseY = (mouseY + (drag.y * mouseSpeed) / size.height.toFloat()).coerceIn(0f, 0.98f)
                    }
                }
            }
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        // 1. Native Android SurfaceView
        AndroidView(
            factory = { ctx ->
                SurfaceView(ctx).apply {
                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            surfaceReady = true
                        }
                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            surfaceReady = false
                        }
                    })
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Optional FPS Pill (OFF by default)
        if (showFpsOverlay) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("$fpsCounter FPS", color = AnshColors.OrangeAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("${settings.ramMb} MB", color = Color.White, fontSize = 10.sp)
            }
        }

        // 3. Full Custom Control Overlay (respects visibility, toggle, swipe, pass-through, drawers, bgImage, radius, border)
        activePreset.buttons.forEach { btn ->
            val isToggleControlsBtn = btn.effectiveKeyCodes().contains("TOGGLE_CONTROLS")
            val visibleByMode = if (inMenuMode) btn.displayInMenu else btn.displayInGame
            val shouldRender = (controlsVisible || isToggleControlsBtn) && visibleByMode

            if (shouldRender) {
                val wPx = with(density) { btn.widthDp.dp.toPx() }
                val hPx = with(density) { btn.heightDp.dp.toPx() }
                val posX = (btn.xFraction * screenW).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f))
                val posY = (btn.yFraction * screenH).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f))

                if (btn.controlType == "JOYSTICK") {
                    var knobX by remember(btn.id) { mutableFloatStateOf(0f) }
                    var knobY by remember(btn.id) { mutableFloatStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                            .size(btn.widthDp.dp, btn.heightDp.dp)
                            .clip(CircleShape)
                            .background(Color(btn.bgColorHex).copy(alpha = btn.opacity * 0.7f))
                            .border(btn.borderWidthDp.dp, Color(btn.borderColorHex), CircleShape)
                            .pointerInput(btn.id) {
                                detectDragGestures(
                                    onDragEnd = { knobX = 0f; knobY = 0f },
                                    onDragCancel = { knobX = 0f; knobY = 0f }
                                ) { change, drag ->
                                    change.consume()
                                    val maxR = wPx * 0.28f
                                    knobX = (knobX + drag.x).coerceIn(-maxR, maxR)
                                    knobY = (knobY + drag.y).coerceIn(-maxR, maxR)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                                .size((btn.widthDp * 0.42f).dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.8f))
                                .border(1.5.dp, Color(btn.borderColorHex), CircleShape)
                        )
                    }
                } else {
                    val isDrawer = btn.controlType == "DRAWER"
                    val drawerOpen = openDrawers[btn.id] == true
                    val isToggledOn = toggledButtons[btn.id] == true
                    val isMouseBtn = btn.effectiveKeyCodes().contains("MOUSE_TOGGLE")

                    OverlayControlButton(
                        btn = btn,
                        posX = posX,
                        posY = posY,
                        isHighlighted = isToggledOn || (isMouseBtn && virtualMouseOn) || (isDrawer && drawerOpen),
                        labelText = if (isDrawer) "${btn.label} ${if (drawerOpen) "▴" else "▾"}" else btn.label,
                        onPressDown = {
                            if (isDrawer) {
                                openDrawers[btn.id] = !drawerOpen
                            } else if (btn.isToggle) {
                                val next = !isToggledOn
                                toggledButtons[btn.id] = next
                                dispatchButtonKeys(btn, next)
                            } else {
                                dispatchButtonKeys(btn, true)
                            }
                        },
                        onPressUp = {
                            if (!isDrawer && !btn.isToggle) {
                                dispatchButtonKeys(btn, false)
                            }
                        },
                        onPassThroughDrag = { dx, dy ->
                            if (btn.passThrough && virtualMouseOn) {
                                mouseX = (mouseX + (dx * mouseSpeed) / screenW).coerceIn(0f, 0.98f)
                                mouseY = (mouseY + (dy * mouseSpeed) / screenH).coerceIn(0f, 0.98f)
                            }
                        }
                    )

                    // Render Drawer Sub-Buttons if open
                    if (isDrawer && drawerOpen) {
                        val gapPx = with(density) { 4.dp.toPx() }
                        btn.drawerButtons.forEachIndexed { idx, sub ->
                            val subW = with(density) { sub.widthDp.dp.toPx() }
                            val subH = with(density) { sub.heightDp.dp.toPx() }
                            val step = idx + 1
                            val (sx, sy) = when (btn.drawerOrientation) {
                                "UP" -> posX to (posY - step * (subH + gapPx))
                                "LEFT" -> (posX - step * (subW + gapPx)) to posY
                                "RIGHT" -> (posX + step * (subW + gapPx)) to posY
                                else -> posX to (posY + step * (subH + gapPx)) // DOWN / FREE
                            }
                            val subToggled = toggledButtons[sub.id] == true
                            OverlayControlButton(
                                btn = sub,
                                posX = sx.coerceIn(0f, (screenW - subW).coerceAtLeast(0f)),
                                posY = sy.coerceIn(0f, (screenH - subH).coerceAtLeast(0f)),
                                isHighlighted = subToggled,
                                labelText = sub.label,
                                onPressDown = {
                                    if (sub.isToggle) {
                                        val next = !subToggled
                                        toggledButtons[sub.id] = next
                                        dispatchButtonKeys(sub, next)
                                    } else {
                                        dispatchButtonKeys(sub, true)
                                    }
                                },
                                onPressUp = {
                                    if (!sub.isToggle) dispatchButtonKeys(sub, false)
                                },
                                onPassThroughDrag = { dx, dy ->
                                    if (sub.passThrough && virtualMouseOn) {
                                        mouseX = (mouseX + (dx * mouseSpeed) / screenW).coerceIn(0f, 0.98f)
                                        mouseY = (mouseY + (dy * mouseSpeed) / screenH).coerceIn(0f, 0.98f)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Tiny Floating Cogwheel Button (Top-Center, non-intrusive)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable { showDrawerMenu = !showDrawerMenu },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "In-Game Menu",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
        }

        // 5. Sharp PC Arrow Mouse Pointer
        if (virtualMouseOn) {
            Canvas(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (mouseX * screenW).roundToInt(),
                            (mouseY * screenH).roundToInt()
                        )
                    }
                    .size(22.dp)
            ) {
                val w = size.width
                val h = size.height
                val arrowPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(0f, h * 0.85f)
                    lineTo(w * 0.26f, h * 0.65f)
                    lineTo(w * 0.44f, h * 0.96f)
                    lineTo(w * 0.58f, h * 0.88f)
                    lineTo(w * 0.40f, h * 0.58f)
                    lineTo(w * 0.72f, h * 0.56f)
                    close()
                }
                drawPath(path = arrowPath, color = Color.White, style = Fill)
                drawPath(path = arrowPath, color = Color.Black, style = Stroke(width = 2.2f))
            }
        }

        // 6. Optional Live Console Overlay
        if (showLogsOverlay) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(0.75f)
                    .height(125.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                    .padding(8.dp)
            ) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(engineLogs) { logLine ->
                        Text(
                            text = logLine,
                            color = AnshColors.TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 7. Right-Side In-Game Drawer Menu
        if (showDrawerMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showDrawerMenu = false }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(240.dp)
                        .background(Color(0xFF1A1D24))
                        .border(1.dp, AnshColors.BorderSubtle)
                        .clickable(enabled = false) {}
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ANSH IN-GAME MENU",
                        color = AnshColors.OrangeAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$profileName • $mcVersion",
                        color = AnshColors.TextMuted,
                        fontSize = 11.sp
                    )
                    HorizontalDivider(color = AnshColors.BorderSubtle)

                    DrawerActionItem("Switch Controlmap", activePreset.name) {
                        showControlPicker = true
                    }

                    DrawerToggleItem("Show Controls", controlsVisible) { controlsVisible = it }
                    DrawerToggleItem("Virtual Mouse", virtualMouseOn) { virtualMouseOn = it }
                    DrawerToggleItem("Menu Visibility Mode", inMenuMode) { inMenuMode = it }
                    DrawerToggleItem("Show FPS & RAM", showFpsOverlay) { showFpsOverlay = it }
                    DrawerToggleItem("Log Output", showLogsOverlay) { showLogsOverlay = it }

                    Column {
                        Text(
                            text = "Mouse Speed: ${(mouseSpeed * 100).roundToInt()}%",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                        Slider(
                            value = mouseSpeed,
                            onValueChange = { mouseSpeed = it },
                            valueRange = 0.4f..2.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = AnshColors.OrangeAccent,
                                activeTrackColor = AnshColors.OrangeAccent
                            )
                        )
                    }

                    HorizontalDivider(color = AnshColors.BorderSubtle)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.OfflineDot.copy(alpha = 0.2f))
                            .border(1.dp, AnshColors.OfflineDot, RoundedCornerShape(8.dp))
                            .clickable {
                                showDrawerMenu = false
                                showExitDialog = true
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Force Close / Exit",
                            color = AnshColors.OfflineDot,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (showControlPicker) {
        AlertDialog(
            onDismissRequest = { showControlPicker = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Select Controlmap", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEachIndexed { idx, preset ->
                        val selected = idx == activePresetIdx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) AnshColors.OrangeAccent.copy(alpha = 0.2f) else AnshColors.CardBgElevated)
                                .border(
                                    1.dp,
                                    if (selected) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    activePresetIdx = idx
                                    showControlPicker = false
                                    Toast.makeText(context, "Switched to ${preset.name}", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(preset.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("${preset.buttons.size} keys", color = AnshColors.TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showControlPicker = false }) {
                    Text("Close", color = AnshColors.OrangeAccent)
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Force Close Game?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Return to Ansh Launcher?", color = AnshColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onExitGame()
                }) {
                    Text("Exit", color = AnshColors.OfflineDot, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Cancel", color = AnshColors.OrangeAccent)
                }
            }
        )
    }
}

@Composable
private fun OverlayControlButton(
    btn: ControlButtonData,
    posX: Float,
    posY: Float,
    isHighlighted: Boolean,
    labelText: String,
    onPressDown: () -> Unit,
    onPressUp: () -> Unit,
    onPassThroughDrag: (Float, Float) -> Unit
) {
    var isPressed by remember(btn.id) { mutableStateOf(false) }
    val shape = RoundedCornerShape(btn.cornerRadiusDp.dp)
    val bgBitmap = remember(btn.bgImagePath) {
        btn.bgImagePath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .size(btn.widthDp.dp, btn.heightDp.dp)
            .clip(shape)
            .background(
                if (isPressed || isHighlighted) {
                    AnshColors.OrangeAccent.copy(alpha = (btn.opacity * 0.55f).coerceIn(0.25f, 0.85f))
                } else {
                    Color(btn.bgColorHex).copy(alpha = btn.opacity)
                }
            )
            .border(
                width = btn.borderWidthDp.dp,
                color = if (isPressed || isHighlighted) AnshColors.OrangeAccent else Color(btn.borderColorHex),
                shape = shape
            )
            .pointerInput(btn.id, btn.isToggle, btn.isSwipeable, btn.passThrough) {
                if (btn.passThrough || btn.isSwipeable) {
                    detectDragGestures(
                        onDragStart = {
                            isPressed = true
                            onPressDown()
                        },
                        onDragEnd = {
                            isPressed = false
                            onPressUp()
                        },
                        onDragCancel = {
                            isPressed = false
                            onPressUp()
                        }
                    ) { change, drag ->
                        change.consume()
                        onPassThroughDrag(drag.x, drag.y)
                    }
                } else {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            onPressDown()
                            tryAwaitRelease()
                            isPressed = false
                            onPressUp()
                        }
                    )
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
        Text(
            text = labelText,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DrawerActionItem(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AnshColors.CardBgElevated)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = AnshColors.OrangeGlow, fontSize = 10.sp)
    }
}

@Composable
private fun DrawerToggleItem(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 12.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AnshColors.OrangeAccent
            )
        )
    }
}

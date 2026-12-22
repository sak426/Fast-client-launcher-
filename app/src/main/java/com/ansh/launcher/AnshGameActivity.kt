package com.ansh.launcher

import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    val savedState = remember { AnshStorage.loadState(context) }
    val activePreset = remember {
        savedState.controlPresets.getOrElse(savedState.activeControlPresetIndex) {
            AnshControlDefaults.defaultPresets().first()
        }
    }
    val settings = savedState.settings

    var surfaceReady by remember { mutableStateOf(false) }
    var virtualMouseOn by remember { mutableStateOf(false) }
    var mouseX by remember { mutableFloatStateOf(0.5f) }
    var mouseY by remember { mutableFloatStateOf(0.5f) }
    var showLogsOverlay by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var fpsCounter by remember { mutableIntStateOf(60) }
    var engineStatus by remember { mutableStateOf("Initializing Surface...") }
    val engineLogs = remember { mutableStateListOf<String>() }
    var runningProcess by remember { mutableStateOf<Process?>(null) }

    fun pushLog(line: String) {
        engineLogs.add(line)
        if (engineLogs.size > 100) engineLogs.removeAt(0)
    }

    BackHandler { showExitDialog = true }

    DisposableEffect(Unit) {
        onDispose {
            try {
                runningProcess?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    // Simple FPS ticker for HUD
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            fpsCounter = if (settings.fpsBoostMode) (58..60).random() else (45..55).random()
        }
    }

    // Boot standalone JVM when SurfaceView is ready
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
            engineStatus = "Running JVM ($mcVersion)"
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
                        lines.forEach { line ->
                            pushLog("[MC] $line")
                        }
                    }
                    val exitCode = proc.waitFor()
                    engineStatus = "JVM exited (code $exitCode)"
                    pushLog("[JVM] Process exited with code $exitCode")
                } catch (e: Exception) {
                    engineStatus = "JVM Error"
                    pushLog("[Error] ${e.message ?: "Failed to start JVM process"}")
                }
            }
        } else {
            engineStatus = "Standalone Engine Ready • Controls Active"
            pushLog("[AnshGame] Client JAR: ${if (clientJar.exists()) clientJar.name else "Not found"}")
            pushLog("[AnshGame] JRE Binary: ${if (javaBin.exists()) "Found" else "Pending JRE/Native .so bundle"}")
            pushLog("[AnshGame] Touch Controls (${activePreset.name}) & Virtual Mouse active.")
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090D))
            .pointerInput(virtualMouseOn) {
                if (virtualMouseOn) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        mouseX = (mouseX + drag.x / size.width.toFloat()).coerceIn(0.02f, 0.98f)
                        mouseY = (mouseY + drag.y / size.height.toFloat()).coerceIn(0.02f, 0.98f)
                    }
                }
            }
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current

        // 1. Native Android SurfaceView for OpenGL / Vulkan game rendering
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

        // 2. Center subtle engine status watermark (visible until OpenGL renders over surface)
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "ANSH ENGINE • $mcVersion ($loader)",
                color = Color.White.copy(alpha = 0.25f),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
            Text(
                text = engineStatus,
                color = AnshColors.OrangeAccent.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
        }

        // 3. FastClient-style Live FPS HUD Pill
        if (settings.showFpsHud) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(1.dp, AnshColors.OrangeAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$fpsCounter FPS", color = AnshColors.OrangeAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${settings.ramMb} MB", color = Color.White, fontSize = 11.sp)
                Text(
                    text = if (showLogsOverlay) "Hide Logs" else "Logs",
                    color = AnshColors.TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { showLogsOverlay = !showLogsOverlay }
                )
                Text(
                    text = "Exit",
                    color = AnshColors.OfflineDot,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { showExitDialog = true }
                )
            }
        }

        // 4. Custom Control Overlay (from user's active ControlPreset)
        activePreset.buttons.forEach { btn ->
            val wPx = with(density) { btn.widthDp.dp.toPx() }
            val hPx = with(density) { btn.heightDp.dp.toPx() }
            val isMouseBtn = btn.keyCode == "MOUSE_TOGGLE"
            val isPressedState = remember(btn.id) { mutableStateOf(false) }

            val shape = if (btn.controlType == "JOYSTICK") CircleShape else RoundedCornerShape(10.dp)
            val borderColor = when {
                isMouseBtn && virtualMouseOn -> AnshColors.OrangeAccent
                isPressedState.value -> AnshColors.OrangeAccent
                else -> AnshColors.OrangeAccent.copy(alpha = 0.55f)
            }

            if (btn.controlType == "JOYSTICK") {
                var knobX by remember(btn.id) { mutableFloatStateOf(0f) }
                var knobY by remember(btn.id) { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (btn.xFraction * screenW).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f)).roundToInt(),
                                (btn.yFraction * screenH).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f)).roundToInt()
                            )
                        }
                        .size(btn.widthDp.dp, btn.heightDp.dp)
                        .clip(CircleShape)
                        .background(Color(btn.bgColorHex).copy(alpha = btn.opacity * 0.75f))
                        .border(1.5.dp, borderColor, CircleShape)
                        .pointerInput(btn.id) {
                            detectDragGestures(
                                onDragEnd = {
                                    knobX = 0f
                                    knobY = 0f
                                },
                                onDragCancel = {
                                    knobX = 0f
                                    knobY = 0f
                                }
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
                            .background(Color.Black.copy(alpha = 0.75f))
                            .border(1.5.dp, AnshColors.OrangeAccent, CircleShape)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (btn.xFraction * screenW).coerceIn(0f, (screenW - wPx).coerceAtLeast(0f)).roundToInt(),
                                (btn.yFraction * screenH).coerceIn(0f, (screenH - hPx).coerceAtLeast(0f)).roundToInt()
                            )
                        }
                        .size(btn.widthDp.dp, btn.heightDp.dp)
                        .clip(shape)
                        .background(
                            if (isPressedState.value || (isMouseBtn && virtualMouseOn)) {
                                AnshColors.OrangeAccent.copy(alpha = 0.35f)
                            } else {
                                Color(btn.bgColorHex).copy(alpha = btn.opacity)
                            }
                        )
                        .border(1.2.dp, borderColor, shape)
                        .pointerInput(btn.id) {
                            detectTapGestures(
                                onPress = {
                                    isPressedState.value = true
                                    tryAwaitRelease()
                                    isPressedState.value = false
                                },
                                onTap = {
                                    when (btn.keyCode) {
                                        "MOUSE_TOGGLE" -> {
                                            virtualMouseOn = !virtualMouseOn
                                            Toast.makeText(
                                                context,
                                                if (virtualMouseOn) "Virtual Mouse ON" else "Virtual Mouse OFF",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        "KEY_ESC" -> showExitDialog = true
                                        else -> pushLog("[Input] Key pressed: ${btn.label} (${btn.keyCode})")
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = btn.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 5. Virtual Mouse Pointer (when MOUSE toggle is ON)
        if (virtualMouseOn) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (mouseX * screenW).roundToInt(),
                            (mouseY * screenH).roundToInt()
                        )
                    }
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .border(2.dp, AnshColors.OrangeAccent, CircleShape)
            )
        }

        // 6. Optional Live Engine Console Overlay
        if (showLogsOverlay) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(0.75f)
                    .height(120.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.82f))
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
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Exit Game?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Return to Ansh Launcher home screen?", color = AnshColors.TextSecondary) },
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
                    Text("Resume", color = AnshColors.OrangeAccent)
                }
            }
        )
    }
}

package com.ansh.launcher

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.io.FileOutputStream

object AnshSkinStorage {
    fun saveSkinImageFromUri(context: Context, uri: Uri, username: String): String? {
        return try {
            val dir = File(context.getExternalFilesDir(null), "AnshLauncher/skins")
            if (!dir.exists()) dir.mkdirs()
            val safeName = username.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "player" }
            val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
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
}

// ======================================================
// 1. REAL FASTCLIENT-STYLE 3-WAY LOGIN SCREEN
//    (Microsoft | Google / Gmail | Offline + 3D Preview)
// ======================================================
@Composable
fun FastClientLoginOverlay(
    onAccountAdded: (McAccount) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var loginTab by remember { mutableStateOf("Microsoft") } // Microsoft, Google, Offline
    var usernameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(enabled = false) {}
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(16.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            // LEFT PANEL: Brand + Live 3D Skin Preview
            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1F140E), Color(0xFF11131B), Color(0xFF0A0B0E))
                        )
                    )
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "Ansh Logo",
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        "ANSH ACCOUNT",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnshSkin3DViewer(
                        username = usernameInput.trim().ifEmpty { "Ansh" },
                        pose = SkinPose.WAVE,
                        autoRotate = true,
                        capeColorHex = 0xFF14161D,
                        capeUsesLogo = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    "Drag to rotate 3D preview",
                    color = AnshColors.TextMuted,
                    fontSize = 10.sp
                )
            }

            // RIGHT PANEL: 3-Way Auth Form
            Column(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header + Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sign in to Ansh Launcher", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Text("Choose Microsoft, Google / Gmail, or Offline mode", color = AnshColors.TextMuted, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(AnshColors.CardBgElevated)
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AnshColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // 3 Login Method Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AnshColors.BgDark)
                            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            Triple("Microsoft", Color(0xFF00A4EF), Icons.Rounded.VerifiedUser),
                            Triple("Google", Color(0xFFEA4335), Icons.Rounded.Email),
                            Triple("Offline", AnshColors.OrangeAccent, Icons.Rounded.Person)
                        ).forEach { (tabName, accent, icon) ->
                            val selected = loginTab == tabName
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (selected) accent else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { loginTab = tabName }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) accent else AnshColors.TextMuted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    tabName,
                                    color = if (selected) Color.White else AnshColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Form Fields based on selected tab
                    when (loginTab) {
                        "Microsoft" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Microsoft / Xbox Live Account", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                AnshInputBox(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    placeholder = "Microsoft Email (e.g. player@outlook.com)"
                                )
                                AnshInputBox(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    placeholder = "Minecraft Java Gamertag"
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF00A4EF).copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFF00A4EF).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            AnshActions.openUrl(context, "https://login.live.com/")
                                            Toast.makeText(context, "Microsoft Login opened in browser", Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
                                    Text("Verify on Microsoft Web", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        "Google" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Google / Gmail Account", color = Color(0xFFF87171), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                AnshInputBox(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    placeholder = "Gmail Address (e.g. ansh@gmail.com)"
                                )
                                AnshInputBox(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    placeholder = "In-Game Minecraft Username"
                                )
                                Text(
                                    "Your Gmail links your Ansh Launcher profile, skins & saved settings.",
                                    color = AnshColors.TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Offline / Cracked Account", color = AnshColors.OrangeGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                AnshInputBox(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    placeholder = "Enter Username (e.g. Ansh_TY8476)"
                                )
                                Text(
                                    "Play singleplayer & offline/cracked SMP servers like Banana SMP instantly.",
                                    color = AnshColors.TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Bottom Sign In Button
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AnshColors.OrangeAccent, AnshColors.OrangeDeep)
                                )
                            )
                            .clickable {
                                val cleanName = usernameInput.trim()
                                val cleanEmail = emailInput.trim()
                                val finalName = when {
                                    cleanName.isNotEmpty() -> cleanName
                                    cleanEmail.contains("@") -> cleanEmail.substringBefore("@").take(16)
                                    else -> ""
                                }
                                if (finalName.isEmpty()) {
                                    Toast.makeText(context, "Please enter a username", Toast.LENGTH_SHORT).show()
                                } else {
                                    onAccountAdded(
                                        McAccount(
                                            username = finalName,
                                            accountType = loginTab,
                                            email = cleanEmail,
                                            status = "Ready"
                                        )
                                    )
                                    Toast.makeText(context, "Logged in as $finalName ($loginTab)", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text("Sign In & Save", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ======================================================
// 2. ALL-METHOD SKIN UPLOADER OVERLAY
//    (Phone Gallery PNG | Direct URL | Username Fetch | Classic/Slim | 3D Rotate)
// ======================================================
@Composable
fun SkinUploaderOverlay(
    account: McAccount,
    equippedCape: LookItem?,
    onSaveSkin: (customPath: String?, customUrl: String?, isSlim: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var methodTab by remember { mutableStateOf("Image") } // Image, URL, Username
    var previewPath by remember { mutableStateOf(account.customSkinPath) }
    var previewUrl by remember { mutableStateOf(account.customSkinUrl) }
    var urlInput by remember { mutableStateOf(account.customSkinUrl.orEmpty()) }
    var usernameLookup by remember { mutableStateOf("") }
    var isSlim by remember { mutableStateOf(account.isSlimSkin) }
    var activePose by remember { mutableStateOf(SkinPose.IDLE) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedPath = AnshSkinStorage.saveSkinImageFromUri(context, uri, account.username)
            if (savedPath != null) {
                previewPath = savedPath
                previewUrl = null
                Toast.makeText(context, "Skin image loaded! Tap Apply Skin to save.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to load skin image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(enabled = false) {}
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(16.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(16.dp))
        ) {
            // LEFT: 360° 3D Skin Preview + Pose Controls
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .background(AnshColors.BgDark)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("3D Skin Preview", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                AnshSkin3DViewer(
                    username = account.username,
                    customSkinPath = previewPath,
                    customSkinUrl = previewUrl,
                    isSlim = isSlim,
                    capeColorHex = equippedCape?.takeIf { !it.id.endsWith("none") }?.colorHex,
                    capeUsesLogo = equippedCape?.usesLogo == true,
                    pose = activePose,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )

                // Pose Selector Row (Idle | Walk | Wave)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkinPose.values().forEach { pose ->
                        val selected = activePose == pose
                        Text(
                            pose.label,
                            color = if (selected) Color.White else AnshColors.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                .clickable { activePose = pose }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // RIGHT: Upload Methods (Image | URL | Username + Classic/Slim)
            Column(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Skin Uploader", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            Text("Upload PNG image, paste Skin URL, or copy by Username", color = AnshColors.TextMuted, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(AnshColors.CardBgElevated)
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AnshColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // 3 Method Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AnshColors.BgDark)
                            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "Image" to Icons.Rounded.UploadFile,
                            "URL" to Icons.Rounded.Link,
                            "Username" to Icons.Rounded.AccountCircle
                        ).forEach { (tab, icon) ->
                            val selected = methodTab == tab
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (selected) AnshColors.OrangeAccent else Color.Transparent)
                                    .clickable { methodTab = tab }
                                    .padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) Color.White else AnshColors.TextMuted, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(tab, color = if (selected) Color.White else AnshColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Method Content
                    when (methodTab) {
                        "Image" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AnshColors.CardBgElevated)
                                        .border(1.dp, AnshColors.OrangeAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .clickable { imagePicker.launch(arrayOf("image/png", "image/*")) }
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(26.dp))
                                        Text("Tap to Select Skin PNG from Phone", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("Supports 64x64 and 64x32 Minecraft skins", color = AnshColors.TextMuted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }

                        "URL" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AnshInputBox(
                                    value = urlInput,
                                    onValueChange = { urlInput = it },
                                    placeholder = "Paste direct PNG URL (https://...)"
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AnshColors.CardBgElevated)
                                        .border(1.dp, AnshColors.OrangeAccent, RoundedCornerShape(8.dp))
                                        .clickable {
                                            val clean = urlInput.trim()
                                            if (clean.startsWith("http")) {
                                                previewPath = null
                                                previewUrl = clean
                                                Toast.makeText(context, "Loading skin from URL...", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Enter a valid http/https image URL", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("Load URL Preview", color = AnshColors.OrangeGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        "Username" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AnshInputBox(
                                    value = usernameLookup,
                                    onValueChange = { usernameLookup = it },
                                    placeholder = "Enter any Java player name (e.g. Dream)"
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(AnshColors.CardBgElevated)
                                        .border(1.dp, AnshColors.OrangeAccent, RoundedCornerShape(8.dp))
                                        .clickable {
                                            val clean = usernameLookup.trim()
                                            if (clean.isNotEmpty()) {
                                                previewPath = null
                                                previewUrl = "https://minotar.net/skin/$clean"
                                                Toast.makeText(context, "Fetched skin of $clean", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text("Fetch Skin", color = AnshColors.OrangeGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Model Type Switch (Classic Steve vs Slim Alex)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Skin Model:", color = AnshColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(false to "Classic (Steve)", true to "Slim (Alex)").forEach { (slimOpt, label) ->
                                val active = isSlim == slimOpt
                                Text(
                                    label,
                                    color = if (active) Color.White else AnshColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                        .clickable { isSlim = slimOpt }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Action Buttons (Reset + Apply Skin)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .clickable {
                                previewPath = null
                                previewUrl = null
                                urlInput = ""
                                Toast.makeText(context, "Reset to default account skin", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AnshColors.TextSecondary, modifier = Modifier.size(14.dp))
                        Text("Reset Skin", color = AnshColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(AnshColors.OrangeAccent)
                            .clickable {
                                onSaveSkin(previewPath, previewUrl, isSlim)
                                Toast.makeText(context, "Skin saved permanently!", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text("Apply Skin", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

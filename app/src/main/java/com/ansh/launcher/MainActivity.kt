package com.ansh.launcher

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AnshColors.OrangeAccent,
                    background = AnshColors.BgDark,
                    surface = AnshColors.CardBg,
                    onPrimary = Color.White,
                    onBackground = AnshColors.TextPrimary,
                    onSurface = AnshColors.TextPrimary
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = AnshColors.BgDark
                ) {
                    AnshLauncherApp()
                }
            }
        }
    }
}

// FastClient-style small Ansh Launcher logo badge next to username
@Composable
fun AnshUserBadgeName(
    username: String,
    fontSize: TextUnit = 13.sp,
    logoSize: Dp = 15.dp,
    textColor: Color = Color.White,
    fontWeight: FontWeight = FontWeight.Bold
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo),
            contentDescription = "Ansh Badge",
            modifier = Modifier
                .size(logoSize)
                .clip(RoundedCornerShape(3.dp)),
            contentScale = ContentScale.Crop
        )
        Text(
            text = username,
            color = textColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AnshLauncherApp() {
    val context = LocalContext.current
    val initialState = remember { AnshStorage.loadState(context) }

    var currentTab by remember { mutableStateOf(NavTab.PLAY) }

    val accounts = remember { mutableStateListOf<McAccount>().apply { addAll(initialState.accounts) } }
    var activeAccountIndex by remember { mutableIntStateOf(initialState.activeAccountIndex) }
    val activeAccount = accounts.getOrElse(activeAccountIndex) { AnshDefaults.defaultAccounts.first() }

    val profiles = remember { mutableStateListOf<McProfile>().apply { addAll(initialState.profiles) } }
    var activeProfileIndex by remember { mutableIntStateOf(initialState.activeProfileIndex) }
    val activeProfile = profiles.getOrElse(activeProfileIndex) { AnshDefaults.defaultProfiles.first() }

    var mcVersions by remember { mutableStateOf(AnshDefaults.fallbackVersions) }
    val servers = remember { mutableStateListOf<McServer>().apply { addAll(initialState.servers) } }
    val friends = remember { mutableStateListOf<FriendStatus>().apply { addAll(initialState.friends) } }
    val chatMessages = remember { mutableStateListOf<ChatMessage>().apply { addAll(initialState.chatMessages) } }

    var equippedCapeId by remember { mutableStateOf(initialState.equippedCapeId) }
    var equippedCosmeticId by remember { mutableStateOf(initialState.equippedCosmeticId) }
    var equippedSkinId by remember { mutableStateOf(initialState.equippedSkinId) }

    var settings by remember { mutableStateOf(initialState.settings) }
    var sessionsCount by remember { mutableIntStateOf(initialState.sessionsCount) }
    var launchBannerText by remember { mutableStateOf<String?>(null) }

    val controlPresets = remember { mutableStateListOf<ControlPreset>().apply { addAll(initialState.controlPresets) } }
    var activeControlPresetIndex by remember { mutableIntStateOf(initialState.activeControlPresetIndex) }
    val activeControlPreset = controlPresets.getOrElse(activeControlPresetIndex) { AnshControlDefaults.defaultPresets().first() }

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var showAddServerDialog by remember { mutableStateOf(false) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showGameDirDialog by remember { mutableStateOf(false) }
    var showCustomControlsDialog by remember { mutableStateOf(false) }
    var showControlEditor by remember { mutableStateOf(false) }

    // AUTOMATIC PERMANENT SAVE: Never resets even if app is swiped from background
    LaunchedEffect(Unit) {
        snapshotFlow {
            AnshSavedState(
                accounts = accounts.toList(),
                activeAccountIndex = activeAccountIndex,
                profiles = profiles.toList(),
                activeProfileIndex = activeProfileIndex,
                servers = servers.toList(),
                friends = friends.toList(),
                chatMessages = chatMessages.toList(),
                equippedCapeId = equippedCapeId,
                equippedCosmeticId = equippedCosmeticId,
                equippedSkinId = equippedSkinId,
                settings = settings,
                sessionsCount = sessionsCount,
                controlPresets = controlPresets.toList(),
                activeControlPresetIndex = activeControlPresetIndex
            )
        }.collect { latestState ->
            AnshStorage.saveState(context, latestState)
        }
    }

    // Fetch live Mojang versions & sync bundled Ansh Sodium FPS mod
    LaunchedEffect(Unit) {
        mcVersions = AnshNetwork.fetchMinecraftVersions()
        AnshActions.syncBundledFpsMod(context, activeProfile)
    }

    // FULLSCREEN BLACK SCREEN CONTROL EDITOR (Mojo / MJ Launcher style)
    if (showControlEditor) {
        BlackScreenControlEditor(
            preset = activeControlPreset,
            onSavePreset = { updated ->
                if (activeControlPresetIndex in controlPresets.indices) {
                    controlPresets[activeControlPresetIndex] = updated
                }
            },
            onExit = { showControlEditor = false }
        )
        return
    }

    fun launchCurrentProfile(serverAddress: String? = null) {
        sessionsCount += 1
        val msg = AnshActions.prepareAndLaunchProfile(context, activeProfile, activeAccount, settings)
        launchBannerText = if (serverAddress != null) {
            "Server: $serverAddress • $msg"
        } else {
            msg
        }
        Toast.makeText(context, launchBannerText, Toast.LENGTH_LONG).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnshColors.BgDark)
    ) {
        AnshTopBar(
            activeAccount = activeAccount,
            accounts = accounts,
            onSelectAccount = { idx -> activeAccountIndex = idx },
            onAddAccountClick = { showAddAccountDialog = true },
            onStatsClick = { currentTab = NavTab.STATS },
            onDiscordClick = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AnshColors.BorderSubtle)
        )

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnshSidebar(
                currentTab = currentTab,
                onTabSelected = { currentTab = it }
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(AnshColors.BorderSubtle)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(AnshColors.BgDark)
                    .padding(12.dp)
            ) {
                when (currentTab) {
                    NavTab.PLAY -> PlayHomeScreen(
                        activeAccount = activeAccount,
                        profiles = profiles,
                        activeProfileIndex = activeProfileIndex,
                        onSelectProfile = { activeProfileIndex = it },
                        equippedCape = AnshDefaults.defaultLooks.firstOrNull { it.id == equippedCapeId },
                        friends = friends,
                        servers = servers,
                        launchBannerText = launchBannerText,
                        onAddAccountClick = { showAddAccountDialog = true },
                        onAddFriendClick = { showAddFriendDialog = true },
                        onAddServerClick = { showAddServerDialog = true },
                        onPlayClick = { launchCurrentProfile() },
                        onJoinServer = { srv -> launchCurrentProfile(srv.address) },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) },
                        onOpenLooks = { currentTab = NavTab.LOOKS }
                    )

                    NavTab.PROFILES -> ProfilesScreen(
                        profiles = profiles,
                        activeProfileIndex = activeProfileIndex,
                        onSelectProfile = { activeProfileIndex = it },
                        onCustomControlsClick = { showCustomControlsDialog = true },
                        onEditControlClick = { showControlEditor = true },
                        onOpenGameDirClick = {
                            AnshActions.syncBundledFpsMod(context, activeProfile)
                            showGameDirDialog = true
                        },
                        onCreateProfileClick = { showCreateProfileDialog = true },
                        onToggleMod = { profIdx, modIdx ->
                            val prof = profiles[profIdx]
                            val updatedMods = prof.mods.toMutableList()
                            val target = updatedMods[modIdx]
                            updatedMods[modIdx] = target.copy(enabled = !target.enabled)
                            val updatedProf = prof.copy(mods = updatedMods)
                            profiles[profIdx] = updatedProf
                            AnshActions.syncBundledFpsMod(context, updatedProf)
                        },
                        onLaunchProfile = { launchCurrentProfile() }
                    )

                    NavTab.EXPLORE -> ExploreScreen(
                        activeProfile = activeProfile,
                        onInstallToggle = { mod ->
                            val currentMods = activeProfile.mods.toMutableList()
                            val existingIndex = currentMods.indexOfFirst { it.name.equals(mod.title, ignoreCase = true) }
                            if (existingIndex >= 0) {
                                currentMods.removeAt(existingIndex)
                                Toast.makeText(context, "Removed ${mod.title}", Toast.LENGTH_SHORT).show()
                            } else {
                                currentMods.add(ProfileMod(mod.title, activeProfile.mcVersion, true))
                                Toast.makeText(context, "Added ${mod.title} to ${activeProfile.name}", Toast.LENGTH_SHORT).show()
                            }
                            profiles[activeProfileIndex] = activeProfile.copy(mods = currentMods)
                        }
                    )

                    NavTab.CHAT -> ChatScreen(
                        activeAccount = activeAccount,
                        friends = friends,
                        messages = chatMessages,
                        onAddFriendClick = { showAddFriendDialog = true },
                        onSendMessage = { text ->
                            if (text.isNotBlank()) {
                                chatMessages.add(ChatMessage(activeAccount.username, text.trim(), "Now", true))
                            }
                        },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
                    )

                    NavTab.LOOKS -> LooksScreen(
                        activeAccount = activeAccount,
                        equippedCapeId = equippedCapeId,
                        equippedCosmeticId = equippedCosmeticId,
                        equippedSkinId = equippedSkinId,
                        onEquipLook = { item ->
                            when (item.category) {
                                "Capes" -> equippedCapeId = item.id
                                "Cosmetics" -> equippedCosmeticId = item.id
                                "Skins" -> equippedSkinId = item.id
                            }
                            Toast.makeText(context, "Equipped ${item.name}", Toast.LENGTH_SHORT).show()
                        },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
                    )

                    NavTab.SERVERS -> ServersScreen(
                        servers = servers,
                        onAddServerClick = { showAddServerDialog = true },
                        onDeleteServer = { srv -> servers.remove(srv) },
                        onJoinServer = { srv -> launchCurrentProfile(srv.address) },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
                    )

                    NavTab.STATS -> StatisticsScreen(
                        activeAccount = activeAccount,
                        sessionsPlayed = sessionsCount,
                        profilesCount = profiles.size,
                        serversCount = servers.size
                    )

                    NavTab.STORE -> StoreScreen(
                        onClaimDiscordCape = {
                            equippedCapeId = "cape_discord"
                            AnshActions.openUrl(context, AnshConfig.DISCORD_URL)
                        },
                        onEquipAnshCape = {
                            equippedCapeId = "cape_ansh"
                            currentTab = NavTab.LOOKS
                        }
                    )

                    NavTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onSettingsChange = { settings = it },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
                    )
                }
            }
        }
    }

    // DIALOG: CUSTOM GAME CONTROLS
    if (showCustomControlsDialog) {
        CustomControlsDialog(
            presets = controlPresets,
            activePresetIndex = activeControlPresetIndex,
            onSelectPreset = { idx -> activeControlPresetIndex = idx },
            onAddPreset = { preset ->
                controlPresets.add(preset)
                activeControlPresetIndex = controlPresets.lastIndex
            },
            onDeletePreset = { idx ->
                if (controlPresets.size > 1 && idx in controlPresets.indices) {
                    controlPresets.removeAt(idx)
                    activeControlPresetIndex = activeControlPresetIndex.coerceIn(0, controlPresets.lastIndex)
                }
            },
            onOpenEditor = { showControlEditor = true },
            onDismiss = { showCustomControlsDialog = false }
        )
    }

    // DIALOG: OPEN GAME DIRECTORY
    if (showGameDirDialog) {
        GameDirectoryDialog(
            profile = activeProfile,
            onDismiss = { showGameDirDialog = false }
        )
    }

    // DIALOG: ADD ACCOUNT
    if (showAddAccountDialog) {
        var nameInput by remember { mutableStateOf("") }
        var isMicrosoft by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            containerColor = AnshColors.CardBg,
            title = {
                Text("Add Minecraft Account", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your Minecraft username (Offline / Microsoft):",
                        color = AnshColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    AnshInputBox(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = "Username (e.g. Ansh_TY8476)"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = isMicrosoft,
                            onCheckedChange = { isMicrosoft = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = AnshColors.OrangeAccent
                            )
                        )
                        Text(
                            if (isMicrosoft) "Microsoft Account" else "Offline Account",
                            color = AnshColors.TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = nameInput.trim()
                        if (clean.isNotEmpty()) {
                            accounts.add(McAccount(clean, isMicrosoft, "Ready"))
                            activeAccountIndex = accounts.lastIndex
                            showAddAccountDialog = false
                        }
                    }
                ) {
                    Text("Add Account", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccountDialog = false }) {
                    Text("Cancel", color = AnshColors.TextSecondary)
                }
            }
        )
    }

    // DIALOG: ADD FRIEND
    if (showAddFriendDialog) {
        var friendName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddFriendDialog = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Add Friend", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your friend's Minecraft username:", color = AnshColors.TextSecondary, fontSize = 12.sp)
                    AnshInputBox(value = friendName, onValueChange = { friendName = it }, placeholder = "Friend username")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = friendName.trim()
                        if (clean.isNotEmpty()) {
                            friends.add(FriendStatus(clean, "Added Friend", true))
                            showAddFriendDialog = false
                        }
                    }
                ) {
                    Text("Add", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFriendDialog = false }) {
                    Text("Cancel", color = AnshColors.TextSecondary)
                }
            }
        )
    }

    // DIALOG: CREATE PROFILE
    if (showCreateProfileDialog) {
        var profName by remember { mutableStateOf("1.21.11-Custom") }
        var selectedVersion by remember { mutableStateOf(mcVersions.firstOrNull() ?: AnshConfig.DEFAULT_MC_VERSION) }
        var selectedLoader by remember { mutableStateOf("Fabric") }
        var versionDropdownOpen by remember { mutableStateOf(false) }

        val fpsModSupported = AnshConfig.isAnshSodiumSupported(selectedVersion, selectedLoader)

        AlertDialog(
            onDismissRequest = { showCreateProfileDialog = false },
            containerColor = AnshColors.CardBg,
            title = {
                Text("Create New Profile", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnshInputBox(
                        value = profName,
                        onValueChange = { profName = it },
                        placeholder = "Profile Name"
                    )

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AnshColors.CardBgElevated)
                                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { versionDropdownOpen = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Version: $selectedVersion", color = AnshColors.TextPrimary, fontSize = 13.sp)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = AnshColors.TextSecondary)
                        }
                        DropdownMenu(
                            expanded = versionDropdownOpen,
                            onDismissRequest = { versionDropdownOpen = false },
                            modifier = Modifier.background(AnshColors.CardBgElevated).height(220.dp)
                        ) {
                            mcVersions.forEach { ver ->
                                DropdownMenuItem(
                                    text = { Text(ver, color = AnshColors.TextPrimary) },
                                    onClick = {
                                        selectedVersion = ver
                                        profName = "$ver-$selectedLoader"
                                        versionDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Fabric", "Vanilla", "Forge").forEach { loader ->
                            val isSelected = selectedLoader == loader
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                    .clickable {
                                        selectedLoader = loader
                                        profName = "$selectedVersion-$loader"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    loader,
                                    color = if (isSelected) Color.White else AnshColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Text(
                        text = if (fpsModSupported) {
                            "✓ Ansh Sodium FPS Mod auto-enabled (1.21 - 1.21.11)"
                        } else {
                            "Note: Ansh Sodium FPS Mod only supports Fabric 1.21 - 1.21.11"
                        },
                        color = if (fpsModSupported) AnshColors.GreenInstalled else AnshColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalName = profName.trim().ifEmpty { "$selectedVersion-$selectedLoader" }
                        val initialMods = if (fpsModSupported) {
                            listOf(
                                ProfileMod(
                                    name = "Ansh Sodium (FPS Boost)",
                                    version = "1.21 - 1.21.11",
                                    enabled = true,
                                    isBundledFpsMod = true
                                )
                            )
                        } else {
                            emptyList()
                        }
                        val newProfile = McProfile(
                            id = "p_${System.currentTimeMillis()}",
                            name = finalName,
                            mcVersion = selectedVersion,
                            loader = selectedLoader,
                            mods = initialMods
                        )
                        profiles.add(newProfile)
                        activeProfileIndex = profiles.lastIndex
                        AnshActions.syncBundledFpsMod(context, newProfile)
                        showCreateProfileDialog = false
                    }
                ) {
                    Text("Create", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateProfileDialog = false }) {
                    Text("Cancel", color = AnshColors.TextSecondary)
                }
            }
        )
    }

    // DIALOG: ADD SERVER
    if (showAddServerDialog) {
        var srvName by remember { mutableStateOf("") }
        var srvIp by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddServerDialog = false },
            containerColor = AnshColors.CardBg,
            title = { Text("Add Server", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnshInputBox(value = srvName, onValueChange = { srvName = it }, placeholder = "Server Name (e.g. My SMP)")
                    AnshInputBox(value = srvIp, onValueChange = { srvIp = it }, placeholder = "Server IP (e.g. play.example.net)")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (srvName.isNotBlank() && srvIp.isNotBlank()) {
                            servers.add(McServer(srvName.trim(), srvIp.trim(), "Custom", 0xFFFF7A1A))
                            showAddServerDialog = false
                        }
                    }
                ) {
                    Text("Save Server", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddServerDialog = false }) {
                    Text("Cancel", color = AnshColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
fun GameDirectoryDialog(
    profile: McProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val baseDir = remember(profile.id) { AnshActions.getProfileDir(context, profile) }
    var activeSubfolder by remember { mutableStateOf("mods") }
    var refreshTick by remember { mutableIntStateOf(0) }

    val currentDir = File(baseDir, activeSubfolder)
    val filesList = remember(activeSubfolder, refreshTick, profile.id) {
        currentDir.listFiles()?.sortedBy { it.name.lowercase() } ?: emptyList()
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val copiedName = AnshActions.importFileToSubfolder(context, uri, currentDir)
            if (copiedName != null) {
                Toast.makeText(context, "Added '$copiedName' to $activeSubfolder/", Toast.LENGTH_SHORT).show()
                refreshTick++
            } else {
                Toast.makeText(context, "Failed to import file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AnshColors.CardBg,
        title = {
            Column {
                Text("Game Directory • ${profile.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(baseDir.absolutePath, color = AnshColors.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("mods", "resourcepacks", "shaderpacks", "saves").forEach { folder ->
                        val selected = activeSubfolder == folder
                        Text(
                            text = folder,
                            color = if (selected) Color.White else AnshColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                .clickable { activeSubfolder = folder }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AnshColors.BgDark)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    if (filesList.isEmpty()) {
                        Text(
                            "Folder '$activeSubfolder/' is empty.\nTap 'Import File' to add mods or packs.",
                            color = AnshColors.TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(filesList) { file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(AnshColors.CardBgElevated)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        file.name,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = AnshColors.OfflineDot,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                file.delete()
                                                refreshTick++
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.OrangeAccent)
                            .clickable { filePicker.launch(arrayOf("*/*")) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Import File", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable {
                                val opened = AnshActions.openExternalFileManager(context, currentDir)
                                if (!opened) {
                                    Toast.makeText(context, "Folder Path: ${currentDir.absolutePath}", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = AnshColors.TextPrimary, modifier = Modifier.size(15.dp))
                        Text("Files App", color = AnshColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun AnshTopBar(
    activeAccount: McAccount,
    accounts: List<McAccount>,
    onSelectAccount: (Int) -> Unit,
    onAddAccountClick: () -> Unit,
    onStatsClick: () -> Unit,
    onDiscordClick: () -> Unit
) {
    var accountMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(AnshColors.TopBarBg)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Ansh Logo",
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = AnshConfig.APP_NAME,
                color = AnshColors.TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                letterSpacing = 1.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.DiscordBlurple.copy(alpha = 0.2f))
                    .border(1.dp, AnshColors.DiscordBlurple.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .clickable { onDiscordClick() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color(0xFF99AAB5), modifier = Modifier.size(14.dp))
                Text("Discord", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                    .clickable { onStatsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = AnshColors.TextSecondary, modifier = Modifier.size(17.dp))
            }

            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { accountMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AsyncImage(
                        model = activeAccount.headUrl,
                        contentDescription = activeAccount.username,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(AnshColors.CardBgElevated),
                        contentScale = ContentScale.Crop
                    )
                    AnshUserBadgeName(
                        username = activeAccount.username,
                        fontSize = 12.sp,
                        logoSize = 13.dp,
                        textColor = AnshColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = AnshColors.TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }

                DropdownMenu(
                    expanded = accountMenuOpen,
                    onDismissRequest = { accountMenuOpen = false },
                    modifier = Modifier.background(AnshColors.CardBgElevated)
                ) {
                    accounts.forEachIndexed { idx, acc ->
                        DropdownMenuItem(
                            text = {
                                AnshUserBadgeName(
                                    username = "${acc.username} (${if (acc.isMicrosoft) "MS" else "Offline"})",
                                    fontSize = 12.sp,
                                    logoSize = 13.dp,
                                    textColor = AnshColors.TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            onClick = {
                                onSelectAccount(idx)
                                accountMenuOpen = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text("+ Add New Account", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        },
                        onClick = {
                            accountMenuOpen = false
                            onAddAccountClick()
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                    .clickable { onStatsClick() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.BarChart, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(15.dp))
                Text("Stats", color = AnshColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun AnshSidebar(
    currentTab: NavTab,
    onTabSelected: (NavTab) -> Unit
) {
    val topItems = listOf(
        NavTab.PLAY to Icons.Rounded.SportsEsports,
        NavTab.PROFILES to Icons.Rounded.GridView,
        NavTab.EXPLORE to Icons.Rounded.Explore,
        NavTab.CHAT to Icons.Rounded.ChatBubble,
        NavTab.LOOKS to Icons.Rounded.Checkroom,
        NavTab.SERVERS to Icons.Rounded.Dns
    )
    val bottomItems = listOf(
        NavTab.STORE to Icons.Rounded.ShoppingCart,
        NavTab.SETTINGS to Icons.Rounded.Settings
    )

    Column(
        modifier = Modifier
            .width(74.dp)
            .fillMaxHeight()
            .background(AnshColors.SidebarBg)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            topItems.forEach { (tab, icon) ->
                SidebarNavButton(
                    label = tab.label,
                    icon = icon,
                    selected = currentTab == tab,
                    onClick = { onTabSelected(tab) }
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            bottomItems.forEach { (tab, icon) ->
                SidebarNavButton(
                    label = tab.label,
                    icon = icon,
                    selected = currentTab == tab,
                    onClick = { onTabSelected(tab) }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AnshConfig.APP_VERSION,
                color = AnshColors.TextMuted,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
fun SidebarNavButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AnshColors.CardBgElevated else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) AnshColors.BorderSubtle else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 7.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else AnshColors.TextSecondary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (selected) Color.White else AnshColors.TextMuted,
            fontSize = 8.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ==========================================
// 1. PLAY HOME SCREEN
// ==========================================
@Composable
fun PlayHomeScreen(
    activeAccount: McAccount,
    profiles: List<McProfile>,
    activeProfileIndex: Int,
    onSelectProfile: (Int) -> Unit,
    equippedCape: LookItem?,
    friends: List<FriendStatus>,
    servers: List<McServer>,
    launchBannerText: String?,
    onAddAccountClick: () -> Unit,
    onAddFriendClick: () -> Unit,
    onAddServerClick: () -> Unit,
    onPlayClick: () -> Unit,
    onJoinServer: (McServer) -> Unit,
    onOpenDiscord: () -> Unit,
    onOpenLooks: () -> Unit
) {
    val activeProfile = profiles.getOrElse(activeProfileIndex) { profiles.first() }
    var profileMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1.9f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1E1410),
                            Color(0xFF141219),
                            Color(0xFF0C0D12)
                        )
                    )
                )
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.CardBg.copy(alpha = 0.85f))
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                    .clickable { onOpenLooks() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    "Cape: ${equippedCape?.name ?: "None"}",
                    color = AnshColors.OrangeGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                AddAccountGhostSlot(onClick = onAddAccountClick)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, AnshColors.OrangeAccent.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        AnshUserBadgeName(
                            username = activeAccount.username,
                            fontSize = 13.sp,
                            logoSize = 15.dp,
                            textColor = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AsyncImage(
                        model = activeAccount.bodyUrl,
                        contentDescription = activeAccount.username,
                        modifier = Modifier.height(145.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                AddAccountGhostSlot(onClick = onAddAccountClick)
            }

            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { profileMenuExpanded = true }
                            .padding(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activeProfile.name,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = AnshColors.TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "${activeProfile.mcVersion} • ${activeProfile.loader} (${activeProfile.mods.count { it.enabled }} mods)",
                            color = AnshColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    DropdownMenu(
                        expanded = profileMenuExpanded,
                        onDismissRequest = { profileMenuExpanded = false },
                        modifier = Modifier.background(AnshColors.CardBgElevated)
                    ) {
                        profiles.forEachIndexed { index, prof ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${prof.name} (${prof.mcVersion} ${prof.loader})",
                                        color = AnshColors.TextPrimary,
                                        fontSize = 12.sp
                                    )
                                },
                                onClick = {
                                    onSelectProfile(index)
                                    profileMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AnshColors.OrangeAccent, AnshColors.OrangeDeep)
                                )
                            )
                            .clickable { onPlayClick() }
                            .padding(horizontal = 30.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Play",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }

                    if (launchBannerText != null) {
                        Text(
                            text = launchBannerText,
                            color = AnshColors.GreenInstalled,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(210.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(14.dp))
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FRIENDS (${friends.size})", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "+ Add",
                    color = AnshColors.OrangeAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onAddFriendClick() }
                )
            }

            if (friends.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .clickable { onAddFriendClick() }
                        .padding(10.dp)
                ) {
                    Text(
                        "No friends yet. Tap + Add to add your friends.",
                        color = AnshColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
            } else {
                friends.forEach { friend ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AsyncImage(
                            model = friend.headUrl,
                            contentDescription = friend.name,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(AnshColors.BgDark),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.name, color = AnshColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(friend.activity, color = AnshColors.TextMuted, fontSize = 10.sp, maxLines = 1)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SERVERS", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "+ Add",
                    color = AnshColors.OrangeAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onAddServerClick() }
                )
            }

            servers.take(4).forEach { server ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .clickable { onJoinServer(server) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(server.accentHex).copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                server.name.take(1).uppercase(),
                                color = Color(server.accentHex),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                        Column {
                            Text(server.name, color = AnshColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(server.address, color = AnshColors.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Join", tint = AnshColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            Text("DISCORD", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF282F66), Color(0xFF1A1D36))
                        )
                    )
                    .border(1.dp, AnshColors.DiscordBlurple.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable { onOpenDiscord() }
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discord Cape", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("Join Ansh Discord Server", color = Color(0xFFD1D5DB), fontSize = 10.sp)
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun AddAccountGhostSlot(onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp)
    ) {
        Text("Add Account", color = AnshColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(AnshColors.CardBgElevated.copy(alpha = 0.75f))
                .border(1.dp, AnshColors.BorderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Account", tint = AnshColors.TextPrimary, modifier = Modifier.size(24.dp))
        }
    }
}

// ==========================================
// 2. PROFILES SCREEN (Custom Controls | Edit Control | Open Game Directory | + New Profile)
// ==========================================
@Composable
fun ProfilesScreen(
    profiles: List<McProfile>,
    activeProfileIndex: Int,
    onSelectProfile: (Int) -> Unit,
    onCustomControlsClick: () -> Unit,
    onEditControlClick: () -> Unit,
    onOpenGameDirClick: () -> Unit,
    onCreateProfileClick: () -> Unit,
    onToggleMod: (Int, Int) -> Unit,
    onLaunchProfile: () -> Unit
) {
    val selected = profiles.getOrElse(activeProfileIndex) { profiles.first() }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Profiles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Custom Game Controls (left of Open Game Directory)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { onCustomControlsClick() }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = AnshColors.OrangeGlow, modifier = Modifier.size(14.dp))
                    Text("Custom Controls", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                // 2. Edit Control (Right next to Custom Controls -> Pure Black Screen Editor)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.OrangeAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .clickable { onEditControlClick() }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(14.dp))
                    Text("Edit Control", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                // 3. Open Game Directory (left of + New Profile)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { onOpenGameDirClick() }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = AnshColors.OrangeGlow, modifier = Modifier.size(14.dp))
                    Text("Open Game Directory", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                // 4. + New Profile
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.OrangeAccent)
                        .clickable { onCreateProfileClick() }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text("New Profile", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(profiles.indices.toList()) { idx ->
                    val prof = profiles[idx]
                    val isSelected = idx == activeProfileIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) AnshColors.CardBgElevated else AnshColors.CardBg)
                            .border(
                                1.dp,
                                if (isSelected) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectProfile(idx) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(prof.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${prof.mcVersion} • ${prof.loader} • ${prof.mods.size} mods", color = AnshColors.TextSecondary, fontSize = 11.sp)
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = AnshColors.OrangeAccent)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${selected.name} Mods", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Toggle installed mods ON or OFF", color = AnshColors.TextMuted, fontSize = 11.sp)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.OrangeAccent)
                            .clickable { onLaunchProfile() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Launch", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                if (selected.mods.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No mods in this profile yet. Use Explore or Open Game Directory to add mods.",
                            color = AnshColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selected.mods.indices.toList()) { mIdx ->
                            val mod = selected.mods[mIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AnshColors.CardBgElevated)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(mod.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        if (mod.isBundledFpsMod) "Built-in FPS Mod (${mod.version})" else "v${mod.version}",
                                        color = if (mod.isBundledFpsMod) AnshColors.OrangeGlow else AnshColors.TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                Switch(
                                    checked = mod.enabled,
                                    onCheckedChange = { onToggleMod(activeProfileIndex, mIdx) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = AnshColors.OrangeAccent
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. EXPLORE SCREEN
// ==========================================
@Composable
fun ExploreScreen(
    activeProfile: McProfile,
    onInstallToggle: (ModrinthProject) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var projectType by remember { mutableStateOf("mod") }
    var onlyInstalled by remember { mutableStateOf(false) }
    var modsList by remember { mutableStateOf<List<ModrinthProject>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val installedNames = activeProfile.mods.map { it.name.lowercase() }.toSet()

    fun triggerSearch() {
        scope.launch {
            isLoading = true
            modsList = AnshNetwork.searchModrinth(query, projectType)
            isLoading = false
        }
    }

    LaunchedEffect(projectType) {
        triggerSearch()
    }

    val visibleList = modsList.filter { item ->
        !onlyInstalled || installedNames.contains(item.title.lowercase())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Explore", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AnshColors.TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(AnshColors.OrangeAccent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Search mods on Modrinth...", color = AnshColors.TextMuted, fontSize = 12.sp)
                            inner()
                        }
                    )
                    Text(
                        text = if (isLoading) "..." else "Go",
                        color = AnshColors.OrangeAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { triggerSearch() }
                            .padding(horizontal = 6.dp)
                    )
                }

                Text(
                    text = activeProfile.name,
                    color = AnshColors.OrangeGlow,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(2.dp)
                ) {
                    Text(
                        "Modrinth",
                        color = if (!onlyInstalled) AnshColors.GreenInstalled else AnshColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (!onlyInstalled) AnshColors.GreenBg else Color.Transparent)
                            .clickable { onlyInstalled = false }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                    Text(
                        "Installed",
                        color = if (onlyInstalled) Color.White else AnshColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (onlyInstalled) AnshColors.CardBgElevated else Color.Transparent)
                            .clickable { onlyInstalled = true }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Loading from Modrinth...", color = AnshColors.TextSecondary, fontSize = 13.sp)
                }
            } else if (visibleList.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No results found. Check internet or try another search.", color = AnshColors.TextMuted, fontSize = 12.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleList) { mod ->
                        val isInstalled = installedNames.contains(mod.title.lowercase())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AnshColors.CardBg)
                                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AnshColors.CardBgElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (mod.iconUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = mod.iconUrl,
                                        contentDescription = mod.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(20.dp))
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${AnshNetwork.formatDownloads(mod.downloads)} • ${mod.author} • ${mod.loaderText}",
                                    color = AnshColors.TextMuted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isInstalled) AnshColors.GreenBg else AnshColors.CardBgElevated)
                                    .border(
                                        1.dp,
                                        if (isInstalled) AnshColors.GreenInstalled.copy(alpha = 0.5f) else AnshColors.BorderSubtle,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onInstallToggle(mod) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (isInstalled) "✓ Installed" else "Install",
                                    color = if (isInstalled) AnshColors.GreenInstalled else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.TopBarBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "mod" to "Mods",
                "resourcepack" to "Resource Packs",
                "shader" to "Shaders",
                "modpack" to "Modpacks"
            ).forEach { (typeKey, label) ->
                val selected = projectType == typeKey
                Text(
                    text = label,
                    color = if (selected) Color.White else AnshColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) AnshColors.CardBgElevated else Color.Transparent)
                        .clickable { projectType = typeKey }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// ==========================================
// 4. LOOKS SCREEN
// ==========================================
@Composable
fun LooksScreen(
    activeAccount: McAccount,
    equippedCapeId: String,
    equippedCosmeticId: String,
    equippedSkinId: String,
    onEquipLook: (LookItem) -> Unit,
    onOpenDiscord: () -> Unit
) {
    var activeCategory by remember { mutableStateOf("Capes") }
    var showBackPreview by remember { mutableStateOf(true) }

    val itemsInCategory = AnshDefaults.defaultLooks.filter { it.category == activeCategory }
    val equippedId = when (activeCategory) {
        "Capes" -> equippedCapeId
        "Cosmetics" -> equippedCosmeticId
        else -> equippedSkinId
    }
    val equippedItem = AnshDefaults.defaultLooks.firstOrNull { it.id == equippedId }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.weight(1.8f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(activeCategory, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "+ Claim Discord Cape",
                        color = AnshColors.OrangeAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBg)
                            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onOpenDiscord() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(itemsInCategory) { item ->
                        val isEquipped = item.id == equippedId
                        Box(
                            modifier = Modifier
                                .height(118.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AnshColors.CardBg)
                                .border(
                                    width = if (isEquipped) 1.5.dp else 1.dp,
                                    color = if (isEquipped) AnshColors.OrangeAccent else AnshColors.BorderSubtle,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onEquipLook(item) }
                                .padding(10.dp)
                        ) {
                            if (isEquipped) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(AnshColors.OrangeAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)

                                if (item.id.endsWith("none")) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = AnshColors.TextMuted, modifier = Modifier.size(34.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 42.dp, height = 56.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(item.colorHex))
                                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (item.usesLogo) {
                                            Image(
                                                painter = painterResource(id = R.drawable.logo),
                                                contentDescription = null,
                                                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(4.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.TopBarBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Cosmetics", "Skins", "Capes").forEach { cat ->
                    val selected = activeCategory == cat
                    Text(
                        text = cat,
                        color = if (selected) Color.White else AnshColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) AnshColors.CardBgElevated else Color.Transparent)
                            .clickable {
                                activeCategory = cat
                                showBackPreview = (cat == "Capes")
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Preview", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = activeAccount.bodyUrl,
                    contentDescription = "Skin Preview",
                    modifier = Modifier.height(155.dp),
                    contentScale = ContentScale.Fit
                )
                if (showBackPreview && equippedItem != null && !equippedItem.id.endsWith("none")) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 84.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(equippedItem.colorHex).copy(alpha = 0.94f))
                            .border(1.5.dp, AnshColors.OrangeAccent, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo),
                            contentDescription = "Cape Emblem",
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(5.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .clickable { showBackPreview = !showBackPreview }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AnshColors.OrangeAccent, modifier = Modifier.size(14.dp))
                    Text(if (showBackPreview) "Back View (Cape)" else "Front View", color = AnshColors.TextPrimary, fontSize = 11.sp)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBgElevated)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "✓ Equipped: ${equippedItem?.name ?: "None"}",
                        color = AnshColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ==========================================
// 5. CHAT SCREEN
// ==========================================
@Composable
fun ChatScreen(
    activeAccount: McAccount,
    friends: List<FriendStatus>,
    messages: List<ChatMessage>,
    onAddFriendClick: () -> Unit,
    onSendMessage: (String) -> Unit,
    onOpenDiscord: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier
                .weight(0.85f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Friends", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Icon(
                    Icons.Rounded.PersonAdd,
                    contentDescription = "Add Friend",
                    tint = AnshColors.OrangeAccent,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onAddFriendClick() }
                )
            }

            if (friends.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No friends added yet.", color = AnshColors.TextMuted, fontSize = 11.sp)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(friends) { f ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(AnshColors.CardBgElevated)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = f.headUrl,
                                contentDescription = f.name,
                                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(f.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(f.activity, color = AnshColors.TextMuted, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.DiscordBlurple)
                    .clickable { onOpenDiscord() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Open Discord Server", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1.8f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text("# ansh-launcher-chat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))

            if (messages.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "No messages yet. Say hello or join the Discord server!",
                        color = AnshColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (msg.isMine) AnshColors.OrangeAccent.copy(alpha = 0.14f) else AnshColors.CardBgElevated)
                                .padding(9.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                AnshUserBadgeName(
                                    username = msg.sender,
                                    fontSize = 12.sp,
                                    logoSize = 13.dp,
                                    textColor = if (msg.isMine) AnshColors.OrangeGlow else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(msg.time, color = AnshColors.TextMuted, fontSize = 10.sp)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(msg.text, color = AnshColors.TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    AnshInputBox(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = "Message as ${activeAccount.username}..."
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.OrangeAccent)
                        .clickable {
                            onSendMessage(inputText)
                            inputText = ""
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ==========================================
// 6. SERVERS SCREEN (Banana SMP Default + Add/Delete Your Own)
// ==========================================
@Composable
fun ServersScreen(
    servers: List<McServer>,
    onAddServerClick: () -> Unit,
    onDeleteServer: (McServer) -> Unit,
    onJoinServer: (McServer) -> Unit,
    onOpenDiscord: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Servers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.DiscordBlurple)
                        .clickable { onOpenDiscord() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text("Discord Community", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.OrangeAccent)
                        .clickable { onAddServerClick() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("+ Add Server", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(servers) { srv ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(srv.accentHex).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(srv.name.take(1).uppercase(), color = Color(srv.accentHex), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        Column {
                            Text(srv.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                            Text(srv.address, color = AnshColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(srv.tag, color = Color(srv.accentHex), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (srv.name != "Banana SMP") {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Remove",
                                tint = AnshColors.TextMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onDeleteServer(srv) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AnshColors.OrangeAccent)
                                .clickable { onJoinServer(srv) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Join", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 7. STATISTICS SCREEN
// ==========================================
@Composable
fun StatisticsScreen(
    activeAccount: McAccount,
    sessionsPlayed: Int,
    profilesCount: Int,
    serversCount: Int
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Statistics", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StatKpi("$sessionsPlayed", "Sessions Launched")
            StatKpi("$profilesCount", "Saved Profiles")
            StatKpi("$serversCount", "Saved Servers")
            StatKpi("Active", "Ansh Badge")
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Player Profile", color = AnshColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AnshColors.OrangeAccent.copy(alpha = 0.14f))
                        .border(1.dp, AnshColors.OrangeAccent, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnshUserBadgeName(
                        username = activeAccount.username,
                        fontSize = 15.sp,
                        logoSize = 18.dp,
                        textColor = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("$sessionsPlayed sessions", color = AnshColors.OrangeGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Text(
                "Live playtime tracking will automatically record once the game engine starts launching sessions.",
                color = AnshColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun StatKpi(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(label, color = AnshColors.TextMuted, fontSize = 10.sp)
    }
}

// ==========================================
// 8. STORE SCREEN
// ==========================================
@Composable
fun StoreScreen(
    onClaimDiscordCape: () -> Unit,
    onEquipAnshCape: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ansh Store & Free Rewards", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF333E8F), AnshColors.CardBg)))
                    .border(1.dp, AnshColors.DiscordBlurple, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("FREE REWARD", color = Color(0xFF93C5FD), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("Official Discord Cape", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("Join our official Discord server to unlock and equip the Discord Cape.", color = AnshColors.TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.DiscordBlurple)
                        .clickable { onClaimDiscordCape() }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("Claim via Discord", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF4A2511), AnshColors.CardBg)))
                    .border(1.dp, AnshColors.OrangeAccent, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("FOUNDER ITEM", color = AnshColors.OrangeGlow, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("Ansh Emblem Cape", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("Signature dark-glass cape featuring your custom Ansh Launcher logo.", color = AnshColors.TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.OrangeAccent)
                        .clickable { onEquipAnshCape() }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text("Equip in Looks", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

// ==========================================
// 9. SETTINGS SCREEN
// ==========================================
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    onSettingsChange: (LauncherSettings) -> Unit,
    onOpenDiscord: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Launcher Settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Need Help? Join Discord",
                color = AnshColors.OrangeAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onOpenDiscord() }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("RAM Allocation", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("${settings.ramMb} MB", color = AnshColors.OrangeAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Slider(
                value = settings.ramMb.toFloat(),
                onValueChange = { onSettingsChange(settings.copy(ramMb = (it / 256).toInt() * 256)) },
                valueRange = 512f..8192f,
                colors = SliderDefaults.colors(
                    thumbColor = AnshColors.OrangeAccent,
                    activeTrackColor = AnshColors.OrangeAccent,
                    inactiveTrackColor = AnshColors.CardBgElevated
                )
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Graphics Renderer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("GL4ES (Fast)", "Zink (Vulkan)", "Holy GL4ES").forEach { r ->
                        val active = settings.renderer == r
                        Text(
                            r,
                            color = if (active) Color.White else AnshColors.TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                .clickable { onSettingsChange(settings.copy(renderer = r)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Java Runtime", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Java 21 (1.21.x)", "Java 17 (1.20.x)", "Java 8 (1.8.9)").forEach { j ->
                        val active = settings.javaRuntime == j
                        Text(
                            j,
                            color = if (active) Color.White else AnshColors.TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) AnshColors.OrangeAccent else AnshColors.CardBgElevated)
                                .clickable { onSettingsChange(settings.copy(javaRuntime = j)) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsToggleRow(
                title = "Ansh Sodium FPS Boost (1.21 - 1.21.11)",
                subtitle = "Uses your bundled Ansh Sodium optimization mod on supported Fabric profiles",
                checked = settings.fpsBoostMode,
                onCheckedChange = { onSettingsChange(settings.copy(fpsBoostMode = it)) }
            )
            SettingsToggleRow(
                title = "Show FPS & Ping HUD Overlay",
                subtitle = "Displays clean FastClient-style stats pill in-game",
                checked = settings.showFpsHud,
                onCheckedChange = { onSettingsChange(settings.copy(showFpsHud = it)) }
            )
            SettingsToggleRow(
                title = "Custom Ansh Title Screen",
                subtitle = "Use dark glass title screen with Discord Cape shortcut",
                checked = settings.customTitleScreen,
                onCheckedChange = { onSettingsChange(settings.copy(customTitleScreen = it)) }
            )
        }
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = AnshColors.TextMuted, fontSize = 11.sp)
        }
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

@Composable
fun AnshInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AnshColors.CardBgElevated)
            .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
            cursorBrush = SolidColor(AnshColors.OrangeAccent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = AnshColors.TextMuted, fontSize = 13.sp)
                }
                inner()
            }
        )
    }
}

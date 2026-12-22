package com.ansh.launcher

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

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

@Composable
fun AnshLauncherApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(NavTab.PLAY) }

    val accounts = remember { mutableStateListOf<McAccount>().apply { addAll(AnshDefaults.defaultAccounts) } }
    var activeAccountIndex by remember { mutableIntStateOf(0) }
    val activeAccount = accounts.getOrElse(activeAccountIndex) { AnshDefaults.defaultAccounts.first() }

    val profiles = remember { mutableStateListOf<McProfile>().apply { addAll(AnshDefaults.defaultProfiles) } }
    var activeProfileIndex by remember { mutableIntStateOf(0) }
    val activeProfile = profiles.getOrElse(activeProfileIndex) { AnshDefaults.defaultProfiles.first() }

    var mcVersions by remember { mutableStateOf(AnshDefaults.fallbackVersions) }
    val servers = remember { mutableStateListOf<McServer>().apply { addAll(AnshDefaults.defaultServers) } }
    val chatMessages = remember { mutableStateListOf<ChatMessage>().apply { addAll(AnshDefaults.defaultMessages) } }

    var equippedCapeId by remember { mutableStateOf("cape_ansh") }
    var equippedCosmeticId by remember { mutableStateOf("cos_cap") }
    var equippedSkinId by remember { mutableStateOf("skin_default") }

    var settings by remember { mutableStateOf(LauncherSettings()) }
    var sessionsCount by remember { mutableIntStateOf(21) }
    var launchBannerText by remember { mutableStateOf<String?>(null) }

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var showAddServerDialog by remember { mutableStateOf(false) }

    // Fetch live Mojang release versions in background
    LaunchedEffect(Unit) {
        mcVersions = AnshNetwork.fetchMinecraftVersions()
    }

    fun launchCurrentProfile(serverAddress: String? = null) {
        sessionsCount += 1
        val msg = AnshActions.prepareAndLaunchProfile(context, activeProfile, activeAccount, settings)
        launchBannerText = if (serverAddress != null) {
            "Connecting to $serverAddress • $msg"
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
        // TOP HEADER BAR (FastClient style)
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

        // BODY: LEFT SIDEBAR + MAIN SCREEN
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
                        servers = servers,
                        launchBannerText = launchBannerText,
                        onAddAccountClick = { showAddAccountDialog = true },
                        onPlayClick = { launchCurrentProfile() },
                        onJoinServer = { srv -> launchCurrentProfile(srv.address) },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) },
                        onOpenLooks = { currentTab = NavTab.LOOKS }
                    )

                    NavTab.PROFILES -> ProfilesScreen(
                        profiles = profiles,
                        activeProfileIndex = activeProfileIndex,
                        onSelectProfile = { activeProfileIndex = it },
                        onCreateProfileClick = { showCreateProfileDialog = true },
                        onToggleMod = { profIdx, modIdx ->
                            val prof = profiles[profIdx]
                            val updatedMods = prof.mods.toMutableList()
                            val target = updatedMods[modIdx]
                            updatedMods[modIdx] = target.copy(enabled = !target.enabled)
                            profiles[profIdx] = prof.copy(mods = updatedMods)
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
                                Toast.makeText(context, "Installed ${mod.title} into ${activeProfile.name}", Toast.LENGTH_SHORT).show()
                            }
                            profiles[activeProfileIndex] = activeProfile.copy(mods = currentMods)
                        }
                    )

                    NavTab.CHAT -> ChatScreen(
                        activeAccount = activeAccount,
                        messages = chatMessages,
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
                        onJoinServer = { srv -> launchCurrentProfile(srv.address) },
                        onOpenDiscord = { AnshActions.openUrl(context, AnshConfig.DISCORD_URL) }
                    )

                    NavTab.STATS -> StatisticsScreen(
                        activeAccount = activeAccount,
                        sessionsPlayed = sessionsCount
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
                        "Enter a Minecraft username (Offline / Cracked) or tag as Microsoft profile:",
                        color = AnshColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    AnshInputBox(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = "Username (e.g. AnshPvP)"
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
                            accounts.add(McAccount(clean, isMicrosoft, "Ready to Play"))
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

    // DIALOG: CREATE PROFILE
    if (showCreateProfileDialog) {
        var profName by remember { mutableStateOf("1.21.11-Custom") }
        var selectedVersion by remember { mutableStateOf(mcVersions.firstOrNull() ?: AnshConfig.DEFAULT_MC_VERSION) }
        var selectedLoader by remember { mutableStateOf("Fabric") }
        var versionDropdownOpen by remember { mutableStateOf(false) }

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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalName = profName.trim().ifEmpty { "$selectedVersion-$selectedLoader" }
                        profiles.add(
                            McProfile(
                                id = "p_${System.currentTimeMillis()}",
                                name = finalName,
                                mcVersion = selectedVersion,
                                loader = selectedLoader,
                                mods = if (selectedLoader == "Fabric") listOf(
                                    ProfileMod("Fabric API", selectedVersion, true),
                                    ProfileMod("Sodium", selectedVersion, true)
                                ) else emptyList()
                            )
                        )
                        activeProfileIndex = profiles.lastIndex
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
            title = { Text("Add Custom Server", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold) },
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
                            servers.add(McServer(srvName.trim(), srvIp.trim(), 1, "Custom", 0xFFFF7A1A))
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
        // Brand Logo + Name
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

        // Right Pills (Discord, Notifications, Account Switcher, Stats)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Discord Quick Pill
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

            // Notification Bell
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
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(AnshColors.OrangeAccent)
                )
            }

            // Account Pill
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnshColors.CardBg)
                        .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { accountMenuOpen = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                    Text(
                        text = activeAccount.username,
                        color = AnshColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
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
                                Text(
                                    "${acc.username} (${if (acc.isMicrosoft) "MS" else "Offline"})",
                                    color = AnshColors.TextPrimary,
                                    fontSize = 12.sp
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

            // Stats Quick Pill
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
// 1. PLAY HOME SCREEN (Exact FastClient Layout)
// ==========================================
@Composable
fun PlayHomeScreen(
    activeAccount: McAccount,
    profiles: List<McProfile>,
    activeProfileIndex: Int,
    onSelectProfile: (Int) -> Unit,
    equippedCape: LookItem?,
    servers: List<McServer>,
    launchBannerText: String?,
    onAddAccountClick: () -> Unit,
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
        // CENTER HERO STAGE CARD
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
            // Top-right Quick Cosmetics/Discord Badge
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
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
            }

            // Center 3-Slot Player Showcase (Add Account | Active Player | Add Account)
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                AddAccountGhostSlot(onClick = onAddAccountClick)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = activeAccount.username,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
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

            // Bottom-Left Version Dropdown + Orange PLAY Button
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
                            text = "${activeProfile.mcVersion} • Ansh Launcher (${activeProfile.mods.count { it.enabled }} mods)",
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

                // Signature FastClient Orange Play Button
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

        // RIGHT PANEL: FRIENDS + SERVERS + LATEST NEWS / DISCORD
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
            // Friends Section
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FRIENDS", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AnshColors.OnlineDot))
                Text("${AnshDefaults.defaultFriends.count { it.isOnline }} online", color = AnshColors.TextMuted, fontSize = 11.sp)
            }

            AnshDefaults.defaultFriends.forEach { friend ->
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
                        Text(friend.activity, color = AnshColors.TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (friend.isOnline) AnshColors.OnlineDot else AnshColors.OfflineDot)
                    )
                }
            }

            // Servers Section
            Text("SERVERS", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            servers.take(3).forEach { server ->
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
                            Text("● ${server.onlinePlayers} online", color = AnshColors.OnlineDot, fontSize = 10.sp)
                        }
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Join", tint = AnshColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }

            // Latest News & Discord Cape Card
            Text("DISCORD & NEWS", color = AnshColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
// 2. PROFILES SCREEN
// ==========================================
@Composable
fun ProfilesScreen(
    profiles: List<McProfile>,
    activeProfileIndex: Int,
    onSelectProfile: (Int) -> Unit,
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
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.OrangeAccent)
                    .clickable { onCreateProfileClick() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("New Profile", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Left: Profiles List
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

            // Right: Selected Profile Mod Toggles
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
                        Text("No mods installed in this profile. Browse Explore to install mods!", color = AnshColors.TextMuted, fontSize = 12.sp)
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
                                    Text("v${mod.version}", color = AnshColors.TextMuted, fontSize = 10.sp)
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
// 3. EXPLORE SCREEN (Live Modrinth Browser)
// ==========================================
@Composable
fun ExploreScreen(
    activeProfile: McProfile,
    onInstallToggle: (ModrinthProject) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var projectType by remember { mutableStateOf("mod") } // mod, resourcepack, shader, modpack
    var onlyInstalled by remember { mutableStateOf(false) }
    var modsList by remember { mutableStateOf(AnshDefaults.defaultMods) }
    var isLoading by remember { mutableStateOf(false) }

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
            // Top Search & Filter Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Explore", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)

                // Search Field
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

                // Active Profile Pill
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

                // Modrinth / Installed Toggle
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

            // Mod Grid (FastClient 2-3 column dark cards)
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

        // Bottom Floating Category Pill Bar (FastClient signature)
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
// 4. LOOKS SCREEN (Capes / Cosmetics / Skins)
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
        // Left/Center Grid + Bottom Floating Pill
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

            // Bottom Floating Switcher (Cosmetics | Skins | Capes)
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

        // Right Panel: 3D Preview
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
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onOpenDiscord: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Online Friends
        Column(
            modifier = Modifier
                .weight(0.8f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Friends Chat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            AnshDefaults.defaultFriends.forEach { f ->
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
            Spacer(modifier = Modifier.weight(1f))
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

        // Right: Chat Room
        Column(
            modifier = Modifier
                .weight(1.8f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Text("# ansh-launcher-global", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))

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
                            Text(
                                msg.sender,
                                color = if (msg.isMine) AnshColors.OrangeGlow else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(msg.time, color = AnshColors.TextMuted, fontSize = 10.sp)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(msg.text, color = AnshColors.TextPrimary, fontSize = 12.sp)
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
// 6. SERVERS SCREEN
// ==========================================
@Composable
fun ServersScreen(
    servers: List<McServer>,
    onAddServerClick: () -> Unit,
    onJoinServer: (McServer) -> Unit,
    onOpenDiscord: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Featured Servers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Text(srv.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(srv.address, color = AnshColors.TextSecondary, fontSize = 11.sp)
                            Text("● ${srv.onlinePlayers} players • ${srv.tag}", color = AnshColors.OnlineDot, fontSize = 10.sp)
                        }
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

// ==========================================
// 7. STATISTICS SCREEN (FastClient Bar Chart + Leaderboard)
// ==========================================
@Composable
fun StatisticsScreen(
    activeAccount: McAccount,
    sessionsPlayed: Int
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: KPIs + Orange Playtime Chart
        Column(modifier = Modifier.weight(1.7f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Statistics", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

            // 5 KPI Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatKpi("2h 47m", "Total Playtime")
                StatKpi("$sessionsPlayed", "Sessions")
                StatKpi("8m", "Avg / session")
                StatKpi("4d", "Active Days")
                StatKpi("4d", "Streak")
            }

            // Orange Bar Chart Card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnshColors.CardBg)
                    .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Playtime Activity", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Last 7 Days", color = AnshColors.OrangeAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    val maxMin = AnshDefaults.playtimeBars.maxOf { it.minutes }.coerceAtLeast(1)
                    AnshDefaults.playtimeBars.forEach { day ->
                        val ratio = day.minutes.toFloat() / maxMin.toFloat()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height((95f * ratio).dp.coerceAtLeast(8.dp))
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(AnshColors.OrangeAccent)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(day.label, color = AnshColors.TextMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Right: Playtime Leaderboard
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(AnshColors.CardBg)
                .border(1.dp, AnshColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Playtime • All Time", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AnshDefaults.leaderboard) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(AnshColors.CardBgElevated)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${row.rank}  ${row.name}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Text(row.playtimeText, color = AnshColors.TextSecondary, fontSize = 11.sp)
                    }
                }
            }

            // Current User Pinned Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(AnshColors.OrangeAccent.copy(alpha = 0.16f))
                    .border(1.dp, AnshColors.OrangeAccent, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("You • ${activeAccount.username}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("2h 47m", color = AnshColors.OrangeGlow, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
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
// 8. STORE SCREEN (Free Rewards + Discord Cape)
// ==========================================
@Composable
fun StoreScreen(
    onClaimDiscordCape: () -> Unit,
    onEquipAnshCape: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ansh Store & Free Rewards", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            // Discord Cape Free Claim Card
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
                Text("Join our official Discord server to unlock and equip the exclusive Discord Cape.", color = AnshColors.TextSecondary, fontSize = 12.sp)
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

            // Ansh Signature Cape Card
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
// 9. SETTINGS SCREEN (Mobile Performance + JVM)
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

        // RAM Allocation Card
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

        // Renderer & Java Runtime Selector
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

        // Performance Switches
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
                title = "FPS Boost Mode (Sodium + G1GC)",
                subtitle = "Optimizes frame pacing and lowers lag spikes on mobile",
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

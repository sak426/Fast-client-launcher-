package com.ansh.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object AnshConfig {
    const val APP_NAME = "ANSH LAUNCHER"
    const val APP_VERSION = "v1.0.0"
    const val DISCORD_URL = "https://discord.gg/xgHjk5h2aq"
    const val DEFAULT_MC_VERSION = "1.21.11"
}

object AnshColors {
    val BgDark = Color(0xFF0A0B0E)
    val SidebarBg = Color(0xFF0D0F14)
    val TopBarBg = Color(0xFF0F1117)
    val CardBg = Color(0xFF14171F)
    val CardBgElevated = Color(0xFF1B1F2B)
    val BorderSubtle = Color(0xFF242938)
    val OrangeAccent = Color(0xFFFF7A1A)
    val OrangeGlow = Color(0xFFFF9533)
    val OrangeDeep = Color(0xFFE0550C)
    val GreenInstalled = Color(0xFF22C55E)
    val GreenBg = Color(0xFF132A1C)
    val DiscordBlurple = Color(0xFF5865F2)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)
    val OnlineDot = Color(0xFF22C55E)
    val OfflineDot = Color(0xFFEF4444)
}

enum class NavTab(val label: String) {
    PLAY("PLAY"),
    PROFILES("PROFILES"),
    EXPLORE("EXPLORE"),
    CHAT("CHAT"),
    LOOKS("LOOKS"),
    SERVERS("SERVERS"),
    STATS("STATS"),
    STORE("STORE"),
    SETTINGS("SETTINGS")
}

data class McAccount(
    val username: String,
    val isMicrosoft: Boolean = false,
    val status: String = "Online"
) {
    val headUrl: String
        get() = "https://mc-heads.net/avatar/${username.ifBlank { "Steve" }}/64"

    val bodyUrl: String
        get() = "https://mc-heads.net/body/${username.ifBlank { "Steve" }}/180"
}

data class ProfileMod(
    val name: String,
    val version: String,
    val enabled: Boolean = true
)

data class McProfile(
    val id: String,
    val name: String,
    val mcVersion: String,
    val loader: String,
    val mods: List<ProfileMod> = emptyList()
)

data class ModrinthProject(
    val id: String,
    val title: String,
    val description: String,
    val author: String,
    val downloads: Long,
    val iconUrl: String,
    val loaderText: String,
    val projectType: String = "mod",
    val installed: Boolean = false
)

data class McServer(
    val name: String,
    val address: String,
    val onlinePlayers: Int,
    val tag: String,
    val accentHex: Long
)

data class FriendStatus(
    val name: String,
    val activity: String,
    val isOnline: Boolean
) {
    val headUrl: String
        get() = "https://mc-heads.net/avatar/$name/64"
}

data class ChatMessage(
    val sender: String,
    val text: String,
    val time: String,
    val isMine: Boolean = false
)

data class LookItem(
    val id: String,
    val name: String,
    val category: String, // "Capes", "Cosmetics", "Skins"
    val colorHex: Long,
    val usesLogo: Boolean = false
)

data class LauncherSettings(
    val ramMb: Int = 2048,
    val renderer: String = "GL4ES (Fast)",
    val javaRuntime: String = "Java 21 (1.21.x)",
    val customJvmArgs: String = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions",
    val touchControlsScale: Float = 1.0f,
    val showFpsHud: Boolean = true,
    val fpsBoostMode: Boolean = true,
    val customTitleScreen: Boolean = true
)

data class PlaytimeDay(
    val label: String,
    val minutes: Int
)

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val playtimeText: String,
    val isCurrentUser: Boolean = false
)

object AnshDefaults {
    val defaultAccounts = listOf(
        McAccount(username = "Ansh", isMicrosoft = false, status = "Ready to Play")
    )

    val defaultProfiles = listOf(
        McProfile(
            id = "p1",
            name = "1.21.11-Fabric",
            mcVersion = "1.21.11",
            loader = "Fabric",
            mods = listOf(
                ProfileMod("Fabric API", "0.141.7", true),
                ProfileMod("Sodium", "0.6.5", true),
                ProfileMod("Iris Shaders", "1.8.4", true),
                ProfileMod("Entity Culling", "1.7.2", true),
                ProfileMod("FerriteCore", "7.1.0", true),
                ProfileMod("Lithium", "0.14.6", true),
                ProfileMod("Mod Menu", "13.0.1", true)
            )
        ),
        McProfile(
            id = "p2",
            name = "1.21.4-PvP",
            mcVersion = "1.21.4",
            loader = "Fabric",
            mods = listOf(
                ProfileMod("Fabric API", "0.115.0", true),
                ProfileMod("Sodium", "0.6.3", true),
                ProfileMod("ImmediatelyFast", "1.3.4", true)
            )
        ),
        McProfile(
            id = "p3",
            name = "1.20.4-SMP",
            mcVersion = "1.20.4",
            loader = "Fabric",
            mods = listOf(
                ProfileMod("Fabric API", "0.97.0", true),
                ProfileMod("Sodium", "0.5.8", true)
            )
        ),
        McProfile(
            id = "p4",
            name = "1.8.9-Classic",
            mcVersion = "1.8.9",
            loader = "Vanilla",
            mods = emptyList()
        )
    )

    val fallbackVersions = listOf(
        "1.21.11", "1.21.5", "1.21.4", "1.21.1",
        "1.20.6", "1.20.4", "1.20.1",
        "1.19.4", "1.18.2", "1.16.5", "1.12.2", "1.8.9"
    )

    val defaultMods = listOf(
        ModrinthProject("fabric-api", "Fabric API", "Essential hooks for Fabric mods.", "modmuss50", 299100000L, "", "Fabric", "mod", true),
        ModrinthProject("sodium", "Sodium", "Modern rendering engine & massive FPS boost.", "jellysquid3", 262700000L, "", "Fabric +1", "mod", true),
        ModrinthProject("iris", "Iris Shaders", "Modern shaders mod compatible with Sodium.", "coderbot", 201300000L, "", "Fabric +1", "mod", true),
        ModrinthProject("entityculling", "Entity Culling", "Skips rendering hidden blocks & entities.", "tr7zw", 197800000L, "", "Fabric +2", "mod", true),
        ModrinthProject("cloth-config", "Cloth Config API", "Client config screen API for mods.", "shedaniel", 193000000L, "", "Fabric +2", "mod", false),
        ModrinthProject("ferrite-core", "FerriteCore", "Reduces Minecraft RAM usage drastically.", "malte0811", 174000000L, "", "Fabric +2", "mod", true),
        ModrinthProject("modmenu", "Mod Menu", "Adds a clean mods list screen.", "Prospector", 167700000L, "", "Fabric", "mod", true),
        ModrinthProject("lithium", "Lithium", "General-purpose game logic optimizer.", "jellysquid3", 150300000L, "", "Fabric +1", "mod", true),
        ModrinthProject("immediatelyfast", "ImmediatelyFast", "Speeds up HUD, text, and entity rendering.", "RK_01", 143500000L, "", "Fabric +2", "mod", false),
        ModrinthProject("yacl", "YetAnotherConfigLib (YACL)", "Modern configuration library.", "isXander", 140100000L, "", "Fabric +2", "mod", false),
        ModrinthProject("xaeros-minimap", "Xaero's Minimap", "Clean in-game minimap with waypoints.", "xaero96", 124100000L, "", "Fabric +2", "mod", false),
        ModrinthProject("sodium-extra", "Sodium Extra", "Extra video & particle controls for Sodium.", "FlashyReese", 111500000L, "", "Fabric +1", "mod", false)
    )

    val defaultServers = listOf(
        McServer("Ansh Official SMP", "play.anshlauncher.net", 248, "Featured", 0xFFFF7A1A),
        McServer("Aura SMP", "play.aurasmp.fun", 184, "Survival", 0xFF22C55E),
        McServer("MossPvP", "play.mosspvp.net", 96, "PvP", 0xFF3B82F6),
        McServer("FuryMC", "mc.furymc.org", 62, "Lifesteal", 0xFFEF4444)
    )

    val defaultFriends = listOf(
        FriendStatus("TechnoAnsh", "Playing Ansh Official SMP", true),
        FriendStatus("Vajun_MC", "Main Menu", true),
        FriendStatus("R4yanox", "Playing Aura SMP", true),
        FriendStatus("KiraPvP", "Do Not Disturb", false)
    )

    val defaultMessages = listOf(
        ChatMessage("TechnoAnsh", "Bro Ansh Launcher 1.21.11 pe kitna smooth chal raha hai!", "10:42 AM", false),
        ChatMessage("Ansh", "Haan bhai Sodium + Lithium built-in profile hai 🔥", "10:43 AM", true),
        ChatMessage("Vajun_MC", "Discord server join kar liya, Ansh Cape claim karna hai!", "10:45 AM", false)
    )

    val defaultLooks = listOf(
        // Capes
        LookItem("cape_none", "No Cape", "Capes", 0xFF2A2F3D, false),
        LookItem("cape_ansh", "Ansh Cape", "Capes", 0xFF14161D, true),
        LookItem("cape_discord", "Discord Cape", "Capes", 0xFF5865F2, true),
        LookItem("cape_orange", "Flame Cape", "Capes", 0xFFFF7A1A, true),
        LookItem("cape_crimson", "Red Cape", "Capes", 0xFFDC2626, true),
        LookItem("cape_ice", "Blue Cape", "Capes", 0xFF2563EB, true),
        // Cosmetics
        LookItem("cos_none", "None", "Cosmetics", 0xFF2A2F3D, false),
        LookItem("cos_crown", "Golden Crown", "Cosmetics", 0xFFFACC15, false),
        LookItem("cos_cap", "Ansh Cap", "Cosmetics", 0xFFFF7A1A, true),
        LookItem("cos_headphones", "Pro Headphones", "Cosmetics", 0xFF38BDF8, false),
        LookItem("cos_helmet", "Racer Helmet", "Cosmetics", 0xFFEF4444, false),
        LookItem("cos_wings", "Dragon Wings", "Cosmetics", 0xFFA855F7, false),
        // Skins
        LookItem("skin_default", "Current Account Skin", "Skins", 0xFF22C55E, false),
        LookItem("skin_steve", "Classic Steve", "Skins", 0xFF38BDF8, false),
        LookItem("skin_alex", "Classic Alex", "Skins", 0xFFF97316, false),
        LookItem("skin_shadow", "Dark Shadow PvP", "Skins", 0xFF1E293B, false)
    )

    val playtimeBars = listOf(
        PlaytimeDay("Mon", 18),
        PlaytimeDay("Tue", 12),
        PlaytimeDay("Wed", 32),
        PlaytimeDay("Thu", 15),
        PlaytimeDay("Fri", 46),
        PlaytimeDay("Sat", 68),
        PlaytimeDay("Sun", 94)
    )

    val leaderboard = listOf(
        LeaderboardEntry(1, "zack_1v", "85h 59m"),
        LeaderboardEntry(2, "nameless_mc", "85h 10m"),
        LeaderboardEntry(3, "endymion407", "83h 59m"),
        LeaderboardEntry(4, "vexil_01", "83h 16m"),
        LeaderboardEntry(5, "shadow_pvp", "81h 52m"),
        LeaderboardEntry(6, "ansh_pro", "79h 40m")
    )
}

object AnshNetwork {
    fun formatDownloads(count: Long): String {
        return when {
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    suspend fun fetchMinecraftVersions(): List<String> = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json").openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val arr = json.getJSONArray("versions")
                val list = mutableListOf("1.21.11")
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.optString("type") == "release") {
                        val id = obj.optString("id")
                        if (id.isNotBlank() && !list.contains(id)) {
                            list.add(id)
                        }
                    }
                    if (list.size >= 35) break
                }
                conn.disconnect()
                return@withContext list
            }
        } catch (_: Exception) {
        }
        AnshDefaults.fallbackVersions
    }

    suspend fun searchModrinth(
        query: String,
        projectType: String = "mod",
        installedIds: Set<String> = emptySet()
    ): List<ModrinthProject> = withContext(Dispatchers.IO) {
        try {
            val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
            val facets = URLEncoder.encode("[[\"project_type:$projectType\"]]", "UTF-8")
            val urlStr = "https://api.modrinth.com/v2/search?query=$encodedQuery&facets=$facets&limit=18"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "AnshLauncher/1.0.0 (github.com/sak426)")
            }
            if (conn.responseCode == 200) {
                val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val hits: JSONArray = root.getJSONArray("hits")
                val results = mutableListOf<ModrinthProject>()
                for (i in 0 until hits.length()) {
                    val item = hits.getJSONObject(i)
                    val slug = item.optString("slug", item.optString("project_id"))
                    val title = item.optString("title", "Unknown")
                    val desc = item.optString("description", "")
                    val author = item.optString("author", "Community")
                    val downloads = item.optLong("downloads", 0L)
                    val iconUrl = item.optString("icon_url", "")
                    val categories = item.optJSONArray("categories")
                    val loaderLabel = if (categories != null && categories.length() > 0) {
                        val first = categories.optString(0, "Fabric").replaceFirstChar { it.uppercase() }
                        if (categories.length() > 1) "$first +${categories.length() - 1}" else first
                    } else {
                        "Fabric"
                    }
                    results.add(
                        ModrinthProject(
                            id = slug,
                            title = title,
                            description = desc,
                            author = author,
                            downloads = downloads,
                            iconUrl = iconUrl,
                            loaderText = loaderLabel,
                            projectType = projectType,
                            installed = installedIds.contains(slug)
                        )
                    )
                }
                conn.disconnect()
                if (results.isNotEmpty()) return@withContext results
            }
        } catch (_: Exception) {
        }
        AnshDefaults.defaultMods.filter {
            query.isBlank() || it.title.contains(query, ignoreCase = true)
        }
    }
}

object AnshActions {
    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun prepareAndLaunchProfile(
        context: Context,
        profile: McProfile,
        account: McAccount,
        settings: LauncherSettings
    ): String {
        val baseDir = File(context.getExternalFilesDir(null), "AnshLauncher/profiles/${profile.name}")
        if (!baseDir.exists()) baseDir.mkdirs()

        val configFile = File(baseDir, "ansh_profile.json")
        val json = JSONObject().apply {
            put("launcher", AnshConfig.APP_NAME)
            put("profile", profile.name)
            put("version", profile.mcVersion)
            put("loader", profile.loader)
            put("player", account.username)
            put("ramMb", settings.ramMb)
            put("renderer", settings.renderer)
            put("java", settings.javaRuntime)
            put("discord", AnshConfig.DISCORD_URL)
        }
        configFile.writeText(json.toString(2))

        // Check if a compatible Java runtime launcher engine is installed on device for handoff
        val knownEngines = listOf(
            "com.movtery.zalithlauncher",
            "art.ameliah.mojo",
            "git.artdeell.mojo",
            "net.kdt.pojavlaunch",
            "net.kdt.pojavlaunch.debug"
        )
        val pm = context.packageManager
        for (pkg in knownEngines) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return "Profile '${profile.name}' saved & launching via installed Java runtime engine!"
            }
        }
        return "Profile '${profile.name}' (${profile.mcVersion} ${profile.loader}) ready! Saved in AnshLauncher folder. Install runtime module to boot game engine."
    }
}

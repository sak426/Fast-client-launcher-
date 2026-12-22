package com.ansh.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object AnshConfig {
    const val APP_NAME = "ANSH LAUNCHER"
    const val APP_VERSION = "v1.0.5"
    const val DISCORD_URL = "https://discord.gg/xgHjk5h2aq"
    const val DEFAULT_MC_VERSION = "1.21.11"
    const val BUNDLED_FPS_MOD_ASSET = "mods/ansh-sodium.jar"
    const val BUNDLED_FPS_MOD_FILENAME = "ansh-sodium.jar"

    fun isAnshSodiumSupported(mcVersion: String, loader: String): Boolean {
        if (!loader.equals("Fabric", ignoreCase = true)) return false
        val v = mcVersion.trim()
        if (v == "1.21") return true
        if (v.startsWith("1.21.")) {
            val patch = v.removePrefix("1.21.").toIntOrNull() ?: return false
            return patch in 1..11
        }
        return false
    }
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
    val accountType: String = "Offline",
    val email: String = "",
    val status: String = "Ready",
    val customSkinPath: String? = null,
    val customSkinUrl: String? = null,
    val isSlimSkin: Boolean = false
) {
    val isMicrosoft: Boolean
        get() = accountType.equals("Microsoft", ignoreCase = true)

    val headUrl: String
        get() = "https://mc-heads.net/avatar/${username.ifBlank { "Steve" }}/64"

    val bodyUrl: String
        get() = "https://mc-heads.net/body/${username.ifBlank { "Steve" }}/180"
}

data class ProfileMod(
    val name: String,
    val version: String,
    val enabled: Boolean = true,
    val isBundledFpsMod: Boolean = false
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
    val tag: String,
    val accentHex: Long,
    val iconGlyph: String = "",
    val customIconPath: String? = null
)

data class FriendStatus(
    val name: String,
    val activity: String,
    val isOnline: Boolean = true
) {
    val headUrl: String
        get() = "https://mc-heads.net/avatar/${name.ifBlank { "Steve" }}/64"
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
    val category: String,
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

object AnshDefaults {
    val defaultAccounts = listOf(
        McAccount(username = "Ansh", accountType = "Offline", email = "", status = "Ready")
    )

    val defaultProfiles = listOf(
        McProfile(
            id = "p_1_21_11",
            name = "1.21.11-Fabric",
            mcVersion = "1.21.11",
            loader = "Fabric",
            mods = listOf(
                ProfileMod(
                    name = "Ansh Sodium (FPS Boost)",
                    version = "1.21 - 1.21.11",
                    enabled = true,
                    isBundledFpsMod = true
                )
            )
        )
    )

    val fallbackVersions = listOf(
        "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "1.21.6",
        "1.21.5", "1.21.4", "1.21.3", "1.21.2", "1.21.1", "1.21",
        "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.18.2", "1.16.5", "1.12.2", "1.8.9"
    )

    val defaultServers = listOf(
        McServer(
            name = "Banana SMP",
            address = "play.bananasmp.net",
            tag = "SMP",
            accentHex = 0xFFFACC15,
            iconGlyph = "🍌"
        )
    )

    val defaultLooks = listOf(
        LookItem("cape_none", "No Cape", "Capes", 0xFF2A2F3D, false),
        LookItem("cape_ansh", "Ansh Cape", "Capes", 0xFF14161D, true),
        LookItem("cape_discord", "Discord Cape", "Capes", 0xFF5865F2, true),
        LookItem("cape_orange", "Flame Cape", "Capes", 0xFFFF7A1A, true),
        LookItem("cape_crimson", "Red Cape", "Capes", 0xFFDC2626, true),
        LookItem("cape_ice", "Blue Cape", "Capes", 0xFF2563EB, true),
        LookItem("cos_none", "None", "Cosmetics", 0xFF2A2F3D, false),
        LookItem("cos_crown", "Golden Crown", "Cosmetics", 0xFFFACC15, false),
        LookItem("cos_cap", "Ansh Cap", "Cosmetics", 0xFFFF7A1A, true),
        LookItem("cos_headphones", "Pro Headphones", "Cosmetics", 0xFF38BDF8, false),
        LookItem("cos_helmet", "Racer Helmet", "Cosmetics", 0xFFEF4444, false),
        LookItem("cos_wings", "Dragon Wings", "Cosmetics", 0xFFA855F7, false),
        LookItem("skin_default", "Current Account Skin", "Skins", 0xFF22C55E, false),
        LookItem("skin_steve", "Classic Steve", "Skins", 0xFF38BDF8, false),
        LookItem("skin_alex", "Classic Alex", "Skins", 0xFFF97316, false),
        LookItem("skin_shadow", "Dark Shadow PvP", "Skins", 0xFF1E293B, false)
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
                        if (id.isNotBlank() && !list.contains(id)) list.add(id)
                    }
                    if (list.size >= 40) break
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
                setRequestProperty("User-Agent", "AnshLauncher/1.0.5 (github.com/sak426)")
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
                    } else "Fabric"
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
                return@withContext results
            }
        } catch (_: Exception) {
        }
        emptyList()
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

    fun getProfileDir(context: Context, profile: McProfile): File {
        val safeName = profile.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val baseDir = File(context.getExternalFilesDir(null), "AnshLauncher/profiles/$safeName")
        listOf("mods", "resourcepacks", "shaderpacks", "saves", "config").forEach { sub ->
            val subDir = File(baseDir, sub)
            if (!subDir.exists()) subDir.mkdirs()
        }
        return baseDir
    }

    fun syncBundledFpsMod(context: Context, profile: McProfile): Boolean {
        val profileDir = getProfileDir(context, profile)
        val modsDir = File(profileDir, "mods")
        val targetJar = File(modsDir, AnshConfig.BUNDLED_FPS_MOD_FILENAME)

        val supported = AnshConfig.isAnshSodiumSupported(profile.mcVersion, profile.loader)
        val fpsModEnabled = profile.mods.any { it.isBundledFpsMod && it.enabled }

        return if (supported && fpsModEnabled) {
            try {
                if (!targetJar.exists()) {
                    context.assets.open(AnshConfig.BUNDLED_FPS_MOD_ASSET).use { input ->
                        FileOutputStream(targetJar).use { output -> input.copyTo(output) }
                    }
                }
                true
            } catch (_: Exception) {
                false
            }
        } else {
            if (targetJar.exists()) targetJar.delete()
            false
        }
    }

    fun importFileToSubfolder(context: Context, sourceUri: Uri, destDir: File): String? {
        return try {
            var fileName = "custom_file"
            context.contentResolver.query(sourceUri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }
            if (!destDir.exists()) destDir.mkdirs()
            val outFile = File(destDir, fileName)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            fileName
        } catch (_: Exception) {
            null
        }
    }

    fun saveServerIconFromUri(context: Context, uri: Uri, serverName: String): String? {
        return try {
            val dir = File(context.getExternalFilesDir(null), "AnshLauncher/server_icons")
            if (!dir.exists()) dir.mkdirs()
            val safe = serverName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "server" }
            val outFile = File(dir, "${safe}_${System.currentTimeMillis()}.png")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun openExternalFileManager(context: Context, dir: File): Boolean {
        return try {
            val relPath = dir.absolutePath.substringAfter("/0/", "")
            val encodedPath = Uri.encode("primary:$relPath")
            val docUri = Uri.parse("content://com.android.externalstorage.documents/document/$encodedPath")
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, "vnd.android.document/directory")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun prepareAndLaunchProfile(
        context: Context,
        profile: McProfile,
        account: McAccount,
        settings: LauncherSettings
    ): String {
        val baseDir = getProfileDir(context, profile)
        val fpsModReady = syncBundledFpsMod(context, profile)

        val configFile = File(baseDir, "ansh_profile.json")
        val json = JSONObject().apply {
            put("launcher", AnshConfig.APP_NAME)
            put("profile", profile.name)
            put("version", profile.mcVersion)
            put("loader", profile.loader)
            put("player", account.username)
            put("accountType", account.accountType)
            put("email", account.email)
            put("customSkinPath", account.customSkinPath ?: "")
            put("customSkinUrl", account.customSkinUrl ?: "")
            put("isSlimSkin", account.isSlimSkin)
            put("anshLogoBadge", true)
            put("anshSodiumIncluded", fpsModReady)
            put("ramMb", settings.ramMb)
            put("renderer", settings.renderer)
            put("java", settings.javaRuntime)
            put("discord", AnshConfig.DISCORD_URL)
        }
        configFile.writeText(json.toString(2))

        val fpsNote = if (fpsModReady) " + Ansh Sodium FPS Mod ready" else ""
        return "Profile '${profile.name}' saved$fpsNote."
    }
}

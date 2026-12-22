package com.ansh.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ControlButtonData(
    val id: String,
    val label: String,
    val keyCode: String,
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Float = 54f,
    val heightDp: Float = 54f,
    val opacity: Float = 0.72f,
    val bgColorHex: Long = 0xFF1F2430
)

data class ControlPreset(
    val id: String,
    val name: String,
    val buttons: List<ControlButtonData>
)

data class AnshSavedState(
    val accounts: List<McAccount>,
    val activeAccountIndex: Int,
    val profiles: List<McProfile>,
    val activeProfileIndex: Int,
    val servers: List<McServer>,
    val friends: List<FriendStatus>,
    val chatMessages: List<ChatMessage>,
    val equippedCapeId: String,
    val equippedCosmeticId: String,
    val equippedSkinId: String,
    val settings: LauncherSettings,
    val sessionsCount: Int,
    val controlPresets: List<ControlPreset>,
    val activeControlPresetIndex: Int
)

object AnshControlDefaults {
    fun defaultButtons(): List<ControlButtonData> = listOf(
        // Left D-Pad (Movement)
        ControlButtonData("btn_w", "W", "KEY_W", 0.11f, 0.50f, 52f, 52f, 0.72f),
        ControlButtonData("btn_a", "A", "KEY_A", 0.04f, 0.65f, 52f, 52f, 0.72f),
        ControlButtonData("btn_s", "S", "KEY_S", 0.11f, 0.80f, 52f, 52f, 0.72f),
        ControlButtonData("btn_d", "D", "KEY_D", 0.18f, 0.65f, 52f, 52f, 0.72f),
        ControlButtonData("btn_sneak", "SHIFT", "KEY_LSHIFT", 0.11f, 0.65f, 52f, 52f, 0.68f),

        // Right Action Buttons (PvP & Jump)
        ControlButtonData("btn_pri", "PRI", "MOUSE_LEFT", 0.78f, 0.56f, 60f, 60f, 0.78f, 0xFF2B201A),
        ControlButtonData("btn_sec", "SEC", "MOUSE_RIGHT", 0.88f, 0.56f, 60f, 60f, 0.78f, 0xFF1F2430),
        ControlButtonData("btn_jump", "JUMP", "KEY_SPACE", 0.84f, 0.76f, 66f, 56f, 0.78f, 0xFF2B201A),
        ControlButtonData("btn_sprint", "CTRL", "KEY_LCTRL", 0.73f, 0.76f, 54f, 48f, 0.70f),

        // Top Utility Row (Mojo / Pojav style)
        ControlButtonData("btn_esc", "ESC", "KEY_ESC", 0.03f, 0.05f, 48f, 36f, 0.68f),
        ControlButtonData("btn_chat", "CHAT", "KEY_T", 0.12f, 0.05f, 54f, 36f, 0.68f),
        ControlButtonData("btn_tab", "TAB", "KEY_TAB", 0.22f, 0.05f, 48f, 36f, 0.68f),
        ControlButtonData("btn_f3", "F3", "KEY_F3", 0.72f, 0.05f, 44f, 36f, 0.68f),
        ControlButtonData("btn_f5", "F5", "KEY_F5", 0.80f, 0.05f, 44f, 36f, 0.68f),
        ControlButtonData("btn_inv", "INV", "KEY_E", 0.88f, 0.05f, 48f, 36f, 0.68f),
        ControlButtonData("btn_drop", "Q", "KEY_Q", 0.66f, 0.76f, 46f, 46f, 0.68f)
    )

    fun defaultPresets(): List<ControlPreset> = listOf(
        ControlPreset(
            id = "preset_default",
            name = "Default Mobile",
            buttons = defaultButtons()
        )
    )

    val availableKeyCodes = listOf(
        "KEY_W", "KEY_A", "KEY_S", "KEY_D",
        "KEY_SPACE", "KEY_LSHIFT", "KEY_LCTRL",
        "MOUSE_LEFT", "MOUSE_RIGHT",
        "KEY_E", "KEY_Q", "KEY_F", "KEY_T",
        "KEY_ESC", "KEY_TAB", "KEY_F3", "KEY_F5",
        "KEY_1", "KEY_2", "KEY_3", "KEY_4", "KEY_5",
        "KEY_6", "KEY_7", "KEY_8", "KEY_9"
    )
}

object AnshStorage {
    private const val PREF_NAME = "ansh_launcher_storage_v1"
    private const val KEY_STATE_JSON = "saved_state_json"

    fun saveState(context: Context, state: AnshSavedState) {
        try {
            val root = JSONObject()

            // Accounts
            val accArr = JSONArray()
            state.accounts.forEach { acc ->
                accArr.put(JSONObject().apply {
                    put("username", acc.username)
                    put("accountType", acc.accountType)
                    put("email", acc.email)
                    put("status", acc.status)
                    put("customSkinPath", acc.customSkinPath ?: "")
                    put("customSkinUrl", acc.customSkinUrl ?: "")
                    put("isSlimSkin", acc.isSlimSkin)
                })
            }
            root.put("accounts", accArr)
            root.put("activeAccountIndex", state.activeAccountIndex)

            // Profiles
            val profArr = JSONArray()
            state.profiles.forEach { prof ->
                val modsArr = JSONArray()
                prof.mods.forEach { mod ->
                    modsArr.put(JSONObject().apply {
                        put("name", mod.name)
                        put("version", mod.version)
                        put("enabled", mod.enabled)
                        put("isBundledFpsMod", mod.isBundledFpsMod)
                    })
                }
                profArr.put(JSONObject().apply {
                    put("id", prof.id)
                    put("name", prof.name)
                    put("mcVersion", prof.mcVersion)
                    put("loader", prof.loader)
                    put("mods", modsArr)
                })
            }
            root.put("profiles", profArr)
            root.put("activeProfileIndex", state.activeProfileIndex)

            // Servers
            val srvArr = JSONArray()
            state.servers.forEach { srv ->
                srvArr.put(JSONObject().apply {
                    put("name", srv.name)
                    put("address", srv.address)
                    put("tag", srv.tag)
                    put("accentHex", srv.accentHex)
                })
            }
            root.put("servers", srvArr)

            // Friends
            val frArr = JSONArray()
            state.friends.forEach { fr ->
                frArr.put(JSONObject().apply {
                    put("name", fr.name)
                    put("activity", fr.activity)
                    put("isOnline", fr.isOnline)
                })
            }
            root.put("friends", frArr)

            // Chat Messages
            val msgArr = JSONArray()
            state.chatMessages.takeLast(100).forEach { msg ->
                msgArr.put(JSONObject().apply {
                    put("sender", msg.sender)
                    put("text", msg.text)
                    put("time", msg.time)
                    put("isMine", msg.isMine)
                })
            }
            root.put("chatMessages", msgArr)

            // Looks
            root.put("equippedCapeId", state.equippedCapeId)
            root.put("equippedCosmeticId", state.equippedCosmeticId)
            root.put("equippedSkinId", state.equippedSkinId)

            // Settings
            root.put("settings", JSONObject().apply {
                put("ramMb", state.settings.ramMb)
                put("renderer", state.settings.renderer)
                put("javaRuntime", state.settings.javaRuntime)
                put("customJvmArgs", state.settings.customJvmArgs)
                put("touchControlsScale", state.settings.touchControlsScale.toDouble())
                put("showFpsHud", state.settings.showFpsHud)
                put("fpsBoostMode", state.settings.fpsBoostMode)
                put("customTitleScreen", state.settings.customTitleScreen)
            })

            root.put("sessionsCount", state.sessionsCount)

            // Control Presets
            val presetsArr = JSONArray()
            state.controlPresets.forEach { preset ->
                presetsArr.put(presetToJson(preset))
            }
            root.put("controlPresets", presetsArr)
            root.put("activeControlPresetIndex", state.activeControlPresetIndex)

            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE_JSON, root.toString())
                .commit()
        } catch (_: Exception) {
        }
    }

    fun loadState(context: Context): AnshSavedState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE_JSON, null)
        if (raw.isNullOrBlank()) {
            return defaultSavedState()
        }
        return try {
            val root = JSONObject(raw)

            val accounts = mutableListOf<McAccount>()
            root.optJSONArray("accounts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val legacyMs = o.optBoolean("isMicrosoft", false)
                    val type = o.optString(
                        "accountType",
                        if (legacyMs) "Microsoft" else "Offline"
                    )
                    val skinPath = o.optString("customSkinPath", "").ifBlank { null }
                    val skinUrl = o.optString("customSkinUrl", "").ifBlank { null }
                    accounts.add(
                        McAccount(
                            username = o.optString("username", "Ansh"),
                            accountType = type,
                            email = o.optString("email", ""),
                            status = o.optString("status", "Ready"),
                            customSkinPath = skinPath,
                            customSkinUrl = skinUrl,
                            isSlimSkin = o.optBoolean("isSlimSkin", false)
                        )
                    )
                }
            }
            val finalAccounts = accounts.ifEmpty { AnshDefaults.defaultAccounts }

            val profiles = mutableListOf<McProfile>()
            root.optJSONArray("profiles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val mods = mutableListOf<ProfileMod>()
                    o.optJSONArray("mods")?.let { mArr ->
                        for (j in 0 until mArr.length()) {
                            val mo = mArr.getJSONObject(j)
                            mods.add(
                                ProfileMod(
                                    name = mo.optString("name", "Mod"),
                                    version = mo.optString("version", "1.0"),
                                    enabled = mo.optBoolean("enabled", true),
                                    isBundledFpsMod = mo.optBoolean("isBundledFpsMod", false)
                                )
                            )
                        }
                    }
                    profiles.add(
                        McProfile(
                            id = o.optString("id", "p_$i"),
                            name = o.optString("name", "1.21.11-Fabric"),
                            mcVersion = o.optString("mcVersion", AnshConfig.DEFAULT_MC_VERSION),
                            loader = o.optString("loader", "Fabric"),
                            mods = mods
                        )
                    )
                }
            }
            val finalProfiles = profiles.ifEmpty { AnshDefaults.defaultProfiles }

            val servers = mutableListOf<McServer>()
            root.optJSONArray("servers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    servers.add(
                        McServer(
                            name = o.optString("name", "Banana SMP"),
                            address = o.optString("address", "play.bananasmp.net"),
                            tag = o.optString("tag", "SMP"),
                            accentHex = o.optLong("accentHex", 0xFFFACC15)
                        )
                    )
                }
            }
            val finalServers = servers.ifEmpty { AnshDefaults.defaultServers }

            val friends = mutableListOf<FriendStatus>()
            root.optJSONArray("friends")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    friends.add(
                        FriendStatus(
                            name = o.optString("name", ""),
                            activity = o.optString("activity", "Added Friend"),
                            isOnline = o.optBoolean("isOnline", true)
                        )
                    )
                }
            }

            val messages = mutableListOf<ChatMessage>()
            root.optJSONArray("chatMessages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    messages.add(
                        ChatMessage(
                            sender = o.optString("sender", "Ansh"),
                            text = o.optString("text", ""),
                            time = o.optString("time", "Now"),
                            isMine = o.optBoolean("isMine", true)
                        )
                    )
                }
            }

            val sObj = root.optJSONObject("settings")
            val settings = if (sObj != null) {
                LauncherSettings(
                    ramMb = sObj.optInt("ramMb", 2048),
                    renderer = sObj.optString("renderer", "GL4ES (Fast)"),
                    javaRuntime = sObj.optString("javaRuntime", "Java 21 (1.21.x)"),
                    customJvmArgs = sObj.optString("customJvmArgs", "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions"),
                    touchControlsScale = sObj.optDouble("touchControlsScale", 1.0).toFloat(),
                    showFpsHud = sObj.optBoolean("showFpsHud", true),
                    fpsBoostMode = sObj.optBoolean("fpsBoostMode", true),
                    customTitleScreen = sObj.optBoolean("customTitleScreen", true)
                )
            } else {
                LauncherSettings()
            }

            val presets = mutableListOf<ControlPreset>()
            root.optJSONArray("controlPresets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    jsonToPreset(arr.getJSONObject(i))?.let { presets.add(it) }
                }
            }
            val finalPresets = presets.ifEmpty { AnshControlDefaults.defaultPresets() }

            AnshSavedState(
                accounts = finalAccounts,
                activeAccountIndex = root.optInt("activeAccountIndex", 0).coerceIn(0, finalAccounts.lastIndex),
                profiles = finalProfiles,
                activeProfileIndex = root.optInt("activeProfileIndex", 0).coerceIn(0, finalProfiles.lastIndex),
                servers = finalServers,
                friends = friends,
                chatMessages = messages,
                equippedCapeId = root.optString("equippedCapeId", "cape_ansh"),
                equippedCosmeticId = root.optString("equippedCosmeticId", "cos_cap"),
                equippedSkinId = root.optString("equippedSkinId", "skin_default"),
                settings = settings,
                sessionsCount = root.optInt("sessionsCount", 0),
                controlPresets = finalPresets,
                activeControlPresetIndex = root.optInt("activeControlPresetIndex", 0).coerceIn(0, finalPresets.lastIndex)
            )
        } catch (_: Exception) {
            defaultSavedState()
        }
    }

    fun presetToJson(preset: ControlPreset): JSONObject {
        val btns = JSONArray()
        preset.buttons.forEach { b ->
            btns.put(JSONObject().apply {
                put("id", b.id)
                put("label", b.label)
                put("keyCode", b.keyCode)
                put("xFraction", b.xFraction.toDouble())
                put("yFraction", b.yFraction.toDouble())
                put("widthDp", b.widthDp.toDouble())
                put("heightDp", b.heightDp.toDouble())
                put("opacity", b.opacity.toDouble())
                put("bgColorHex", b.bgColorHex)
            })
        }
        return JSONObject().apply {
            put("id", preset.id)
            put("name", preset.name)
            put("buttons", btns)
        }
    }

    fun jsonToPreset(obj: JSONObject, fallbackName: String = "Custom Control"): ControlPreset? {
        return try {
            val name = obj.optString("name", fallbackName).ifBlank { fallbackName }
            val id = obj.optString("id", "preset_${System.currentTimeMillis()}")
            val btns = mutableListOf<ControlButtonData>()
            val arr = obj.optJSONArray("buttons")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val b = arr.getJSONObject(i)
                    btns.add(
                        ControlButtonData(
                            id = b.optString("id", "b_${System.currentTimeMillis()}_$i"),
                            label = b.optString("label", "BTN"),
                            keyCode = b.optString("keyCode", "KEY_SPACE"),
                            xFraction = b.optDouble("xFraction", 0.5).toFloat().coerceIn(0f, 0.92f),
                            yFraction = b.optDouble("yFraction", 0.5).toFloat().coerceIn(0f, 0.88f),
                            widthDp = b.optDouble("widthDp", 54.0).toFloat().coerceIn(30f, 140f),
                            heightDp = b.optDouble("heightDp", 54.0).toFloat().coerceIn(30f, 140f),
                            opacity = b.optDouble("opacity", 0.72).toFloat().coerceIn(0.15f, 1f),
                            bgColorHex = b.optLong("bgColorHex", 0xFF1F2430)
                        )
                    )
                }
            }
            ControlPreset(
                id = id,
                name = name,
                buttons = btns.ifEmpty { AnshControlDefaults.defaultButtons() }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveControlPresetToFile(context: Context, preset: ControlPreset): File {
        val dir = File(context.getExternalFilesDir(null), "AnshLauncher/controls")
        if (!dir.exists()) dir.mkdirs()
        val safeName = preset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, "$safeName.json")
        file.writeText(presetToJson(preset).toString(2))
        return file
    }

    private fun defaultSavedState(): AnshSavedState = AnshSavedState(
        accounts = AnshDefaults.defaultAccounts,
        activeAccountIndex = 0,
        profiles = AnshDefaults.defaultProfiles,
        activeProfileIndex = 0,
        servers = AnshDefaults.defaultServers,
        friends = emptyList(),
        chatMessages = emptyList(),
        equippedCapeId = "cape_ansh",
        equippedCosmeticId = "cos_cap",
        equippedSkinId = "skin_default",
        settings = LauncherSettings(),
        sessionsCount = 0,
        controlPresets = AnshControlDefaults.defaultPresets(),
        activeControlPresetIndex = 0
    )
}

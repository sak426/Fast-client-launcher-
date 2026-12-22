package com.ansh.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ControlButtonData(
    val id: String,
    val label: String,
    val keyCode: String = "",
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Float = 54f,
    val heightDp: Float = 54f,
    val opacity: Float = 0.72f,
    val bgColorHex: Long = 0xFF1F2430,
    val controlType: String = "BUTTON", // "BUTTON", "JOYSTICK", "DRAWER"
    val keyCodes: List<String> = if (keyCode.isNotBlank()) listOf(keyCode) else emptyList(),
    val cornerRadiusDp: Float = 10f,
    val borderWidthDp: Float = 1.2f,
    val borderColorHex: Long = 0xFFFF7A1A,
    val isToggle: Boolean = false,
    val isSwipeable: Boolean = false,
    val passThrough: Boolean = false,
    val displayInGame: Boolean = true,
    val displayInMenu: Boolean = true,
    val drawerOrientation: String = "DOWN", // "DOWN", "UP", "LEFT", "RIGHT", "FREE"
    val drawerButtons: List<ControlButtonData> = emptyList()
) {
    fun effectiveKeyCodes(): List<String> {
        val list = keyCodes.filter { it.isNotBlank() }.take(4)
        return if (list.isNotEmpty()) list else listOfNotNull(keyCode.takeIf { it.isNotBlank() })
    }
}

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

    val availableKeyCodes: List<String> = listOf(
        "NONE",
        "MOUSE_PRI",
        "MOUSE_SEC",
        "MOUSE_MID",
        "MOUSE_TOGGLE",
        "SCROLL_UP",
        "SCROLL_DOWN",
        "KEYBOARD",
        "TOGGLE_CONTROLS",
        "KEY_W",
        "KEY_A",
        "KEY_S",
        "KEY_D",
        "KEY_SPACE",
        "KEY_LSHIFT",
        "KEY_LCTRL",
        "KEY_E",
        "KEY_Q",
        "KEY_F",
        "KEY_T",
        "KEY_TAB",
        "KEY_ESC",
        "KEY_F1",
        "KEY_F3",
        "KEY_F5",
        "KEY_1",
        "KEY_2",
        "KEY_3",
        "KEY_4",
        "KEY_5",
        "KEY_6",
        "KEY_7",
        "KEY_8",
        "KEY_9"
    )

    val drawerOrientations: List<String> = listOf("DOWN", "UP", "LEFT", "RIGHT", "FREE")

    fun mjLauncherDefaultButtons(): List<ControlButtonData> = listOf(
        ControlButtonData("btn_chat", "CHAT", "KEY_T", 0.04f, 0.05f, 52f, 38f),
        ControlButtonData("btn_esc", "ESC", "KEY_ESC", 0.14f, 0.05f, 48f, 38f),
        ControlButtonData("btn_kb", "KEYBOARD", "KEYBOARD", 0.04f, 0.17f, 62f, 38f),
        ControlButtonData("btn_f3", "F3", "KEY_F3", 0.04f, 0.30f, 44f, 38f),
        ControlButtonData("btn_tab", "TAB", "KEY_TAB", 0.42f, 0.05f, 50f, 38f),
        ControlButtonData("btn_f", "F", "KEY_F", 0.42f, 0.17f, 44f, 44f),
        ControlButtonData("btn_q", "Q", "KEY_Q", 0.55f, 0.17f, 44f, 44f),
        ControlButtonData("btn_3rd", "3RD", "KEY_F5", 0.82f, 0.05f, 48f, 38f),
        ControlButtonData("btn_mouse", "MOUSE", "MOUSE_TOGGLE", 0.90f, 0.05f, 58f, 38f),
        ControlButtonData(
            id = "joy_move",
            label = "",
            keyCode = "JOYSTICK_WASD",
            xFraction = 0.08f,
            yFraction = 0.60f,
            widthDp = 112f,
            heightDp = 112f,
            controlType = "JOYSTICK",
            cornerRadiusDp = 56f
        ),
        ControlButtonData("btn_gui", "GUI", "TOGGLE_CONTROLS", 0.04f, 0.86f, 46f, 36f),
        ControlButtonData("btn_pri", "PRI", "MOUSE_PRI", 0.76f, 0.50f, 58f, 58f, passThrough = true),
        ControlButtonData("btn_sec", "SEC", "MOUSE_SEC", 0.87f, 0.50f, 58f, 58f, passThrough = true),
        ControlButtonData("btn_shift", "SHIFT", "KEY_LSHIFT", 0.73f, 0.72f, 54f, 50f, isToggle = true),
        ControlButtonData("btn_jump", "JUMP", "KEY_SPACE", 0.84f, 0.72f, 62f, 56f),
        ControlButtonData("btn_inv", "INV", "KEY_E", 0.64f, 0.84f, 50f, 44f)
    )

    fun defaultButtons(): List<ControlButtonData> = listOf(
        ControlButtonData("w_up", "W", "KEY_W", 0.12f, 0.58f, 52f, 52f, isSwipeable = true),
        ControlButtonData("w_left", "A", "KEY_A", 0.05f, 0.71f, 52f, 52f, isSwipeable = true),
        ControlButtonData("w_down", "S", "KEY_S", 0.12f, 0.83f, 52f, 52f, isSwipeable = true),
        ControlButtonData("w_right", "D", "KEY_D", 0.19f, 0.71f, 52f, 52f, isSwipeable = true),
        ControlButtonData("w_jump", "JUMP", "KEY_SPACE", 0.85f, 0.72f, 62f, 58f),
        ControlButtonData("w_shift", "SNEAK", "KEY_LSHIFT", 0.74f, 0.74f, 56f, 50f, isToggle = true),
        ControlButtonData("w_pri", "PRI", "MOUSE_PRI", 0.76f, 0.50f, 58f, 56f, passThrough = true),
        ControlButtonData("w_sec", "SEC", "MOUSE_SEC", 0.87f, 0.50f, 58f, 56f, passThrough = true),
        ControlButtonData("w_inv", "INV", "KEY_E", 0.64f, 0.84f, 50f, 44f),
        ControlButtonData("w_esc", "ESC", "KEY_ESC", 0.04f, 0.05f, 48f, 38f),
        ControlButtonData("w_mouse", "MOUSE", "MOUSE_TOGGLE", 0.90f, 0.05f, 58f, 38f)
    )

    fun defaultPresets(): List<ControlPreset> = listOf(
        ControlPreset("preset_mj_default", "MJLauncher Default", mjLauncherDefaultButtons()),
        ControlPreset("preset_wasd_default", "Default Mobile (WASD)", defaultButtons())
    )
}

object AnshStorage {
    private const val PREF_NAME = "ansh_launcher_prefs"
    private const val KEY_STATE_JSON = "saved_state_v2"

    fun loadState(context: Context): AnshSavedState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return defaultState()
        return try {
            val root = JSONObject(raw)

            val accounts = parseAccounts(root.optJSONArray("accounts"))
                .ifEmpty { AnshDefaults.defaultAccounts }
            val profiles = parseProfiles(root.optJSONArray("profiles"))
                .ifEmpty { AnshDefaults.defaultProfiles }
            val servers = parseServers(root.optJSONArray("servers"))
                .ifEmpty { AnshDefaults.defaultServers }
            val friends = parseFriends(root.optJSONArray("friends"))
            val chatMessages = parseChat(root.optJSONArray("chatMessages"))
            val presets = parsePresets(root.optJSONArray("controlPresets"))
                .ifEmpty { AnshControlDefaults.defaultPresets() }

            val sObj = root.optJSONObject("settings")
            val settings = if (sObj != null) {
                LauncherSettings(
                    ramMb = sObj.optInt("ramMb", 2048),
                    renderer = sObj.optString("renderer", "GL4ES (Fast)"),
                    javaRuntime = sObj.optString("javaRuntime", "Java 21 (1.21.x)"),
                    fpsBoostMode = sObj.optBoolean("fpsBoostMode", true),
                    showFpsHud = sObj.optBoolean("showFpsHud", true),
                    customTitleScreen = sObj.optBoolean("customTitleScreen", true)
                )
            } else {
                LauncherSettings()
            }

            AnshSavedState(
                accounts = accounts,
                activeAccountIndex = root.optInt("activeAccountIndex", 0).coerceIn(0, accounts.lastIndex),
                profiles = profiles,
                activeProfileIndex = root.optInt("activeProfileIndex", 0).coerceIn(0, profiles.lastIndex),
                servers = servers,
                friends = friends,
                chatMessages = chatMessages,
                equippedCapeId = root.optString("equippedCapeId", "cape_ansh"),
                equippedCosmeticId = root.optString("equippedCosmeticId", "cos_none"),
                equippedSkinId = root.optString("equippedSkinId", "skin_default"),
                settings = settings,
                sessionsCount = root.optInt("sessionsCount", 0),
                controlPresets = presets,
                activeControlPresetIndex = root.optInt("activeControlPresetIndex", 0).coerceIn(0, presets.lastIndex)
            )
        } catch (_: Exception) {
            defaultState()
        }
    }

    fun saveState(context: Context, state: AnshSavedState) {
        try {
            val root = JSONObject().apply {
                put("accounts", JSONArray().apply {
                    state.accounts.forEach { acc ->
                        put(JSONObject().apply {
                            put("username", acc.username)
                            put("accountType", acc.accountType)
                            put("customSkinPath", acc.customSkinPath ?: "")
                            put("customSkinUrl", acc.customSkinUrl ?: "")
                            put("isSlimSkin", acc.isSlimSkin)
                        })
                    }
                })
                put("activeAccountIndex", state.activeAccountIndex)
                put("profiles", JSONArray().apply {
                    state.profiles.forEach { prof ->
                        put(JSONObject().apply {
                            put("id", prof.id)
                            put("name", prof.name)
                            put("mcVersion", prof.mcVersion)
                            put("loader", prof.loader)
                            put("mods", JSONArray().apply {
                                prof.mods.forEach { m ->
                                    put(JSONObject().apply {
                                        put("name", m.name)
                                        put("version", m.version)
                                        put("enabled", m.enabled)
                                        put("isBundledFpsMod", m.isBundledFpsMod)
                                    })
                                }
                            })
                        })
                    }
                })
                put("activeProfileIndex", state.activeProfileIndex)
                put("servers", JSONArray().apply {
                    state.servers.forEach { srv ->
                        put(JSONObject().apply {
                            put("name", srv.name)
                            put("address", srv.address)
                            put("tag", srv.tag)
                            put("accentHex", srv.accentHex)
                            put("iconGlyph", srv.iconGlyph)
                            put("customIconPath", srv.customIconPath ?: "")
                        })
                    }
                })
                put("friends", JSONArray().apply {
                    state.friends.forEach { f ->
                        put(JSONObject().apply {
                            put("name", f.name)
                            put("activity", f.activity)
                            put("isOnline", f.isOnline)
                        })
                    }
                })
                put("chatMessages", JSONArray().apply {
                    state.chatMessages.forEach { c ->
                        put(JSONObject().apply {
                            put("sender", c.sender)
                            put("text", c.text)
                            put("time", c.time)
                            put("isMine", c.isMine)
                        })
                    }
                })
                put("equippedCapeId", state.equippedCapeId)
                put("equippedCosmeticId", state.equippedCosmeticId)
                put("equippedSkinId", state.equippedSkinId)
                put("settings", JSONObject().apply {
                    put("ramMb", state.settings.ramMb)
                    put("renderer", state.settings.renderer)
                    put("javaRuntime", state.settings.javaRuntime)
                    put("fpsBoostMode", state.settings.fpsBoostMode)
                    put("showFpsHud", state.settings.showFpsHud)
                    put("customTitleScreen", state.settings.customTitleScreen)
                })
                put("sessionsCount", state.sessionsCount)
                put("controlPresets", JSONArray().apply {
                    state.controlPresets.forEach { preset -> put(presetToJson(preset)) }
                })
                put("activeControlPresetIndex", state.activeControlPresetIndex)
            }

            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE_JSON, root.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    fun presetToJson(preset: ControlPreset): JSONObject {
        return JSONObject().apply {
            put("id", preset.id)
            put("name", preset.name)
            put("buttons", JSONArray().apply {
                preset.buttons.forEach { btn -> put(buttonToJson(btn)) }
            })
        }
    }

    fun jsonToPreset(obj: JSONObject, fallbackName: String = "Custom Control"): ControlPreset? {
        return try {
            val id = obj.optString("id", "preset_${System.currentTimeMillis()}")
            val name = obj.optString("name", fallbackName).ifBlank { fallbackName }
            val arr = obj.optJSONArray("buttons") ?: return null
            val list = mutableListOf<ControlButtonData>()
            for (i in 0 until arr.length()) {
                val bObj = arr.optJSONObject(i) ?: continue
                list.add(jsonToButton(bObj, i))
            }
            ControlPreset(id = id, name = name, buttons = list)
        } catch (_: Exception) {
            null
        }
    }

    fun saveControlPresetToFile(context: Context, preset: ControlPreset): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "AnshLauncher/controls")
        if (!dir.exists()) dir.mkdirs()
        val safeName = preset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "controlmap" }
        val file = File(dir, "$safeName.json")
        file.writeText(presetToJson(preset).toString(2))
        return file
    }

    private fun buttonToJson(btn: ControlButtonData): JSONObject {
        val keys = btn.effectiveKeyCodes()
        return JSONObject().apply {
            put("id", btn.id)
            put("label", btn.label)
            put("keyCode", keys.firstOrNull() ?: btn.keyCode)
            put("keyCodes", JSONArray().apply { keys.forEach { put(it) } })
            put("xFraction", btn.xFraction.toDouble())
            put("yFraction", btn.yFraction.toDouble())
            put("widthDp", btn.widthDp.toDouble())
            put("heightDp", btn.heightDp.toDouble())
            put("opacity", btn.opacity.toDouble())
            put("bgColorHex", btn.bgColorHex)
            put("controlType", btn.controlType)
            put("cornerRadiusDp", btn.cornerRadiusDp.toDouble())
            put("borderWidthDp", btn.borderWidthDp.toDouble())
            put("borderColorHex", btn.borderColorHex)
            put("isToggle", btn.isToggle)
            put("isSwipeable", btn.isSwipeable)
            put("passThrough", btn.passThrough)
            put("displayInGame", btn.displayInGame)
            put("displayInMenu", btn.displayInMenu)
            put("drawerOrientation", btn.drawerOrientation)
            put("drawerButtons", JSONArray().apply {
                btn.drawerButtons.forEach { sub -> put(buttonToJson(sub)) }
            })
        }
    }

    private fun jsonToButton(obj: JSONObject, index: Int): ControlButtonData {
        val legacyKey = obj.optString("keyCode", "")
        val parsedKeys = mutableListOf<String>()
        val keysArr = obj.optJSONArray("keyCodes")
        if (keysArr != null) {
            for (i in 0 until keysArr.length()) {
                val k = keysArr.optString(i, "")
                if (k.isNotBlank()) parsedKeys.add(k)
            }
        }
        if (parsedKeys.isEmpty() && legacyKey.isNotBlank()) {
            parsedKeys.add(legacyKey)
        }

        val subList = mutableListOf<ControlButtonData>()
        val subArr = obj.optJSONArray("drawerButtons")
        if (subArr != null) {
            for (i in 0 until subArr.length()) {
                val subObj = subArr.optJSONObject(i) ?: continue
                subList.add(jsonToButton(subObj, i))
            }
        }

        return ControlButtonData(
            id = obj.optString("id", "btn_${System.currentTimeMillis()}_$index"),
            label = obj.optString("label", "BTN"),
            keyCode = parsedKeys.firstOrNull() ?: legacyKey,
            xFraction = obj.optDouble("xFraction", 0.45).toFloat(),
            yFraction = obj.optDouble("yFraction", 0.45).toFloat(),
            widthDp = obj.optDouble("widthDp", 54.0).toFloat(),
            heightDp = obj.optDouble("heightDp", 54.0).toFloat(),
            opacity = obj.optDouble("opacity", 0.72).toFloat(),
            bgColorHex = obj.optLong("bgColorHex", 0xFF1F2430),
            controlType = obj.optString("controlType", "BUTTON"),
            keyCodes = parsedKeys.take(4),
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 10.0).toFloat(),
            borderWidthDp = obj.optDouble("borderWidthDp", 1.2).toFloat(),
            borderColorHex = obj.optLong("borderColorHex", 0xFFFF7A1A),
            isToggle = obj.optBoolean("isToggle", false),
            isSwipeable = obj.optBoolean("isSwipeable", false),
            passThrough = obj.optBoolean("passThrough", false),
            displayInGame = obj.optBoolean("displayInGame", true),
            displayInMenu = obj.optBoolean("displayInMenu", true),
            drawerOrientation = obj.optString("drawerOrientation", "DOWN"),
            drawerButtons = subList
        )
    }

    private fun defaultState(): AnshSavedState = AnshSavedState(
        accounts = AnshDefaults.defaultAccounts,
        activeAccountIndex = 0,
        profiles = AnshDefaults.defaultProfiles,
        activeProfileIndex = 0,
        servers = AnshDefaults.defaultServers,
        friends = emptyList(),
        chatMessages = emptyList(),
        equippedCapeId = "cape_ansh",
        equippedCosmeticId = "cos_none",
        equippedSkinId = "skin_default",
        settings = LauncherSettings(),
        sessionsCount = 0,
        controlPresets = AnshControlDefaults.defaultPresets(),
        activeControlPresetIndex = 0
    )

    private fun parseAccounts(arr: JSONArray?): List<McAccount> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            McAccount(
                username = o.optString("username", "Ansh"),
                accountType = o.optString("accountType", "Offline"),
                customSkinPath = o.optString("customSkinPath", "").ifBlank { null },
                customSkinUrl = o.optString("customSkinUrl", "").ifBlank { null },
                isSlimSkin = o.optBoolean("isSlimSkin", false)
            )
        }
    }

    private fun parseProfiles(arr: JSONArray?): List<McProfile> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val modsArr = o.optJSONArray("mods")
            val mods = if (modsArr != null) {
                (0 until modsArr.length()).mapNotNull { j ->
                    val m = modsArr.optJSONObject(j) ?: return@mapNotNull null
                    ProfileMod(
                        name = m.optString("name", ""),
                        version = m.optString("version", ""),
                        enabled = m.optBoolean("enabled", true),
                        isBundledFpsMod = m.optBoolean("isBundledFpsMod", false)
                    )
                }
            } else emptyList()
            McProfile(
                id = o.optString("id", "p_$i"),
                name = o.optString("name", "1.21.11-Fabric"),
                mcVersion = o.optString("mcVersion", AnshConfig.DEFAULT_MC_VERSION),
                loader = o.optString("loader", "Fabric"),
                mods = mods
            )
        }
    }

    private fun parseServers(arr: JSONArray?): List<McServer> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            McServer(
                name = o.optString("name", "Server"),
                address = o.optString("address", ""),
                tag = o.optString("tag", "Custom"),
                accentHex = o.optLong("accentHex", 0xFFFF7A1A),
                iconGlyph = o.optString("iconGlyph", ""),
                customIconPath = o.optString("customIconPath", "").ifBlank { null }
            )
        }
    }

    private fun parseFriends(arr: JSONArray?): List<FriendStatus> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            FriendStatus(
                name = o.optString("name", ""),
                activity = o.optString("activity", ""),
                isOnline = o.optBoolean("isOnline", false)
            )
        }
    }

    private fun parseChat(arr: JSONArray?): List<ChatMessage> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ChatMessage(
                sender = o.optString("sender", ""),
                text = o.optString("text", ""),
                time = o.optString("time", ""),
                isMine = o.optBoolean("isMine", false)
            )
        }
    }

    private fun parsePresets(arr: JSONArray?): List<ControlPreset> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            jsonToPreset(o, "Control ${i + 1}")
        }
    }
}

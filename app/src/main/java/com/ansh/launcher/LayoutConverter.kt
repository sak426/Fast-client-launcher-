package com.ansh.launcher

import android.graphics.Point
import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

class LayoutConverter {

    companion object {
        private const val TARGET_VERSION = 9

        fun internalLoad(size: Point, jsonLayoutData: String): ConvertedLayout {
            val layoutJobj = JSONObject(jsonLayoutData)

            if (!layoutJobj.has("version")) {
                return convertV1Layout(size, layoutJobj)
            }

            val version = layoutJobj.getInt("version")
            if (version == 2) {
                return convertV2Layout(size, layoutJobj)
            }

            val layout = ConvertedLayout(
                version = version,
                scaledAt = layoutJobj.optDouble("scaledAt", 1.0).toFloat()
            )

            if (layout.version > TARGET_VERSION) {
                throw IllegalArgumentException(
                    "Layout version ${layout.version} is too new, only up to $TARGET_VERSION is supported"
                )
            }

            if (layout.version == 3 || layout.version == 4 || layout.version == 5) {
                convertV3To4Layout(layout)
            }

            if (layout.version == 6 || layout.version == 7) {
                convertV6To7Layout(layout)
            }

            if (layout.version == 8) {
                convertV8Layout(layout)
            }

            return layout
        }

        fun convertV6To7Layout(layout: ConvertedLayout) {
            for (data in layout.mJoystickDataList) {
                if (data.height > data.width) {
                    val ratio = data.height / data.width
                    data.dynamicX = data.dynamicX.replace("\${height}", "($ratio * \${height})")
                    data.dynamicY = data.dynamicY.replace("\${height}", "($ratio * \${height})") +
                        " + (${ratio - 1} * \${height})"
                    data.height = data.width
                }
            }
            layout.version = 8
        }

        private fun convertV3To4Layout(layout: ConvertedLayout) {
            for (data in layout.mControlDataList) {
                convertStrokeWidth(data)
            }
            for (data in layout.mDrawerDataList) {
                convertStrokeWidth(data.properties)
                for (subButtonData in data.buttonProperties) {
                    convertStrokeWidth(subButtonData)
                }
            }
            layout.version = 6
        }

        private fun convertV2Layout(size: Point, oldLayoutJson: JSONObject): ConvertedLayout {
            val layout = ConvertedLayout(
                version = 9,
                scaledAt = oldLayoutJson.optDouble("scaledAt", 1.0).toFloat()
            )
            val layoutMainArray = oldLayoutJson.optJSONArray("mControlDataList") ?: JSONArray()
            for (i in 0 until layoutMainArray.length()) {
                val button = layoutMainArray.getJSONObject(i)
                val nButton = ConvertedControlData(
                    name = button.optString("name", ""),
                    dynamicX = button.optString("dynamicX", ""),
                    dynamicY = button.optString("dynamicY", ""),
                    width = button.optInt("width", 54).toFloat(),
                    height = button.optInt("height", 54).toFloat(),
                    strokeWidth = button.optDouble("strokeWidth", 0.0).toFloat()
                )
                if (nButton.dynamicX.isBlank() && button.has("x")) {
                    val ratio = button.getDouble("x") / size.x
                    nButton.dynamicX = "$ratio * \${screen_width}"
                }
                if (nButton.dynamicY.isBlank() && button.has("y")) {
                    val ratio = button.getDouble("y") / size.y
                    nButton.dynamicY = "$ratio * \${screen_height}"
                }
                convertKeycodes(nButton.keycodes)
                convertStrokeWidth(nButton)
                layout.mControlDataList.add(nButton)
            }

            val layoutDrawerArray = oldLayoutJson.optJSONArray("mDrawerDataList") ?: JSONArray()
            for (i in 0 until layoutDrawerArray.length()) {
                val button = layoutDrawerArray.getJSONObject(i)
                val buttonProperties = button.optJSONObject("properties") ?: JSONObject()
                val props = ConvertedControlData(
                    name = buttonProperties.optString("name", ""),
                    dynamicX = buttonProperties.optString("dynamicX", ""),
                    dynamicY = buttonProperties.optString("dynamicY", ""),
                    width = buttonProperties.optInt("width", 54).toFloat(),
                    height = buttonProperties.optInt("height", 54).toFloat(),
                    strokeWidth = buttonProperties.optDouble("strokeWidth", 0.0).toFloat()
                )
                if (props.dynamicX.isBlank() && buttonProperties.has("x")) {
                    val ratio = buttonProperties.getDouble("x") / size.x
                    props.dynamicX = "$ratio * \${screen_width}"
                }
                if (props.dynamicY.isBlank() && buttonProperties.has("y")) {
                    val ratio = buttonProperties.getDouble("y") / size.y
                    props.dynamicY = "$ratio * \${screen_height}"
                }
                convertKeycodes(props.keycodes)
                convertStrokeWidth(props)
                val drawer = ConvertedDrawerData(properties = props)
                val subArray = button.optJSONArray("buttonProperties") ?: JSONArray()
                for (j in 0 until subArray.length()) {
                    val subObj = subArray.getJSONObject(j)
                    val subBtn = ConvertedControlData(
                        name = subObj.optString("name", ""),
                        strokeWidth = subObj.optDouble("strokeWidth", 0.0).toFloat()
                    )
                    convertKeycodes(subBtn.keycodes)
                    convertStrokeWidth(subBtn)
                    drawer.buttonProperties.add(subBtn)
                }
                layout.mDrawerDataList.add(drawer)
            }
            return layout
        }

        private fun convertV1Layout(size: Point, oldLayoutJson: JSONObject): ConvertedLayout {
            val empty = ConvertedLayout(version = 9)
            val layoutMainArray = oldLayoutJson.optJSONArray("mControlDataList") ?: JSONArray()
            for (i in 0 until layoutMainArray.length()) {
                val button = layoutMainArray.getJSONObject(i)
                val keycodes = intArrayOf(
                    KeyEvent.KEYCODE_UNKNOWN, KeyEvent.KEYCODE_UNKNOWN,
                    KeyEvent.KEYCODE_UNKNOWN, KeyEvent.KEYCODE_UNKNOWN
                )
                var dynamicX = button.optString("dynamicX", "")
                var dynamicY = button.optString("dynamicY", "")
                if (dynamicX.isBlank() && button.has("x")) {
                    val ratio = button.getDouble("x") / size.x
                    dynamicX = "$ratio * \${screen_width}"
                }
                if (dynamicY.isBlank() && button.has("y")) {
                    val ratio = button.getDouble("y") / size.y
                    dynamicY = "$ratio * \${screen_height}"
                }

                var nextIdx = 0
                if (button.optBoolean("holdShift", false)) {
                    keycodes[nextIdx] = KeyEvent.KEYCODE_SHIFT_LEFT
                    nextIdx++
                }
                if (button.optBoolean("holdCtrl", false)) {
                    keycodes[nextIdx] = KeyEvent.KEYCODE_CTRL_LEFT
                    nextIdx++
                }
                if (button.optBoolean("holdAlt", false)) {
                    keycodes[nextIdx] = KeyEvent.KEYCODE_ALT_LEFT
                    nextIdx++
                }
                keycodes[nextIdx] = keyCodeFromGLFW(button.optInt("keycode", 0))

                val nButton = ConvertedControlData(
                    name = button.optString("name", ""),
                    dynamicX = dynamicX,
                    dynamicY = dynamicY,
                    width = button.optInt("width", 54).toFloat(),
                    height = button.optInt("height", 54).toFloat(),
                    opacity = ((button.optInt("transparency", 0) - 100) * -1) / 100f,
                    passThruEnabled = button.optBoolean("passThruEnabled", false),
                    isToggle = button.optBoolean("isToggle", false),
                    bgColor = 0x4d000000,
                    strokeWidth = 0f,
                    cornerRadius = if (button.optBoolean("isRound", false)) 35f else 0f,
                    keycodes = keycodes
                )
                empty.mControlDataList.add(nButton)
            }
            empty.scaledAt = oldLayoutJson.optDouble("scaledAt", 1.0).toFloat()
            return empty
        }

        private fun convertV8Layout(layout: ConvertedLayout) {
            for (data in layout.mControlDataList) {
                convertKeycodes(data.keycodes)
            }
            for (drawerData in layout.mDrawerDataList) {
                convertKeycodes(drawerData.properties.keycodes)
                for (data in drawerData.buttonProperties) {
                    convertKeycodes(data.keycodes)
                }
            }
            for (data in layout.mJoystickDataList) {
                convertKeycodes(data.keycodes)
            }
            layout.version = 9
        }

        private fun convertKeycodes(keycodes: IntArray) {
            for (i in keycodes.indices) {
                if (keycodes[i] > 0) {
                    keycodes[i] = keyCodeFromGLFW(keycodes[i])
                }
            }
        }

        private fun convertStrokeWidth(data: ConvertedControlData) {
            data.strokeWidth = computeStrokeWidth(data.strokeWidth, data.width, data.height).toFloat()
        }

        fun computeStrokeWidth(widthInPercent: Float, width: Float, height: Float): Int {
            val maxSize = maxOf(width, height)
            return ((maxSize / 2f) * (widthInPercent / 100f)).toInt()
        }

        fun keyCodeFromGLFW(keycode: Int): Int = when (keycode.toShort()) {
            LwjglGlfwKeycode.GLFW_KEY_SPACE -> KeyEvent.KEYCODE_SPACE
            LwjglGlfwKeycode.GLFW_KEY_APOSTROPHE -> KeyEvent.KEYCODE_APOSTROPHE
            LwjglGlfwKeycode.GLFW_KEY_COMMA -> KeyEvent.KEYCODE_COMMA
            LwjglGlfwKeycode.GLFW_KEY_MINUS -> KeyEvent.KEYCODE_MINUS
            LwjglGlfwKeycode.GLFW_KEY_PERIOD -> KeyEvent.KEYCODE_PERIOD
            LwjglGlfwKeycode.GLFW_KEY_SLASH -> KeyEvent.KEYCODE_SLASH
            LwjglGlfwKeycode.GLFW_KEY_0 -> KeyEvent.KEYCODE_0
            LwjglGlfwKeycode.GLFW_KEY_1 -> KeyEvent.KEYCODE_1
            LwjglGlfwKeycode.GLFW_KEY_2 -> KeyEvent.KEYCODE_2
            LwjglGlfwKeycode.GLFW_KEY_3 -> KeyEvent.KEYCODE_3
            LwjglGlfwKeycode.GLFW_KEY_4 -> KeyEvent.KEYCODE_4
            LwjglGlfwKeycode.GLFW_KEY_5 -> KeyEvent.KEYCODE_5
            LwjglGlfwKeycode.GLFW_KEY_6 -> KeyEvent.KEYCODE_6
            LwjglGlfwKeycode.GLFW_KEY_7 -> KeyEvent.KEYCODE_7
            LwjglGlfwKeycode.GLFW_KEY_8 -> KeyEvent.KEYCODE_8
            LwjglGlfwKeycode.GLFW_KEY_9 -> KeyEvent.KEYCODE_9
            LwjglGlfwKeycode.GLFW_KEY_SEMICOLON -> KeyEvent.KEYCODE_SEMICOLON
            LwjglGlfwKeycode.GLFW_KEY_EQUAL -> KeyEvent.KEYCODE_EQUALS
            LwjglGlfwKeycode.GLFW_KEY_A -> KeyEvent.KEYCODE_A
            LwjglGlfwKeycode.GLFW_KEY_B -> KeyEvent.KEYCODE_B
            LwjglGlfwKeycode.GLFW_KEY_C -> KeyEvent.KEYCODE_C
            LwjglGlfwKeycode.GLFW_KEY_D -> KeyEvent.KEYCODE_D
            LwjglGlfwKeycode.GLFW_KEY_E -> KeyEvent.KEYCODE_E
            LwjglGlfwKeycode.GLFW_KEY_F -> KeyEvent.KEYCODE_F
            LwjglGlfwKeycode.GLFW_KEY_G -> KeyEvent.KEYCODE_G
            LwjglGlfwKeycode.GLFW_KEY_H -> KeyEvent.KEYCODE_H
            LwjglGlfwKeycode.GLFW_KEY_I -> KeyEvent.KEYCODE_I
            LwjglGlfwKeycode.GLFW_KEY_J -> KeyEvent.KEYCODE_J
            LwjglGlfwKeycode.GLFW_KEY_K -> KeyEvent.KEYCODE_K
            LwjglGlfwKeycode.GLFW_KEY_L -> KeyEvent.KEYCODE_L
            LwjglGlfwKeycode.GLFW_KEY_M -> KeyEvent.KEYCODE_M
            LwjglGlfwKeycode.GLFW_KEY_N -> KeyEvent.KEYCODE_N
            LwjglGlfwKeycode.GLFW_KEY_O -> KeyEvent.KEYCODE_O
            LwjglGlfwKeycode.GLFW_KEY_P -> KeyEvent.KEYCODE_P
            LwjglGlfwKeycode.GLFW_KEY_Q -> KeyEvent.KEYCODE_Q
            LwjglGlfwKeycode.GLFW_KEY_R -> KeyEvent.KEYCODE_R
            LwjglGlfwKeycode.GLFW_KEY_S -> KeyEvent.KEYCODE_S
            LwjglGlfwKeycode.GLFW_KEY_T -> KeyEvent.KEYCODE_T
            LwjglGlfwKeycode.GLFW_KEY_U -> KeyEvent.KEYCODE_U
            LwjglGlfwKeycode.GLFW_KEY_V -> KeyEvent.KEYCODE_V
            LwjglGlfwKeycode.GLFW_KEY_W -> KeyEvent.KEYCODE_W
            LwjglGlfwKeycode.GLFW_KEY_X -> KeyEvent.KEYCODE_X
            LwjglGlfwKeycode.GLFW_KEY_Y -> KeyEvent.KEYCODE_Y
            LwjglGlfwKeycode.GLFW_KEY_Z -> KeyEvent.KEYCODE_Z
            LwjglGlfwKeycode.GLFW_KEY_LEFT_BRACKET -> KeyEvent.KEYCODE_LEFT_BRACKET
            LwjglGlfwKeycode.GLFW_KEY_BACKSLASH -> KeyEvent.KEYCODE_BACKSLASH
            LwjglGlfwKeycode.GLFW_KEY_RIGHT_BRACKET -> KeyEvent.KEYCODE_RIGHT_BRACKET
            LwjglGlfwKeycode.GLFW_KEY_GRAVE_ACCENT -> KeyEvent.KEYCODE_GRAVE
            LwjglGlfwKeycode.GLFW_KEY_ESCAPE -> KeyEvent.KEYCODE_ESCAPE
            LwjglGlfwKeycode.GLFW_KEY_ENTER -> KeyEvent.KEYCODE_ENTER
            LwjglGlfwKeycode.GLFW_KEY_TAB -> KeyEvent.KEYCODE_TAB
            LwjglGlfwKeycode.GLFW_KEY_BACKSPACE -> KeyEvent.KEYCODE_DEL
            LwjglGlfwKeycode.GLFW_KEY_INSERT -> KeyEvent.KEYCODE_INSERT
            LwjglGlfwKeycode.GLFW_KEY_DELETE -> KeyEvent.KEYCODE_FORWARD_DEL
            LwjglGlfwKeycode.GLFW_KEY_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
            LwjglGlfwKeycode.GLFW_KEY_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            LwjglGlfwKeycode.GLFW_KEY_UP -> KeyEvent.KEYCODE_DPAD_UP
            LwjglGlfwKeycode.GLFW_KEY_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
            LwjglGlfwKeycode.GLFW_KEY_PAGE_UP -> KeyEvent.KEYCODE_PAGE_UP
            LwjglGlfwKeycode.GLFW_KEY_PAGE_DOWN -> KeyEvent.KEYCODE_PAGE_DOWN
            LwjglGlfwKeycode.GLFW_KEY_HOME -> KeyEvent.KEYCODE_MOVE_HOME
            LwjglGlfwKeycode.GLFW_KEY_END -> KeyEvent.KEYCODE_MOVE_END
            LwjglGlfwKeycode.GLFW_KEY_CAPS_LOCK -> KeyEvent.KEYCODE_CAPS_LOCK
            LwjglGlfwKeycode.GLFW_KEY_SCROLL_LOCK -> KeyEvent.KEYCODE_SCROLL_LOCK
            LwjglGlfwKeycode.GLFW_KEY_NUM_LOCK -> KeyEvent.KEYCODE_NUM_LOCK
            LwjglGlfwKeycode.GLFW_KEY_PRINT_SCREEN -> KeyEvent.KEYCODE_SYSRQ
            LwjglGlfwKeycode.GLFW_KEY_PAUSE -> KeyEvent.KEYCODE_BREAK
            LwjglGlfwKeycode.GLFW_KEY_F1 -> KeyEvent.KEYCODE_F1
            LwjglGlfwKeycode.GLFW_KEY_F2 -> KeyEvent.KEYCODE_F2
            LwjglGlfwKeycode.GLFW_KEY_F3 -> KeyEvent.KEYCODE_F3
            LwjglGlfwKeycode.GLFW_KEY_F4 -> KeyEvent.KEYCODE_F4
            LwjglGlfwKeycode.GLFW_KEY_F5 -> KeyEvent.KEYCODE_F5
            LwjglGlfwKeycode.GLFW_KEY_F6 -> KeyEvent.KEYCODE_F6
            LwjglGlfwKeycode.GLFW_KEY_F7 -> KeyEvent.KEYCODE_F7
            LwjglGlfwKeycode.GLFW_KEY_F8 -> KeyEvent.KEYCODE_F8
            LwjglGlfwKeycode.GLFW_KEY_F9 -> KeyEvent.KEYCODE_F9
            LwjglGlfwKeycode.GLFW_KEY_F10 -> KeyEvent.KEYCODE_F10
            LwjglGlfwKeycode.GLFW_KEY_F11 -> KeyEvent.KEYCODE_F11
            LwjglGlfwKeycode.GLFW_KEY_F12 -> KeyEvent.KEYCODE_F12
            LwjglGlfwKeycode.GLFW_KEY_KP_0 -> KeyEvent.KEYCODE_NUMPAD_0
            LwjglGlfwKeycode.GLFW_KEY_KP_1 -> KeyEvent.KEYCODE_NUMPAD_1
            LwjglGlfwKeycode.GLFW_KEY_KP_2 -> KeyEvent.KEYCODE_NUMPAD_2
            LwjglGlfwKeycode.GLFW_KEY_KP_3 -> KeyEvent.KEYCODE_NUMPAD_3
            LwjglGlfwKeycode.GLFW_KEY_KP_4 -> KeyEvent.KEYCODE_NUMPAD_4
            LwjglGlfwKeycode.GLFW_KEY_KP_5 -> KeyEvent.KEYCODE_NUMPAD_5
            LwjglGlfwKeycode.GLFW_KEY_KP_6 -> KeyEvent.KEYCODE_NUMPAD_6
            LwjglGlfwKeycode.GLFW_KEY_KP_7 -> KeyEvent.KEYCODE_NUMPAD_7
            LwjglGlfwKeycode.GLFW_KEY_KP_8 -> KeyEvent.KEYCODE_NUMPAD_8
            LwjglGlfwKeycode.GLFW_KEY_KP_9 -> KeyEvent.KEYCODE_NUMPAD_9
            LwjglGlfwKeycode.GLFW_KEY_KP_DECIMAL -> KeyEvent.KEYCODE_NUMPAD_DOT
            LwjglGlfwKeycode.GLFW_KEY_KP_DIVIDE -> KeyEvent.KEYCODE_NUMPAD_DIVIDE
            LwjglGlfwKeycode.GLFW_KEY_KP_SUBTRACT -> KeyEvent.KEYCODE_NUMPAD_SUBTRACT
            LwjglGlfwKeycode.GLFW_KEY_KP_ADD -> KeyEvent.KEYCODE_NUMPAD_ADD
            LwjglGlfwKeycode.GLFW_KEY_KP_ENTER -> KeyEvent.KEYCODE_NUMPAD_ENTER
            LwjglGlfwKeycode.GLFW_KEY_KP_EQUAL -> KeyEvent.KEYCODE_NUMPAD_EQUALS
            LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT -> KeyEvent.KEYCODE_SHIFT_LEFT
            LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL -> KeyEvent.KEYCODE_CTRL_LEFT
            LwjglGlfwKeycode.GLFW_KEY_LEFT_ALT -> KeyEvent.KEYCODE_ALT_LEFT
            LwjglGlfwKeycode.GLFW_KEY_RIGHT_SHIFT -> KeyEvent.KEYCODE_SHIFT_RIGHT
            LwjglGlfwKeycode.GLFW_KEY_RIGHT_CONTROL -> KeyEvent.KEYCODE_CTRL_RIGHT
            LwjglGlfwKeycode.GLFW_KEY_RIGHT_ALT -> KeyEvent.KEYCODE_ALT_RIGHT
            else -> KeyEvent.KEYCODE_UNKNOWN
        }
    }
}

data class ConvertedControlData(
    var name: String = "",
    var dynamicX: String = "",
    var dynamicY: String = "",
    var width: Float = 54f,
    var height: Float = 54f,
    var opacity: Float = 0.72f,
    var passThruEnabled: Boolean = false,
    var isToggle: Boolean = false,
    var bgColor: Long = 0x4d000000,
    var strokeWidth: Float = 0f,
    var cornerRadius: Float = 0f,
    var keycodes: IntArray = intArrayOf(
        KeyEvent.KEYCODE_UNKNOWN, KeyEvent.KEYCODE_UNKNOWN,
        KeyEvent.KEYCODE_UNKNOWN, KeyEvent.KEYCODE_UNKNOWN
    )
)

data class ConvertedDrawerData(
    var properties: ConvertedControlData = ConvertedControlData(),
    val buttonProperties: MutableList<ConvertedControlData> = mutableListOf()
)

data class ConvertedJoystickData(
    var dynamicX: String = "",
    var dynamicY: String = "",
    var width: Float = 110f,
    var height: Float = 110f,
    var keycodes: IntArray = intArrayOf()
)

data class ConvertedLayout(
    var version: Int = 9,
    var scaledAt: Float = 1f,
    val mControlDataList: MutableList<ConvertedControlData> = mutableListOf(),
    val mDrawerDataList: MutableList<ConvertedDrawerData> = mutableListOf(),
    val mJoystickDataList: MutableList<ConvertedJoystickData> = mutableListOf()
)

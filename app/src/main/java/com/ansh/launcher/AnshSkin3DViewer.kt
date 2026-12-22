package com.ansh.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SkinPose(val label: String) {
    IDLE("Idle"),
    WALK("Walk"),
    WAVE("Wave")
}

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class Vec2(val x: Float, val y: Float)

private data class BoxFaces(
    val front: Bitmap,
    val back: Bitmap,
    val right: Bitmap,
    val left: Bitmap,
    val top: Bitmap,
    val bottom: Bitmap
)

private data class SkinTexturePack(
    val head: BoxFaces,
    val hat: BoxFaces?,
    val body: BoxFaces,
    val rightArm: BoxFaces,
    val leftArm: BoxFaces,
    val rightLeg: BoxFaces,
    val leftLeg: BoxFaces
)

private data class RenderQuad(
    val p0: Vec2,
    val p1: Vec2,
    val p2: Vec2,
    val p3: Vec2,
    val avgZ: Float,
    val bitmap: Bitmap,
    val shade: Float
)

object AnshSkinLoader {
    private val memoryCache = mutableMapOf<String, Bitmap>()
    private val capeCache = mutableMapOf<String, Bitmap>()

    suspend fun loadSkinBitmap(
        username: String,
        customSkinPath: String? = null,
        customSkinUrl: String? = null
    ): Bitmap = withContext(Dispatchers.IO) {
        val cacheKey = "${customSkinPath.orEmpty()}|${customSkinUrl.orEmpty()}|${username.trim()}"
        memoryCache[cacheKey]?.let { return@withContext it }

        if (!customSkinPath.isNullOrBlank()) {
            try {
                val file = File(customSkinPath)
                if (file.exists()) {
                    val bmp = BitmapFactory.decodeFile(file.absolutePath)
                    if (bmp != null) {
                        val normalized = normalizeSkinBitmap(bmp)
                        memoryCache[cacheKey] = normalized
                        return@withContext normalized
                    }
                }
            } catch (_: Exception) {
            }
        }

        if (!customSkinUrl.isNullOrBlank()) {
            downloadBitmap(customSkinUrl.trim())?.let { bmp ->
                val normalized = normalizeSkinBitmap(bmp)
                memoryCache[cacheKey] = normalized
                return@withContext normalized
            }
        }

        val cleanName = username.trim().ifBlank { "Steve" }
        val urls = listOf(
            "https://minotar.net/skin/$cleanName",
            "https://mc-heads.net/skin/$cleanName"
        )
        for (u in urls) {
            downloadBitmap(u)?.let { bmp ->
                val normalized = normalizeSkinBitmap(bmp)
                memoryCache[cacheKey] = normalized
                return@withContext normalized
            }
        }

        createDefaultAnshSkin()
    }

    suspend fun loadCapeBitmap(
        context: Context,
        customCapePath: String? = null,
        customCapeUrl: String? = null,
        fallbackColorHex: Long? = null,
        usesLogo: Boolean = false
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${customCapePath.orEmpty()}|${customCapeUrl.orEmpty()}|${fallbackColorHex ?: -1L}|$usesLogo"
        capeCache[cacheKey]?.let { return@withContext it }

        if (!customCapePath.isNullOrBlank()) {
            try {
                val file = File(customCapePath)
                if (file.exists()) {
                    val raw = BitmapFactory.decodeFile(file.absolutePath)
                    if (raw != null) {
                        val processed = extractCapeFace(raw)
                        capeCache[cacheKey] = processed
                        return@withContext processed
                    }
                }
            } catch (_: Exception) {
            }
        }

        if (!customCapeUrl.isNullOrBlank()) {
            downloadBitmap(customCapeUrl.trim())?.let { raw ->
                val processed = extractCapeFace(raw)
                capeCache[cacheKey] = processed
                return@withContext processed
            }
        }

        if (fallbackColorHex != null) {
            val generated = createCapeTexture(context, fallbackColorHex, usesLogo)
            capeCache[cacheKey] = generated
            return@withContext generated
        }

        null
    }

    private fun extractCapeFace(raw: Bitmap): Bitmap {
        // Standard Minecraft 64x32 (or HD 2:1 ratio) cape sheet -> crop exact 10x16 back face
        if (raw.width >= 64 && raw.width == raw.height * 2) {
            val sx = raw.width / 64f
            val sy = raw.height / 32f
            return safeCrop(raw, 1, 1, 10, 16, sx, sy)
        }
        // Standard 22x17 OptiFine / custom cape sheet
        if (raw.width == 22 && raw.height == 17) {
            return safeCrop(raw, 1, 1, 10, 16, 1f, 1f)
        }
        // Otherwise user uploaded a direct image/banner -> use full image
        return raw
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AnshLauncher/1.2.0")
            }
            if (conn.responseCode == 200) {
                val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
                conn.disconnect()
                bmp
            } else {
                conn.disconnect()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeSkinBitmap(raw: Bitmap): Bitmap {
        if (raw.width >= 64 && raw.height >= 32) return raw
        return Bitmap.createScaledBitmap(raw, 64, 64, false)
    }

    fun createDefaultAnshSkin(): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val p = AndroidPaint().apply { isAntiAlias = false }

        p.color = AndroidColor.parseColor("#E8B896")
        c.drawRect(0f, 0f, 32f, 16f, p)

        p.color = AndroidColor.parseColor("#1A1C23")
        c.drawRect(8f, 0f, 16f, 8f, p)
        c.drawRect(8f, 8f, 16f, 10f, p)
        c.drawRect(0f, 8f, 8f, 12f, p)
        c.drawRect(16f, 8f, 24f, 12f, p)
        c.drawRect(24f, 8f, 32f, 14f, p)

        p.color = AndroidColor.WHITE
        c.drawRect(9f, 11f, 11f, 12f, p)
        c.drawRect(13f, 11f, 15f, 12f, p)
        p.color = AndroidColor.parseColor("#FF7A1A")
        c.drawRect(10f, 11f, 11f, 12f, p)
        c.drawRect(13f, 11f, 14f, 12f, p)

        p.color = AndroidColor.parseColor("#181B24")
        c.drawRect(16f, 16f, 40f, 32f, p)
        c.drawRect(40f, 16f, 56f, 32f, p)
        c.drawRect(32f, 48f, 48f, 64f, p)
        p.color = AndroidColor.parseColor("#FF7A1A")
        c.drawRect(22f, 23f, 26f, 27f, p)
        c.drawRect(34f, 23f, 38f, 27f, p)

        p.color = AndroidColor.parseColor("#E8B896")
        c.drawRect(44f, 29f, 52f, 32f, p)
        c.drawRect(36f, 61f, 44f, 64f, p)

        p.color = AndroidColor.parseColor("#101218")
        c.drawRect(0f, 16f, 16f, 32f, p)
        c.drawRect(16f, 48f, 32f, 64f, p)
        p.color = AndroidColor.parseColor("#FF7A1A")
        c.drawRect(0f, 30f, 16f, 32f, p)
        c.drawRect(16f, 62f, 32f, 64f, p)

        return bmp
    }

    fun createCapeTexture(context: Context, colorHex: Long, usesLogo: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(64, 102, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val paint = AndroidPaint().apply { isAntiAlias = true }

        val intColor = (colorHex and 0xFFFFFFFFL).toInt()
        c.drawColor(intColor)

        paint.style = AndroidPaint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = AndroidColor.argb(170, 255, 255, 255)
        c.drawRect(2f, 2f, 62f, 100f, paint)

        if (usesLogo) {
            try {
                val opts = BitmapFactory.Options().apply { inScaled = false }
                val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo, opts)
                if (logo != null) {
                    c.drawBitmap(logo, null, Rect(14, 32, 50, 68), null)
                }
            } catch (_: Exception) {
            }
        }
        return bmp
    }
}

private fun safeCrop(bmp: Bitmap, u: Int, v: Int, w: Int, h: Int, sx: Float, sy: Float): Bitmap {
    val x = (u * sx).toInt().coerceIn(0, (bmp.width - 1).coerceAtLeast(0))
    val y = (v * sy).toInt().coerceIn(0, (bmp.height - 1).coerceAtLeast(0))
    val cw = (w * sx).toInt().coerceAtLeast(1).coerceAtMost((bmp.width - x).coerceAtLeast(1))
    val ch = (h * sy).toInt().coerceAtLeast(1).coerceAtMost((bmp.height - y).coerceAtLeast(1))
    return Bitmap.createBitmap(bmp, x, y, cw, ch)
}

private fun buildBoxFaces(
    bmp: Bitmap,
    baseU: Int,
    baseV: Int,
    w: Int,
    h: Int,
    d: Int,
    sx: Float,
    sy: Float
): BoxFaces {
    return BoxFaces(
        top = safeCrop(bmp, baseU + d, baseV, w, d, sx, sy),
        bottom = safeCrop(bmp, baseU + d + w, baseV, w, d, sx, sy),
        right = safeCrop(bmp, baseU, baseV + d, d, h, sx, sy),
        front = safeCrop(bmp, baseU + d, baseV + d, w, h, sx, sy),
        left = safeCrop(bmp, baseU + d + w, baseV + d, d, h, sx, sy),
        back = safeCrop(bmp, baseU + d + w + d, baseV + d, w, h, sx, sy)
    )
}

private fun buildSkinPack(bmp: Bitmap, isSlim: Boolean): SkinTexturePack {
    val isLegacy = bmp.height <= bmp.width / 2
    val sx = bmp.width / 64f
    val sy = if (isLegacy) bmp.height / 32f else bmp.height / 64f
    val armW = if (isSlim) 3 else 4

    val head = buildBoxFaces(bmp, 0, 0, 8, 8, 8, sx, sy)
    val hat = if (!isLegacy) buildBoxFaces(bmp, 32, 0, 8, 8, 8, sx, sy) else null
    val body = buildBoxFaces(bmp, 16, 16, 8, 12, 4, sx, sy)
    val rightArm = buildBoxFaces(bmp, 40, 16, armW, 12, 4, sx, sy)
    val leftArm = if (!isLegacy) buildBoxFaces(bmp, 32, 48, armW, 12, 4, sx, sy) else rightArm
    val rightLeg = buildBoxFaces(bmp, 0, 16, 4, 12, 4, sx, sy)
    val leftLeg = if (!isLegacy) buildBoxFaces(bmp, 16, 48, 4, 12, 4, sx, sy) else rightLeg

    return SkinTexturePack(head, hat, body, rightArm, leftArm, rightLeg, leftLeg)
}

@Composable
fun AnshSkin3DViewer(
    username: String,
    modifier: Modifier = Modifier,
    customSkinPath: String? = null,
    customSkinUrl: String? = null,
    isSlim: Boolean = false,
    capeColorHex: Long? = null,
    capeUsesLogo: Boolean = false,
    customCapePath: String? = null,
    customCapeUrl: String? = null,
    showCape: Boolean = true,
    pose: SkinPose = SkinPose.IDLE,
    initialYawDeg: Float = 22f,
    autoRotate: Boolean = false
) {
    val context = LocalContext.current

    var skinBitmap by remember { mutableStateOf(AnshSkinLoader.createDefaultAnshSkin()) }
    LaunchedEffect(username, customSkinPath, customSkinUrl) {
        skinBitmap = AnshSkinLoader.loadSkinBitmap(username, customSkinPath, customSkinUrl)
    }

    val skinPack = remember(skinBitmap, isSlim) {
        buildSkinPack(skinBitmap, isSlim)
    }

    var capeBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(showCape, customCapePath, customCapeUrl, capeColorHex, capeUsesLogo) {
        capeBitmap = if (showCape) {
            AnshSkinLoader.loadCapeBitmap(
                context = context,
                customCapePath = customCapePath,
                customCapeUrl = customCapeUrl,
                fallbackColorHex = capeColorHex,
                usesLogo = capeUsesLogo
            )
        } else {
            null
        }
    }

    val capeEdgeBitmap = remember(capeBitmap, capeColorHex) {
        if (capeBitmap != null) {
            val edgeColor = try {
                capeBitmap!!.getPixel(0, 0)
            } catch (_: Exception) {
                ((capeColorHex ?: 0xFF14161DL) and 0xFFFFFFFFL).toInt()
            }
            Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).apply {
                eraseColor(edgeColor)
            }
        } else {
            null
        }
    }

    var yawRad by remember(initialYawDeg) { mutableFloatStateOf((initialYawDeg * PI / 180.0).toFloat()) }
    var pitchRad by remember { mutableFloatStateOf(-0.08f) }
    var isDragging by remember { mutableStateOf(false) }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pose, autoRotate) {
        while (true) {
            delay(20L)
            animTime += 0.065f
            if (autoRotate && !isDragging) {
                yawRad += 0.012f
            }
        }
    }

    val pixelPaint = remember {
        AndroidPaint().apply {
            isFilterBitmap = false
            isAntiAlias = false
        }
    }
    val shadePaint = remember {
        AndroidPaint().apply {
            style = AndroidPaint.Style.FILL
            isAntiAlias = true
        }
    }
    val polyMatrix = remember { AndroidMatrix() }
    val quadPath = remember { AndroidPath() }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false }
                ) { change, dragAmount ->
                    change.consume()
                    yawRad += dragAmount.x * 0.012f
                    pitchRad = (pitchRad - dragAmount.y * 0.008f).coerceIn(-0.62f, 0.62f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val minDim = size.width.coerceAtMost(size.height)
            val camDist = 98f
            val fov = minDim * 2.20f

            val cosY = cos(yawRad)
            val sinY = sin(yawRad)
            val cosP = cos(pitchRad)
            val sinP = sin(pitchRad)

            fun transformGlobal(v: Vec3): Vec3 {
                val rx = v.x * cosY + v.z * sinY
                val rz1 = -v.x * sinY + v.z * cosY
                val ry = v.y * cosP - rz1 * sinP
                val rz = v.y * sinP + rz1 * cosP
                return Vec3(rx, ry, rz)
            }

            fun project(v: Vec3): Vec2 {
                val depth = (camDist - v.z).coerceAtLeast(10f)
                val s = fov / depth
                return Vec2(cx + v.x * s, cy + v.y * s)
            }

            val allQuads = ArrayList<RenderQuad>(52)

            fun addFace(v0: Vec3, v1: Vec3, v2: Vec3, v3: Vec3, bmp: Bitmap, shade: Float, biasZ: Float = 0f) {
                val p0 = project(v0)
                val p1 = project(v1)
                val p2 = project(v2)
                val p3 = project(v3)
                val cross = (p1.x - p0.x) * (p3.y - p0.y) - (p1.y - p0.y) * (p3.x - p0.x)
                if (cross > 0.5f) {
                    val avgZ = ((v0.z + v1.z + v2.z + v3.z) * 0.25f) + biasZ
                    allQuads.add(RenderQuad(p0, p1, p2, p3, avgZ, bmp, shade))
                }
            }

            fun addCuboid(
                w: Float,
                h: Float,
                d: Float,
                pivot: Vec3,
                localOffset: Vec3,
                rotX: Float,
                rotZ: Float,
                faces: BoxFaces,
                biasZ: Float = 0f
            ) {
                val hw = w / 2f
                val hh = h / 2f
                val hd = d / 2f

                val cX = cos(rotX)
                val sX = sin(rotX)
                val cZ = cos(rotZ)
                val sZ = sin(rotZ)

                fun localToWorld(lx: Float, ly: Float, lz: Float): Vec3 {
                    val ox = lx + localOffset.x
                    val oy = ly + localOffset.y
                    val oz = lz + localOffset.z

                    val y1 = oy * cX - oz * sX
                    val z1 = oy * sX + oz * cX

                    val x2 = ox * cZ - y1 * sZ
                    val y2 = ox * sZ + y1 * cZ

                    return transformGlobal(Vec3(pivot.x + x2, pivot.y + y2, pivot.z + z1))
                }

                val flt = localToWorld(-hw, -hh, +hd)
                val frt = localToWorld(+hw, -hh, +hd)
                val frb = localToWorld(+hw, +hh, +hd)
                val flb = localToWorld(-hw, +hh, +hd)

                val blt = localToWorld(-hw, -hh, -hd)
                val brt = localToWorld(+hw, -hh, -hd)
                val brb = localToWorld(+hw, +hh, -hd)
                val blb = localToWorld(-hw, +hh, -hd)

                addFace(flt, frt, frb, flb, faces.front, 1.0f, biasZ)
                addFace(brt, blt, blb, brb, faces.back, 0.94f, biasZ)
                addFace(blt, flt, flb, blb, faces.right, 0.85f, biasZ)
                addFace(frt, brt, brb, frb, faces.left, 0.85f, biasZ)
                addFace(blt, brt, frt, flt, faces.top, 1.0f, biasZ)
                addFace(flb, frb, brb, blb, faces.bottom, 0.74f, biasZ)
            }

            val rightArmX: Float
            val leftArmX: Float
            val rightArmZ: Float
            val leftArmZ: Float
            val rightLegX: Float
            val leftLegX: Float
            val capeAngleX: Float

            when (pose) {
                SkinPose.WALK -> {
                    val swing = sin(animTime * 2.2f) * 0.48f
                    rightArmX = swing
                    leftArmX = -swing
                    rightArmZ = 0.14f
                    leftArmZ = -0.14f
                    rightLegX = -swing
                    leftLegX = swing
                    // Negative rotX swings the cape OUTWARD & BACKWARD (-Z) behind legs
                    capeAngleX = -0.34f - (sin(animTime * 4.4f) * 0.06f)
                }
                SkinPose.WAVE -> {
                    rightArmX = 2.35f
                    leftArmX = sin(animTime) * 0.06f
                    rightArmZ = -0.25f + sin(animTime * 3.5f) * 0.22f
                    leftArmZ = -0.12f
                    rightLegX = 0f
                    leftLegX = 0f
                    capeAngleX = -0.18f - sin(animTime * 1.4f) * 0.02f
                }
                SkinPose.IDLE -> {
                    val breath = sin(animTime * 1.2f) * 0.04f
                    rightArmX = breath
                    leftArmX = -breath
                    rightArmZ = 0.12f + breath * 0.25f
                    leftArmZ = -0.12f - breath * 0.25f
                    rightLegX = 0f
                    leftLegX = 0f
                    capeAngleX = -0.20f - sin(animTime * 1.4f) * 0.03f
                }
            }

            val armW = if (isSlim) 3f else 4f
            val armOffsetX = 4f + armW / 2f + 0.2f

            // Head & Hat
            addCuboid(8f, 8f, 8f, Vec3(0f, -10f, 0f), Vec3(0f, -4f, 0f), 0f, 0f, skinPack.head, biasZ = 0.2f)
            skinPack.hat?.let { hatFaces ->
                addCuboid(8.7f, 8.7f, 8.7f, Vec3(0f, -10f, 0f), Vec3(0f, -4f, 0f), 0f, 0f, hatFaces, biasZ = 0.35f)
            }

            // Torso, Arms, Legs
            addCuboid(8f, 12f, 4f, Vec3(0f, -4f, 0f), Vec3(0f, 0f, 0f), 0f, 0f, skinPack.body, biasZ = 0.1f)
            addCuboid(armW, 12f, 4f, Vec3(-armOffsetX, -8.4f, 0f), Vec3(0f, 4.4f, 0f), rightArmX, rightArmZ, skinPack.rightArm, biasZ = 0.18f)
            addCuboid(armW, 12f, 4f, Vec3(armOffsetX, -8.4f, 0f), Vec3(0f, 4.4f, 0f), leftArmX, leftArmZ, skinPack.leftArm, biasZ = 0.18f)
            addCuboid(4f, 12f, 4f, Vec3(-2f, 2f, 0f), Vec3(0f, 6f, 0f), rightLegX, 0f, skinPack.rightLeg, biasZ = 0.05f)
            addCuboid(4f, 12f, 4f, Vec3(2f, 2f, 0f), Vec3(0f, 6f, 0f), leftLegX, 0f, skinPack.leftLeg, biasZ = 0.05f)

            // True 3D Minecraft Cape: anchored at upper back (-2.15f), swinging BACKWARD (-Z) with negative rotX
            val cBmp = capeBitmap
            val cEdge = capeEdgeBitmap
            if (cBmp != null && cEdge != null) {
                val capeFaces = BoxFaces(
                    front = cBmp,
                    back = cBmp,
                    right = cEdge,
                    left = cEdge,
                    top = cEdge,
                    bottom = cEdge
                )
                addCuboid(
                    w = 9.8f,
                    h = 15.8f,
                    d = 0.9f,
                    pivot = Vec3(0f, -9.8f, -2.15f),
                    localOffset = Vec3(0f, 7.9f, -0.55f),
                    rotX = capeAngleX,
                    rotZ = 0f,
                    faces = capeFaces,
                    biasZ = 0f
                )
            }

            allQuads.sortBy { it.avgZ }

            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas

                for (q in allQuads) {
                    val bw = q.bitmap.width.toFloat()
                    val bh = q.bitmap.height.toFloat()
                    val src = floatArrayOf(0f, 0f, bw, 0f, bw, bh, 0f, bh)
                    val dst = floatArrayOf(q.p0.x, q.p0.y, q.p1.x, q.p1.y, q.p2.x, q.p2.y, q.p3.x, q.p3.y)

                    polyMatrix.reset()
                    if (polyMatrix.setPolyToPoly(src, 0, dst, 0, 4)) {
                        native.drawBitmap(q.bitmap, polyMatrix, pixelPaint)
                    }

                    if (q.shade < 0.99f) {
                        val alpha = ((1f - q.shade) * 145f).toInt().coerceIn(0, 120)
                        shadePaint.color = AndroidColor.argb(alpha, 0, 0, 0)
                        quadPath.reset()
                        quadPath.moveTo(q.p0.x, q.p0.y)
                        quadPath.lineTo(q.p1.x, q.p1.y)
                        quadPath.lineTo(q.p2.x, q.p2.y)
                        quadPath.lineTo(q.p3.x, q.p3.y)
                        quadPath.close()
                        native.drawPath(quadPath, shadePaint)
                    }
                }
            }
        }
    }
}

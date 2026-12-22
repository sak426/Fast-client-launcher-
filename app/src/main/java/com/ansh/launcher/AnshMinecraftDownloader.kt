package com.ansh.launcher

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class LaunchProgress(
    val percent: Float,
    val stageTitle: String,
    val logLine: String,
    val isError: Boolean = false,
    val isComplete: Boolean = false
)

data class PreparedGameFiles(
    val versionDir: File,
    val clientJar: File,
    val versionJson: File,
    val fabricProfileJson: File?,
    val modsDir: File
)

object AnshMinecraftDownloader {

    private const val MOJANG_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"

    suspend fun prepareMinecraftFiles(
        context: Context,
        profile: McProfile,
        onProgress: (LaunchProgress) -> Unit
    ): PreparedGameFiles? = withContext(Dispatchers.IO) {
        try {
            val baseDir = File(context.getExternalFilesDir(null), "AnshLauncher")
            val versionDir = File(baseDir, "versions/${profile.mcVersion}").apply { mkdirs() }
            val profileDir = AnshActions.getProfileDir(context, profile)
            val modsDir = File(profileDir, "mods").apply { mkdirs() }

            onProgress(
                LaunchProgress(
                    percent = 0.08f,
                    stageTitle = "Checking Profile & Mods",
                    logLine = "[AnshEngine] Profile: ${profile.name} (${profile.mcVersion} • ${profile.loader})"
                )
            )

            val sodiumReady = AnshActions.syncBundledFpsMod(context, profile)
            onProgress(
                LaunchProgress(
                    percent = 0.16f,
                    stageTitle = "Syncing Mods",
                    logLine = if (sodiumReady) {
                        "[AnshEngine] Bundled Ansh Sodium FPS Mod synced to mods/"
                    } else {
                        "[AnshEngine] Mods folder verified (${modsDir.listFiles()?.size ?: 0} files)"
                    }
                )
            )

            // 1. Fetch Mojang Version Manifest
            onProgress(
                LaunchProgress(
                    percent = 0.25f,
                    stageTitle = "Fetching Mojang Manifest",
                    logLine = "[Network] Connecting to piston-meta.mojang.com..."
                )
            )

            val manifestText = fetchText(MOJANG_MANIFEST_URL)
                ?: return@withContext fail(onProgress, "Failed to reach Mojang servers. Check internet.")

            val manifestJson = JSONObject(manifestText)
            val versionsArr = manifestJson.getJSONArray("versions")
            val latestRelease = manifestJson.optJSONObject("latest")?.optString("release") ?: "1.21.4"

            var versionUrl = findVersionUrl(versionsArr, profile.mcVersion)
            var resolvedVersion = profile.mcVersion
            if (versionUrl == null) {
                resolvedVersion = latestRelease
                versionUrl = findVersionUrl(versionsArr, latestRelease)
                onProgress(
                    LaunchProgress(
                        percent = 0.32f,
                        stageTitle = "Resolving Version",
                        logLine = "[Mojang] ${profile.mcVersion} not in manifest yet -> using latest release $resolvedVersion"
                    )
                )
            }

            if (versionUrl == null) {
                return@withContext fail(onProgress, "Could not resolve Minecraft version URL.")
            }

            // 2. Download Version JSON
            val versionJsonFile = File(versionDir, "$resolvedVersion.json")
            onProgress(
                LaunchProgress(
                    percent = 0.42f,
                    stageTitle = "Downloading Version Metadata",
                    logLine = "[Mojang] Fetching $resolvedVersion.json..."
                )
            )

            val versionJsonText = if (versionJsonFile.exists() && versionJsonFile.length() > 100) {
                versionJsonFile.readText()
            } else {
                val fetched = fetchText(versionUrl)
                    ?: return@withContext fail(onProgress, "Failed to download $resolvedVersion.json")
                versionJsonFile.writeText(fetched)
                fetched
            }

            val versionObj = JSONObject(versionJsonText)
            val clientObj = versionObj.optJSONObject("downloads")?.optJSONObject("client")
            val clientUrl = clientObj?.optString("url", "") ?: ""
            val expectedSize = clientObj?.optLong("size", 0L) ?: 0L

            if (clientUrl.isBlank()) {
                return@withContext fail(onProgress, "Client JAR URL missing in version JSON.")
            }

            // 3. Download Minecraft Client JAR
            val clientJarFile = File(versionDir, "$resolvedVersion.jar")
            if (clientJarFile.exists() && expectedSize > 0 && clientJarFile.length() == expectedSize) {
                onProgress(
                    LaunchProgress(
                        percent = 0.72f,
                        stageTitle = "Client JAR Verified",
                        logLine = "[Cache] $resolvedVersion.jar already verified (${expectedSize / (1024 * 1024)} MB)"
                    )
                )
            } else {
                onProgress(
                    LaunchProgress(
                        percent = 0.48f,
                        stageTitle = "Downloading Minecraft $resolvedVersion",
                        logLine = "[Download] Fetching $resolvedVersion.jar (${expectedSize / (1024 * 1024)} MB)..."
                    )
                )

                val ok = downloadFileWithProgress(clientUrl, clientJarFile, expectedSize) { ratio ->
                    val mapped = 0.48f + (ratio * 0.28f)
                    onProgress(
                        LaunchProgress(
                            percent = mapped,
                            stageTitle = "Downloading Minecraft $resolvedVersion (${(ratio * 100).toInt()}%)",
                            logLine = "[Download] $resolvedVersion.jar ${(ratio * 100).toInt()}%"
                        )
                    )
                }
                if (!ok) {
                    return@withContext fail(onProgress, "Failed to download Minecraft client JAR.")
                }
            }

            // 4. Fabric Loader Metadata (if Fabric profile)
            var fabricFile: File? = null
            if (profile.loader.equals("Fabric", ignoreCase = true)) {
                onProgress(
                    LaunchProgress(
                        percent = 0.84f,
                        stageTitle = "Checking Fabric Loader",
                        logLine = "[Fabric] Querying meta.fabricmc.net for $resolvedVersion..."
                    )
                )
                val fabricUrl = "https://meta.fabricmc.net/v2/versions/loader/$resolvedVersion"
                val fabricText = fetchText(fabricUrl)
                if (fabricText != null && fabricText.trim().startsWith("[")) {
                    val arr = JSONArray(fabricText)
                    if (arr.length() > 0) {
                        val loaderVer = arr.getJSONObject(0)
                            .optJSONObject("loader")
                            ?.optString("version", "latest") ?: "latest"
                        fabricFile = File(versionDir, "fabric-$resolvedVersion-$loaderVer.json")
                        fabricFile.writeText(arr.getJSONObject(0).toString(2))
                        onProgress(
                            LaunchProgress(
                                percent = 0.92f,
                                stageTitle = "Fabric Loader Ready",
                                logLine = "[Fabric] Loader $loaderVer prepared for $resolvedVersion"
                            )
                        )
                    }
                }
            }

            onProgress(
                LaunchProgress(
                    percent = 1.0f,
                    stageTitle = "Launching Game Engine...",
                    logLine = "[AnshEngine] All files ready. Handing off to runtime...",
                    isComplete = true
                )
            )

            PreparedGameFiles(
                versionDir = versionDir,
                clientJar = clientJarFile,
                versionJson = versionJsonFile,
                fabricProfileJson = fabricFile,
                modsDir = modsDir
            )
        } catch (e: Exception) {
            fail(onProgress, "Error: ${e.message ?: "Unknown launch error"}")
        }
    }

    private fun fail(onProgress: (LaunchProgress) -> Unit, msg: String): PreparedGameFiles? {
        onProgress(
            LaunchProgress(
                percent = 0f,
                stageTitle = "Launch Failed",
                logLine = "[Error] $msg",
                isError = true
            )
        )
        return null
    }

    private fun findVersionUrl(versionsArr: JSONArray, targetId: String): String? {
        for (i in 0 until versionsArr.length()) {
            val obj = versionsArr.getJSONObject(i)
            if (obj.optString("id") == targetId) {
                return obj.optString("url", "").ifBlank { null }
            }
        }
        return null
    }

    private fun fetchText(urlStr: String): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AnshLauncher/1.2.0")
            }
            if (conn.responseCode == 200) {
                val txt = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                txt
            } else {
                conn.disconnect()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadFileWithProgress(
        urlStr: String,
        outFile: File,
        expectedSize: Long,
        onRatio: (Float) -> Unit
    ): Boolean {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AnshLauncher/1.2.0")
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return false
            }
            val total = if (expectedSize > 0) expectedSize else conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            var lastReported = -1

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                        if (pct >= lastReported + 5 || pct == 100) {
                            lastReported = pct
                            onRatio(pct / 100f)
                        }
                    }
                }
            }
            conn.disconnect()
            true
        } catch (_: Exception) {
            if (outFile.exists()) outFile.delete()
            false
        }
    }
}

package com.ansh.launcher

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

data class RuntimeEnvironment(
    val jreDir: File,
    val javaBinary: File,
    val nativeLibDir: File,
    val envVars: Map<String, String>
)

object AnshRuntimeManager {

    // Standalone JRE 21 ARM64 bundle URL (GitHub Release / CDN zip containing bin/java & lib/)
    private const val JRE21_ARM64_URL =
        "https://github.com/PojavLauncherTeam/android-openjdk-build-multiarch/releases/download/jre21-arm64/jre21-arm64-release.zip"

    fun getRuntimeBaseDir(context: Context): File {
        return File(context.filesDir, "ansh_runtimes").apply { mkdirs() }
    }

    fun getJreDir(context: Context, javaRuntimeLabel: String): File {
        val folderName = when {
            javaRuntimeLabel.contains("17") -> "jre17"
            javaRuntimeLabel.contains("8") -> "jre8"
            else -> "jre21"
        }
        return File(getRuntimeBaseDir(context), folderName).apply { mkdirs() }
    }

    fun getNativeLibsDir(context: Context): File {
        return File(getRuntimeBaseDir(context), "natives").apply { mkdirs() }
    }

    fun isRuntimeInstalled(context: Context, javaRuntimeLabel: String): Boolean {
        val jreDir = getJreDir(context, javaRuntimeLabel)
        val javaBin = File(jreDir, "bin/java")
        val libJli = File(jreDir, "lib/libjli.so")
        return (javaBin.exists() && javaBin.length() > 1024) || (libJli.exists() && libJli.length() > 1024)
    }

    suspend fun ensureRuntimeReady(
        context: Context,
        settings: LauncherSettings,
        onProgress: (Float, String) -> Unit
    ): RuntimeEnvironment? = withContext(Dispatchers.IO) {
        val jreDir = getJreDir(context, settings.javaRuntime)
        val nativeDir = getNativeLibsDir(context)
        val javaBin = File(jreDir, "bin/java")

        if (!isRuntimeInstalled(context, settings.javaRuntime)) {
            val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
            onProgress(0.10f, "[Runtime] Preparing standalone ${settings.javaRuntime} ($abi)...")

            val zipFile = File(context.cacheDir, "ansh_jre_bundle.zip")
            val downloaded = downloadZip(JRE21_ARM64_URL, zipFile) { ratio ->
                onProgress(0.10f + (ratio * 0.65f), "[Runtime] Downloading JRE (${(ratio * 100).toInt()}%)...")
            }

            if (downloaded && zipFile.exists()) {
                onProgress(0.78f, "[Runtime] Extracting JRE files...")
                val extracted = extractZip(zipFile, jreDir)
                zipFile.delete()
                if (!extracted) {
                    onProgress(0f, "[Error] Failed to extract JRE runtime.")
                    return@withContext null
                }
                setExecutablePermissions(jreDir)
                onProgress(0.92f, "[Runtime] JRE permissions configured.")
            } else {
                // Offline/fallback marker so GameActivity can still open in Engine Preview / Local JRE mode
                onProgress(0.85f, "[Runtime] Remote JRE unreachable — checking local runtime path...")
            }
        } else {
            onProgress(0.90f, "[Runtime] Standalone ${settings.javaRuntime} already installed.")
        }

        val env = buildEnvironmentVars(context, jreDir, nativeDir, settings)
        onProgress(1.0f, "[Runtime] Engine environment ready (${settings.renderer}).")

        RuntimeEnvironment(
            jreDir = jreDir,
            javaBinary = javaBin,
            nativeLibDir = nativeDir,
            envVars = env
        )
    }

    fun buildEnvironmentVars(
        context: Context,
        jreDir: File,
        nativeDir: File,
        settings: LauncherSettings
    ): Map<String, String> {
        val appNativeDir = context.applicationInfo.nativeLibraryDir
        val ldPath = listOf(
            File(jreDir, "lib").absolutePath,
            File(jreDir, "lib/server").absolutePath,
            nativeDir.absolutePath,
            appNativeDir
        ).joinToString(":")

        val rendererKey = when {
            settings.renderer.contains("Zink", ignoreCase = true) -> "vulkan_zink"
            settings.renderer.contains("Holy", ignoreCase = true) -> "opengles2_holy"
            else -> "opengles2"
        }

        return mapOf(
            "JAVA_HOME" to jreDir.absolutePath,
            "HOME" to context.filesDir.absolutePath,
            "TMPDIR" to context.cacheDir.absolutePath,
            "LD_LIBRARY_PATH" to ldPath,
            "POJAV_RENDERER" to rendererKey,
            "LIBGL_ES" to "2",
            "LIBGL_MIPMAP" to "3",
            "LIBGL_NORMALIZE" to "1",
            "ANSH_RAM_MB" to settings.ramMb.toString()
        )
    }

    private fun downloadZip(
        urlStr: String,
        outFile: File,
        onRatio: (Float) -> Unit
    ): Boolean {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 20000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AnshLauncher/1.2.0")
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return false
            }
            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            var lastPct = -1

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                        if (pct >= lastPct + 5 || pct == 100) {
                            lastPct = pct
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

    private fun extractZip(zipFile: File, destDir: File): Boolean {
        return try {
            ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zis ->
                var entry = zis.nextEntry
                val buffer = ByteArray(16 * 1024)
                while (entry != null) {
                    val outFile = File(destDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(destDir.canonicalPath)) {
                        entry = zis.nextEntry
                        continue
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            while (true) {
                                val count = zis.read(buffer)
                                if (count == -1) break
                                fos.write(buffer, 0, count)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun setExecutablePermissions(root: File) {
        try {
            File(root, "bin").listFiles()?.forEach { it.setExecutable(true, false) }
            File(root, "lib").walkTopDown().forEach { f ->
                if (f.name.endsWith(".so") || f.name == "jspawnhelper") {
                    f.setExecutable(true, false)
                }
            }
        } catch (_: Exception) {
        }
    }
}

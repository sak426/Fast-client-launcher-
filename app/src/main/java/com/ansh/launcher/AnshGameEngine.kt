package com.ansh.launcher

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class GameLaunchSpec(
    val profileName: String,
    val mcVersion: String,
    val loader: String,
    val gameDirPath: String,
    val modsDirPath: String,
    val activeControlPresetName: String,
    val controlsFilePath: String,
    val ramMb: Int,
    val renderer: String,
    val javaRuntime: String,
    val jvmArgs: String,
    val playerName: String,
    val accountType: String,
    val bundledSodiumReady: Boolean
)

object AnshGameEngine {
    fun buildLaunchSpec(
        context: Context,
        profile: McProfile,
        account: McAccount,
        settings: LauncherSettings,
        controlPreset: ControlPreset
    ): GameLaunchSpec {
        val profileDir = AnshActions.getProfileDir(context, profile)
        val modsDir = File(profileDir, "mods")
        val sodiumReady = AnshActions.syncBundledFpsMod(context, profile)
        val controlsFile = AnshStorage.saveControlPresetToFile(context, controlPreset)

        return GameLaunchSpec(
            profileName = profile.name,
            mcVersion = profile.mcVersion,
            loader = profile.loader,
            gameDirPath = profileDir.absolutePath,
            modsDirPath = modsDir.absolutePath,
            activeControlPresetName = controlPreset.name,
            controlsFilePath = controlsFile.absolutePath,
            ramMb = settings.ramMb,
            renderer = settings.renderer,
            javaRuntime = settings.javaRuntime,
            jvmArgs = settings.customJvmArgs,
            playerName = account.username,
            accountType = account.accountType,
            bundledSodiumReady = sodiumReady
        )
    }

    fun writeLaunchManifest(context: Context, spec: GameLaunchSpec): File {
        val baseDir = File(spec.gameDirPath)
        if (!baseDir.exists()) baseDir.mkdirs()

        val enabledMods = File(spec.modsDirPath)
            .listFiles()
            ?.filter { it.isFile }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()

        val manifest = JSONObject().apply {
            put("launcher", AnshConfig.APP_NAME)
            put("version", AnshConfig.APP_VERSION)
            put("profile", spec.profileName)
            put("mcVersion", spec.mcVersion)
            put("loader", spec.loader)
            put("gameDir", spec.gameDirPath)
            put("modsDir", spec.modsDirPath)
            put("controlsPreset", spec.activeControlPresetName)
            put("controlsFile", spec.controlsFilePath)
            put("ramMb", spec.ramMb)
            put("renderer", spec.renderer)
            put("javaRuntime", spec.javaRuntime)
            put("jvmArgs", spec.jvmArgs)
            put("playerName", spec.playerName)
            put("accountType", spec.accountType)
            put("bundledSodiumReady", spec.bundledSodiumReady)
            put("detectedModFiles", JSONArray(enabledMods))
            put("discord", AnshConfig.DISCORD_URL)
        }

        val out = File(context.getExternalFilesDir(null), "AnshLauncher/last_launch_spec.json")
        out.parentFile?.mkdirs()
        out.writeText(manifest.toString(2))
        return out
    }

    fun tryLaunchExternalRuntime(context: Context, spec: GameLaunchSpec): Boolean {
        val candidatePackages = listOf(
            "com.mjlauncher.app",
            "net.kdt.pojavlaunch.mj",
            "net.kdt.pojavlaunch"
        )
        for (pkg in candidatePackages) {
            val intent: Intent? = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.putExtra("ansh_game_dir", spec.gameDirPath)
                intent.putExtra("ansh_mc_version", spec.mcVersion)
                intent.putExtra("ansh_player", spec.playerName)
                intent.putExtra("ansh_controls_file", spec.controlsFilePath)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            }
        }
        return false
    }
}

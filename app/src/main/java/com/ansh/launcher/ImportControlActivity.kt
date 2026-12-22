package com.ansh.launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class ImportControlActivity : Activity() {

    private var mUriData: Uri? = null
    private var mHasIntentChanged = true

    @Volatile
    private var mIsFileVerified = false

    private var mEditText: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layoutId = resources.getIdentifier("activity_import_control", "layout", packageName)
        val editId = resources.getIdentifier("editText_import_control_file_name", "id", packageName)
        if (layoutId == 0 || editId == 0) {
            finish()
            return
        }
        setContentView(layoutId)
        mEditText = findViewById(editId)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (intent != null) setIntent(intent)
        mHasIntentChanged = true
    }

    override fun onPostResume() {
        super.onPostResume()
        if (!mHasIntentChanged) return
        mIsFileVerified = false
        resolveUriData()
        val uri = mUriData
        if (uri == null) {
            finishAndRemoveTask()
            return
        }

        val rawName = queryDisplayName(uri) ?: "imported_control"
        mEditText?.setText(trimFileName(rawName))
        mHasIntentChanged = false

        Thread {
            val tempFile = File(controlMapDir(), "TMP_IMPORT_FILE.json")
            val copied = copyUriToFile(uri, tempFile)
            val valid = copied && verifyLayoutFile(tempFile)
            if (valid) {
                mIsFileVerified = true
            } else {
                tempFile.delete()
                runOnUiThread {
                    Toast.makeText(this, "Invalid control file", Toast.LENGTH_SHORT).show()
                    finishAndRemoveTask()
                }
            }
        }.start()
    }

    fun startImport(@Suppress("UNUSED_PARAMETER") view: View) {
        val fileName = trimFileName(mEditText?.text?.toString().orEmpty())
        if (!isFileNameValid(fileName)) {
            Toast.makeText(this, "Invalid or duplicate file name", Toast.LENGTH_SHORT).show()
            return
        }
        if (!mIsFileVerified) {
            Toast.makeText(this, "Verifying control file...", Toast.LENGTH_LONG).show()
            return
        }

        val tempFile = File(controlMapDir(), "TMP_IMPORT_FILE.json")
        val targetFile = File(controlMapDir(), "$fileName.json")
        if (tempFile.exists() && tempFile.renameTo(targetFile)) {
            Toast.makeText(applicationContext, "Control imported", Toast.LENGTH_SHORT).show()
        }
        finishAndRemoveTask()
    }

    private fun controlMapDir(): File {
        return File(getExternalFilesDir(null) ?: filesDir, "AnshLauncher/controls").apply { mkdirs() }
    }

    private fun copyUriToFile(uri: Uri, outFile: File): Boolean {
        return try {
            val input = contentResolver.openInputStream(uri) ?: return false
            input.use { ins ->
                FileOutputStream(outFile).use { outs ->
                    ins.copyTo(outs)
                }
            }
            true
        } catch (_: IOException) {
            false
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun resolveUriData() {
        mUriData = intent?.data
        if (mUriData != null) return
        try {
            mUriData = intent?.clipData?.getItemAt(0)?.uri
        } catch (_: Exception) {
        }
    }

    private fun isFileNameValid(fileName: String): Boolean {
        val clean = trimFileName(fileName)
        if (clean.isEmpty()) return false
        return !File(controlMapDir(), "$clean.json").exists()
    }

    private fun trimFileName(fileName: String): String {
        return fileName
            .replace(".json", "", ignoreCase = true)
            .replace(Regex("%.."), "/")
            .replace("/", "")
            .replace("\\", "")
            .trim()
    }

    private fun verifyLayoutFile(file: File): Boolean {
        return try {
            val obj = JSONObject(file.readText())
            (obj.has("version") && obj.has("mControlDataList")) || AnshStorage.jsonToPreset(obj) != null
        } catch (_: Exception) {
            false
        }
    }
}

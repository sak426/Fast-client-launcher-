package com.ansh.launcher

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.drawerlayout.widget.DrawerLayout

class CustomControlsActivity : ComponentActivity() {
    private lateinit var mDrawerLayout: DrawerLayout
    private lateinit var mDrawerNavigationView: ListView
    private lateinit var mControlLayout: ControlLayoutStub
    private var mCropperReceiver: CropperReceiver? = null
    private var mCropperLauncher: ActivityResultLauncher<*>? = null

    interface CropperReceiver {
        fun getAspectRatio(): Float
        fun getTargetMaxSide(): Int
        fun onCropped(contentBitmap: Bitmap)
        fun onFailed(exception: Exception)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Note: R.layout.activity_custom_controls, ControlLayoutStub, and CropperUtils
        // are direct equivalents of the MojoLauncher references in CustomControlsActivity.java.
        setContentView(R.layout.activity_custom_controls)

        mControlLayout = findViewById(R.id.customctrl_controllayout)
        mDrawerLayout = findViewById(R.id.customctrl_drawerlayout)
        mDrawerNavigationView = findViewById(R.id.customctrl_navigation_view)
        val mPullDrawerButton: View = findViewById(R.id.drawer_button)

        mPullDrawerButton.setOnClickListener {
            mDrawerLayout.openDrawer(mDrawerNavigationView)
        }
        mDrawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)

        val menuItems = resources.getStringArray(R.array.menu_customcontrol_customactivity)
        mDrawerNavigationView.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            menuItems
        )

        mDrawerNavigationView.setOnItemClickListener { _, _, position, _ ->
            when (position) {
                0 -> mControlLayout.addControlButton("New")
                1 -> mControlLayout.addDrawer()
                2 -> mControlLayout.addJoystickButton()
                3 -> mControlLayout.openLoadDialog()
                4 -> mControlLayout.openSaveDialog(this)
                5 -> mControlLayout.openSetDefaultDialog()
                6 -> {
                    try {
                        val fileName = mControlLayout.mLayoutFileName
                        val savedPath = mControlLayout.saveToDirectory(fileName)
                        val contentUri: Uri = Uri.parse(savedPath)

                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_STREAM, contentUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            type = "application/json"
                        }
                        startActivity(shareIntent)

                        val sendIntent = Intent.createChooser(shareIntent, fileName)
                        startActivity(sendIntent)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            mDrawerLayout.closeDrawers()
        }

        mControlLayout.setModifiable(true)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        mControlLayout.post {
            try {
                mControlLayout.loadLayout(DEFAULT_CTRL_PATH)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun startCropping(cropperReceiver: CropperReceiver) {
        mCropperReceiver = cropperReceiver
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!mControlLayout.askToExit(this)) {
            super.onBackPressed()
        }
    }

    fun exitEditor() {
        super.finish()
    }

    fun getAspectRatio(): Float = mCropperReceiver?.getAspectRatio() ?: 1f

    fun getTargetMaxSide(): Int = mCropperReceiver?.getTargetMaxSide() ?: 128

    fun onCropped(contentBitmap: Bitmap) {
        mCropperReceiver?.onCropped(contentBitmap)
    }

    fun onFailed(exception: Exception) {
        mCropperReceiver?.onFailed(exception)
    }

    companion object {
        private const val DEFAULT_CTRL_PATH = "default.json"
    }
}

interface ControlLayoutStub {
    var mLayoutFileName: String
    fun post(action: () -> Unit): Boolean
    fun setModifiable(modifiable: Boolean)
    fun addControlButton(name: String)
    fun addDrawer()
    fun addJoystickButton()
    fun openLoadDialog()
    fun openSaveDialog(activity: ComponentActivity)
    fun openSetDefaultDialog()
    fun saveToDirectory(fileName: String): String
    fun loadLayout(path: String)
    fun askToExit(activity: ComponentActivity): Boolean
}

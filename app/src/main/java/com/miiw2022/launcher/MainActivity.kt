package com.miiw2022.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("miiw_launcher", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var folderButton: Button
    private lateinit var backgroundImage: ImageView
    private val pickFolder = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        render()
        loadGameBackground()
    }

    private fun render() {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(8, 11, 14))
        }

        backgroundImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.rgb(17, 22, 25))
        }
        root.addView(backgroundImage, FrameLayout.LayoutParams(-1, -1))

        // Dark cinematic overlay keeps menu text readable over the in-game screenshot.
        val shade = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xF20A0D10.toInt(), 0xB80A0D10.toInt(), 0x550A0D10)
            )
        }
        root.addView(shade, FrameLayout.LayoutParams(-1, -1))

        val topLine = View(this).apply { setBackgroundColor(Color.rgb(151, 190, 65)) }
        val lineParams = FrameLayout.LayoutParams(5, -1, Gravity.START)
        root.addView(topLine, lineParams)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(54), dp(24), dp(28), dp(24))
        }

        content.addView(label("TASK FORCE 141  /  ANDROID DEPLOYMENT", 11, Color.rgb(174, 198, 125), true))
        content.addView(space(12))
        content.addView(label("MODERN", 18, Color.LTGRAY, true))
        content.addView(label("WARFARE", 46, Color.WHITE, true))
        val titleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(label("II", 47, Color.rgb(160, 197, 76), true))
        titleRow.addView(label("  2022", 17, Color.LTGRAY, true))
        content.addView(titleRow)
        content.addView(space(8))
        content.addView(label("MIIW 2022  •  PC EDITION LAUNCHER", 12, Color.rgb(205, 210, 207), true))
        content.addView(space(28))

        val play = actionButton("ИГРАТЬ", true) { onPlayPressed() }
        content.addView(play, LinearLayout.LayoutParams(dp(260), dp(58)))
        content.addView(space(12))
        val settings = actionButton("НАСТРОЙКИ", false) { showSettings() }
        content.addView(settings, LinearLayout.LayoutParams(dp(260), dp(54)))

        content.addView(space(22))
        status = label("", 11, Color.rgb(200, 210, 190), false)
        content.addView(status)

        val contentParams = FrameLayout.LayoutParams(-1, -1, Gravity.START or Gravity.CENTER_VERTICAL)
        root.addView(content, contentParams)

        val footer = label("MIIW MOBILE  /  SNAPDRAGON 685 PROFILE", 9, 0x99FFFFFF.toInt(), true).apply {
            letterSpacing = 0.12f
            setPadding(0, 0, dp(24), dp(16))
            gravity = Gravity.END or Gravity.BOTTOM
        }
        root.addView(footer, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        updateFolderStatus()
    }

    private fun loadGameBackground() {
        val cached = File(filesDir, "mwii_menu_background.jpg")
        if (cached.exists() && cached.length() > 20_000) {
            runCatching { BitmapFactory.decodeFile(cached.absolutePath) }.getOrNull()?.let {
                backgroundImage.setImageBitmap(it)
            }
            return
        }
        Thread {
            try {
                val url = URL("https://gmedia.playstation.com/is/image/SIEPDC/cod-mwii-screenshot-02-en-9jun22?%24100px%24=1600x900")
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 12000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                connection.inputStream.use { input -> cached.outputStream().use { output -> input.copyTo(output) } }
                connection.disconnect()
                val bitmap = BitmapFactory.decodeFile(cached.absolutePath)
                if (bitmap != null) runOnUiThread { backgroundImage.setImageBitmap(bitmap) }
            } catch (_: Exception) {
                // Keep the dark tactical fallback if the device is offline.
            }
        }.start()
    }

    private fun onPlayPressed() {
        val folder = prefs.getString("game_folder", null)
        if (folder == null) {
            AlertDialog.Builder(this)
                .setTitle("Нужны файлы игры")
                .setMessage("Сначала выберите папку с файлами MIIW 2022. Сам запуск PC-версии ещё не подключён.")
                .setPositiveButton("ВЫБРАТЬ ПАПКУ") { _, _ -> chooseFolder() }
                .setNegativeButton("ЗАКРЫТЬ", null)
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Папка игры выбрана")
                .setMessage("Папка сохранена. Проверка файлов и запуск PC-версии будут подключены следующим этапом.")
                .setPositiveButton("ПОНЯТНО", null)
                .setNeutralButton("ИЗМЕНИТЬ ПАПКУ") { _, _ -> chooseFolder() }
                .show()
        }
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        letterSpacing = if (size >= 40) 0.045f else 0.08f
    }

    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }

    private fun actionButton(text: String, primary: Boolean, click: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        letterSpacing = 0.16f
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
        setTextColor(if (primary) Color.rgb(15, 19, 15) else Color.WHITE)
        val fill = if (primary) Color.rgb(166, 198, 83) else 0xB91A2022.toInt()
        val stroke = if (primary) Color.rgb(198, 220, 130) else 0xCCB8C0B0.toInt()
        background = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(2).toFloat()
            setStroke(dp(1), stroke)
        }
        setPadding(dp(18), 0, dp(18), 0)
        elevation = dp(3).toFloat()
        setOnClickListener { click() }
    }

    private fun chooseFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        startActivityForResult(intent, pickFolder)
    }

    @Deprecated("Legacy folder picker callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickFolder && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                prefs.edit().putString("game_folder", uri.toString()).apply()
                updateFolderStatus()
                Toast.makeText(this, "Папка сохранена", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateFolderStatus() {
        val uri = prefs.getString("game_folder", null)
        status.text = if (uri == null) "ФАЙЛЫ ИГРЫ: ПАПКА НЕ ВЫБРАНА" else "ФАЙЛЫ ИГРЫ: ПАПКА ВЫБРАНА"
    }

    private fun showSettings() {
        val options = arrayOf(
            "ВЫБРАТЬ ПАПКУ С ФАЙЛАМИ ИГРЫ",
            "ПРОФИЛЬ: SNAPDRAGON 685 / 6 GB RAM",
            "РАЗРЕШЕНИЕ: 960 × 540",
            "ОРИЕНТАЦИЯ: АЛЬБОМНАЯ / FULLSCREEN"
        )
        AlertDialog.Builder(this)
            .setTitle("НАСТРОЙКИ MIIW")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> chooseFolder()
                    else -> Toast.makeText(this, options[which], Toast.LENGTH_SHORT).show()
                }
            }
            .setPositiveButton("ГОТОВО", null)
            .show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}

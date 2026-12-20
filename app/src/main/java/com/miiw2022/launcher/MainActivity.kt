package com.miiw2022.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("miiw_launcher", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var folderButton: Button
    private val pickFolder = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        render()
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.rgb(10, 14, 20))
            setPadding(34, 22, 34, 22)
            gravity = Gravity.CENTER_VERTICAL
        }
        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 0, 28, 0)
        }
        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 12, 12, 12)
            setBackgroundColor(Color.rgb(18, 25, 34))
        }
        val eyebrow = label("PC GAME • ANDROID LAUNCHER", 12, Color.rgb(92, 190, 255), true)
        val title = label("MIIW 2022", 38, Color.WHITE, true)
        val subtitle = label("MOBILE LAUNCHER", 13, Color.LTGRAY, true)
        val description = label("Подготовка к запуску PC-версии на Android", 15, Color.rgb(190, 200, 211), false)
        left.addView(eyebrow); left.addView(title); left.addView(subtitle)
        left.addView(space(16)); left.addView(description)
        left.addView(space(22))
        val play = actionButton("ИГРАТЬ", Color.rgb(30, 120, 190)) {
            AlertDialog.Builder(this).setTitle("Файлы игры не найдены")
                .setMessage("Добавьте папку с файлами MIIW 2022. Сейчас это интерфейс-заглушка: запуск игры ещё не подключён.")
                .setPositiveButton("Выбрать папку") { _, _ -> chooseFolder() }
                .setNegativeButton("Закрыть", null).show()
        }
        left.addView(play, LinearLayout.LayoutParams(230, 52))
        left.addView(space(10))
        folderButton = actionButton("ВЫБРАТЬ ПАПКУ ИГРЫ", Color.rgb(38, 48, 60)) { chooseFolder() }
        left.addView(folderButton, LinearLayout.LayoutParams(230, 48))
        left.addView(space(10))
        left.addView(actionButton("НАСТРОЙКИ", Color.rgb(38, 48, 60)) { showSettings() }, LinearLayout.LayoutParams(230, 44))
        left.addView(space(18))
        status = label("", 12, Color.rgb(130, 190, 150), false)
        left.addView(status)
        right.addView(label("DEVICE PROFILE", 12, Color.rgb(92, 190, 255), true))
        right.addView(space(14))
        right.addView(label("Snapdragon 685", 22, Color.WHITE, true))
        right.addView(label("6 GB RAM • Adreno 610", 14, Color.LTGRAY, false))
        right.addView(space(22))
        right.addView(label("PERFORMANCE PRESET", 11, Color.rgb(92, 190, 255), true))
        right.addView(label("Balanced • 540p target", 16, Color.WHITE, true))
        right.addView(space(22))
        right.addView(label("BUILD 0.1.0 • PLACEHOLDER", 10, Color.GRAY, true))
        root.addView(left, LinearLayout.LayoutParams(0, -1, 1.15f))
        root.addView(right, LinearLayout.LayoutParams(0, -1, 0.85f))
        setContentView(root)
        updateFolderStatus()
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color)
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }
    private fun space(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, h) }
    private fun actionButton(text: String, color: Int, click: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; textSize = 12f; setTextColor(Color.WHITE)
        setBackgroundColor(color); setOnClickListener { click() }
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
        status.text = if (uri == null) "Папка игры: не выбрана" else "Папка игры выбрана • требуется проверка файлов"
        folderButton.text = if (uri == null) "ВЫБРАТЬ ПАПКУ ИГРЫ" else "ИЗМЕНИТЬ ПАПКУ ИГРЫ"
    }
    private fun showSettings() {
        val options = arrayOf("Профиль Snapdragon 685 / 6 GB", "Целевое разрешение: 960×540", "Полноэкранный альбомный режим")
        AlertDialog.Builder(this).setTitle("Настройки-заглушка").setItems(options) { _, which ->
            Toast.makeText(this, options[which], Toast.LENGTH_SHORT).show()
        }.setPositiveButton("Готово", null).show()
    }
}

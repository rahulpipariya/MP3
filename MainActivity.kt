package com.radio.mp3downloader

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var urlBox: EditText
    private lateinit var status: TextView
    private lateinit var historyBox: LinearLayout
    private val prefs by lazy { getSharedPreferences("mp3dl", MODE_PRIVATE) }
    private val dm by lazy { getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager }
    private val handler = Handler(Looper.getMainLooper())
    private var dark = false
    private var currentId: Long = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = prefs.getBoolean("dark", false)
        buildUi()
        refreshHistory()
    }

    private fun buildUi() {
        val bg = if (dark) Color.rgb(22, 22, 28) else Color.rgb(250, 249, 255)
        val fg = if (dark) Color.WHITE else Color.rgb(30, 28, 36)
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 26, 22, 20); setBackgroundColor(bg) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        val title = TextView(this).apply { text = "MP3 Downloader"; textSize = 26f; setTextColor(fg); gravity = Gravity.CENTER; setPadding(0, 10, 0, 20) }
        content.addView(title)
        val themeBtn = Button(this).apply { text = if (dark) "Switch to Light Theme" else "Switch to Dark Theme"; setOnClickListener { dark = !dark; prefs.edit().putBoolean("dark", dark).apply(); buildUi(); refreshHistory() } }
        content.addView(themeBtn)
        val hint = TextView(this).apply { text = "Authorized direct MP3 links only. YouTube links open in YouTube."; textSize = 14f; setTextColor(fg); setPadding(0, 18, 0, 12) }
        content.addView(hint)
        urlBox = EditText(this).apply { hint = "Paste direct .mp3 URL"; setSingleLine(true); setTextColor(fg); setHintTextColor(if (dark) Color.LTGRAY else Color.DKGRAY) }
        content.addView(urlBox, ViewGroup.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        content.addView(Button(this).apply { text = "Download MP3"; setOnClickListener { startDownload() } })
        status = TextView(this).apply { text = "Ready"; setTextColor(fg); setPadding(0, 14, 0, 12) }
        content.addView(status)
        content.addView(Button(this).apply { text = "Refresh Download Status"; setOnClickListener { pollProgress() } })
        content.addView(TextView(this).apply { text = "Download history"; textSize = 20f; setTextColor(fg); setPadding(0, 24, 0, 8) })
        historyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(historyBox)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun startDownload() {
        val raw = urlBox.text.toString().trim()
        if (raw.isBlank()) { status.text = "Please paste a link."; return }
        val uri = runCatching { Uri.parse(raw) }.getOrNull()
        if (uri == null || uri.scheme !in listOf("http", "https")) { status.text = "Only valid HTTP/HTTPS links are allowed."; return }
        val host = uri.host.orEmpty().lowercase()
        if (host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" || host.endsWith(".youtube-nocookie.com")) {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); status.text = "Opened link in YouTube."; return
        }
        if (!uri.lastPathSegment.orEmpty().lowercase().endsWith(".mp3")) { status.text = "Use a direct URL ending in .mp3. Streaming pages are not supported."; return }
        // Android DownloadManager performs the network request off the UI thread.
        // The app only accepts direct URLs whose path ends in .mp3; server-side
        // authorization and availability are enforced by the source host.

        val name = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "audio.mp3"
        val request = DownloadManager.Request(uri)
            .setTitle(name).setDescription("MP3 Downloader")
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_MUSIC, "MP3 Downloader/$name")
            .setAllowedOverMetered(true).setAllowedOverRoaming(false)
        currentId = dm.enqueue(request)
        saveHistory(name, raw, currentId)
        status.text = "Download queued: $name"
        pollProgress()
        handler.postDelayed({ pollProgress() }, 1000)
    }

    private fun pollProgress() {
        if (currentId < 0) return
        val cursor = dm.query(DownloadManager.Query().setFilterById(currentId))
        cursor.use {
            if (it.moveToFirst()) {
                val downloaded = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val statusCol = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val pct = if (total > 0) (downloaded * 100 / total).toInt() else 0
                status.text = when (statusCol) {
                    DownloadManager.STATUS_SUCCESSFUL -> "Completed — saved in Music/MP3 Downloader"
                    DownloadManager.STATUS_FAILED -> "Download failed. Check the link or server permissions."
                    DownloadManager.STATUS_PAUSED -> "Paused by Android system — $pct%"
                    DownloadManager.STATUS_RUNNING -> "Downloading — $pct%"
                    else -> "Queued — $pct%"
                }
            }
        }
    }

    private fun saveHistory(name: String, url: String, id: Long) {
        val arr = JSONArray(prefs.getString("history", "[]"))
        arr.put(JSONObject().put("name", name).put("url", url).put("id", id))
        prefs.edit().putString("history", arr.toString()).apply()
        refreshHistory()
    }

    private fun refreshHistory() {
        if (!::historyBox.isInitialized) return
        historyBox.removeAllViews()
        val fg = if (dark) Color.WHITE else Color.DKGRAY
        val arr = JSONArray(prefs.getString("history", "[]"))
        if (arr.length() == 0) historyBox.addView(TextView(this).apply { text = "No downloads yet"; setTextColor(fg) })
        for (i in arr.length() - 1 downTo 0) {
            val item = arr.optJSONObject(i) ?: continue
            historyBox.addView(TextView(this).apply {
                text = "♪ ${item.optString("name")}\n${item.optString("url")}"
                setTextColor(fg); textSize = 13f; setPadding(8, 10, 8, 10)
            })
        }
    }
}

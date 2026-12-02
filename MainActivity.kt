package com.blackcat.browser

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import android.graphics.Color
import android.graphics.Bitmap
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.util.zip.ZipInputStream

class MainActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var status: TextView
    private val purple = Color.rgb(180, 76, 255)
    private val bg = Color.rgb(16, 5, 28)
    private val scripts = mutableListOf<Pair<String, String>>()
    private val PICK_ZIP = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        setupWebView()
        web.loadUrl("https://www.google.com")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val heading = TextView(this).apply {
            text = "🐈‍⬛  BLACK CAT BROWSER"
            setTextColor(Color.WHITE); textSize = 18f
            setPadding(16, 14, 12, 10); gravity = Gravity.CENTER_VERTICAL
        }
        root.addView(heading)
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 4, 8, 8); gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            hint = "Search or enter website"; textSize = 14f
            singleLine = true; setTextColor(Color.WHITE); setHintTextColor(0xFFBBAACB.toInt())
            setPadding(12, 8, 12, 8)
            setBackgroundColor(0xFF28113C.toInt())
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO) { navigate(address.text.toString()); true } else false
            }
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 48, 1f))
        val go = Button(this).apply { text = "GO"; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(purple)); setOnClickListener { navigate(address.text.toString()) } }
        bar.addView(go)
        root.addView(bar)
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun action(label: String, fn: () -> Unit) {
            val b = Button(this).apply { text = label; textSize = 11f; setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF35164D.toInt())); setOnClickListener { fn() } }
            controls.addView(b, LinearLayout.LayoutParams(0, 46, 1f))
        }
        action("BACK") { if (web.canGoBack()) web.goBack() }
        action("REFRESH") { web.reload() }
        action("HOME") { web.loadUrl("https://www.google.com") }
        action("ADD ZIP") { chooseZip() }
        root.addView(controls)
        status = TextView(this).apply { text = "Extensions: 0"; setTextColor(0xFFD9B5FF.toInt()); textSize = 11f; setPadding(12, 4, 12, 4) }
        root.addView(status)
        web = WebView(this)
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun setupWebView() {
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadsImagesAutomatically = true
        web.settings.useWideViewPort = true
        web.settings.loadWithOverviewMode = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                address.setText(url ?: "")
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url ?: "")
                injectMatchingScripts(url ?: "")
            }
        }
        web.webChromeClient = WebChromeClient()
        web.setBackgroundColor(Color.WHITE)
    }

    private fun navigate(input: String) {
        var value = input.trim()
        if (value.isEmpty()) return
        if (!value.contains("://") && value.contains(".") && !value.contains(" ")) value = "https://$value"
        else if (!value.contains("://")) value = "https://www.google.com/search?q=" + Uri.encode(value)
        web.loadUrl(value)
    }

    private fun chooseZip() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        }
        startActivityForResult(i, PICK_ZIP)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_ZIP && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            try { importZip(uri) } catch (e: Exception) {
                Toast.makeText(this, "ZIP import failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun importZip(uri: Uri) {
        val temp = File(cacheDir, "extension_${System.currentTimeMillis()}")
        temp.mkdirs()
        contentResolver.openInputStream(uri).use { input ->
            if (input == null) throw Exception("Cannot open ZIP")
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                var total = 0
                while (entry != null) {
                    val out = File(temp, entry.name).canonicalFile
                    if (!out.path.startsWith(temp.canonicalPath + File.separator) && out != temp) throw Exception("Unsafe ZIP path")
                    if (entry.isDirectory) out.mkdirs() else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { stream ->
                            val buffer = ByteArray(8192)
                            var n: Int
                            while (zip.read(buffer).also { n = it } > 0) {
                                total += n
                                if (total > 8 * 1024 * 1024) throw Exception("Extension ZIP exceeds 8 MB")
                                stream.write(buffer, 0, n)
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        val manifestFile = sequenceOf(File(temp, "manifest.json"), File(temp, "extension/manifest.json"))
            .firstOrNull { it.exists() } ?: throw Exception("manifest.json not found")
        val manifest = JSONObject(manifestFile.readText())
        val version = manifest.optInt("manifest_version", 0)
        if (version != 3 && version != 2) throw Exception("Only manifest v2/v3 format is accepted")
        val contentScripts = manifest.optJSONArray("content_scripts") ?: JSONArray()
        var added = 0
        for (i in 0 until contentScripts.length()) {
            val item = contentScripts.getJSONObject(i)
            val jsFiles = item.optJSONArray("js") ?: JSONArray()
            val matches = item.optJSONArray("matches") ?: JSONArray()
            val patterns = (0 until matches.length()).map { matches.getString(it) }
            for (j in 0 until jsFiles.length()) {
                val relative = jsFiles.getString(j)
                val js = File(manifestFile.parentFile, relative).canonicalFile
                if (!js.path.startsWith(manifestFile.parentFile.canonicalPath + File.separator) || !js.isFile) continue
                scripts.add(Pair(patterns.joinToString("|"), js.readText()))
                added++
            }
        }
        status.text = "Extension scripts loaded: ${scripts.size} (added $added)"
        Toast.makeText(this, "Imported $added content script(s)", Toast.LENGTH_LONG).show()
        web.reload()
    }

    private fun injectMatchingScripts(url: String) {
        val safeUrl = url.replace("\\", "\\\\").replace("'", "\\'")
        for ((pattern, script) in scripts) {
            val matches = pattern.split("|").any { p ->
                p == "<all_urls>" || (p.contains("*") && url.startsWith(p.substringBefore("*"))) || (p == url)
            }
            if (matches) {
                val escaped = JSONObject.quote(script)
                web.evaluateJavascript("(function(){try{var s=document.createElement('script');s.text=$escaped;(document.head||document.documentElement).appendChild(s);s.remove();}catch(e){}})();", null)
            }
        }
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}

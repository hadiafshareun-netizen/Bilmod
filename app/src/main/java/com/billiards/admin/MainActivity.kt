package com.billiards.admin

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ProgressBar
import android.widget.Toast

private const val HOST = "mute-water-1601bil-server.www-adsl-1395.workers.dev"
private const val URL = "https://$HOST/admin"
private const val LOCK = 7

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var unlocked = false
    private var asking = false
    private var failed = false
    private var leftAt = 0L
    private var backAt = 0L
    private val network = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(n: Network) {
            runOnUiThread { if (failed) web.loadUrl(URL) }
        }
    }

    override fun onDestroy() {
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(network)
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // جلوگیری از اسکرین‌شات و دیده‌شدن در برنامه‌های اخیر
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        web = WebView(this)
        web.setBackgroundColor(0xFF0A0F2C.toInt())
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, p: Int) {
                bar.progress = p
                bar.visibility = if (p < 100) View.VISIBLE else View.GONE
            }
        }
        web.webViewClient = object : WebViewClient() {
            // فقط آدرس سرور خودمان باز می‌شود
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                request.url.scheme != "https" || request.url.host != HOST

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                failed = true
                val page = "<body dir=rtl style='background:#0a0f2c;color:#fff;text-align:center;padding:40px;font-family:sans-serif'>" +
                    "<p>اتصال برقرار نشد. اینترنت و VPN را بررسی کنید.</p><a style='color:#5ec3ff' href='$URL'>تلاش دوباره</a></body>"
                view.loadDataWithBaseURL(null, page, "text/html", "utf-8", null)
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (url.startsWith(URL)) failed = false
            }
        }
        val root = FrameLayout(this)
        root.addView(web)
        root.addView(bar, FrameLayout.LayoutParams(-1, 12, Gravity.TOP))
        // نوار بالای برنامه: نسخه و دکمه‌های سریع
        val title = TextView(this)
        title.text = "🎱 ${packageManager.getPackageInfo(packageName, 0).versionName}"
        title.textSize = 15f
        title.setTextColor(-1)
        title.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val prefs = getSharedPreferences("a", MODE_PRIVATE)
        web.settings.textZoom = prefs.getInt("zoom", 100)
        fun zoom(step: Int) {
            val z = (web.settings.textZoom + step).coerceIn(80, 160)
            web.settings.textZoom = z
            prefs.edit().putInt("zoom", z).apply()
            Toast.makeText(this, "اندازه‌ی نوشته: $z٪", Toast.LENGTH_SHORT).show()
        }
        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        top.setPadding(24, 8, 12, 8)
        top.setBackgroundColor(0xFF3D2A9A.toInt())
        top.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        fun action(label: String, name: String, run: () -> Unit) {
            val b = Button(this, null, android.R.attr.borderlessButtonStyle)
            b.text = label
            b.textSize = 18f
            b.setTextColor(-1)
            b.minWidth = 0
            b.minimumWidth = 0
            b.contentDescription = name
            b.setPadding(0, 0, 0, 0)
            b.setOnClickListener { run() }
            val d = resources.displayMetrics.density
            top.addView(b, LinearLayout.LayoutParams((46 * d).toInt(), (48 * d).toInt()))
        }
        action("🔎", "جستجوی بازیکن") { web.evaluateJavascript("if(typeof tab==='function'&&!app.hidden){tab(1);q.focus()}", null) }
        action("A−", "نوشته‌ی کوچک‌تر") { zoom(-10) }
        action("A+", "نوشته‌ی بزرگ‌تر") { zoom(10) }
        action("🔒", "قفل") { lock() }
        action("⟳", "تازه‌سازی") { web.clearCache(true); web.loadUrl(URL) }
        val page = LinearLayout(this)
        page.orientation = LinearLayout.VERTICAL
        page.addView(top)
        page.addView(root, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        // وقتی اینترنت برگشت، صفحه‌ی خطا خودش دوباره باز می‌شود
        getSystemService(ConnectivityManager::class.java).registerDefaultNetworkCallback(network)
        web.clearCache(true)
        web.loadUrl(URL)
    }

    // قفل گوشی (اثر انگشت یا رمز) هنگام ورود و بعد از یک دقیقه دوری
    private fun lock() {
        val km = getSystemService(KeyguardManager::class.java)
        val intent: Intent? = if (km.isDeviceSecure) km.createConfirmDeviceCredentialIntent("مدیریت بیلیارد", "هویت خود را تأیید کنید") else null
        if (intent == null) { open(); return }
        unlocked = false
        asking = true
        web.visibility = View.INVISIBLE
        startActivityForResult(intent, LOCK)
    }

    private fun open() {
        unlocked = true
        web.visibility = View.VISIBLE
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != LOCK) return
        asking = false
        if (resultCode == RESULT_OK) open() else finish()
    }

    override fun onStart() {
        super.onStart()
        if (asking) return
        if (!unlocked || (leftAt > 0 && SystemClock.elapsedRealtime() - leftAt > 60_000)) lock()
        else if (failed) web.loadUrl(URL)
        // تازه‌سازی خودکار آمار بعد از برگشتن
        else web.evaluateJavascript("if(typeof load==='function'&&!app.hidden)load()", null)
        leftAt = 0
    }

    override fun onStop() {
        super.onStop()
        if (!asking) leftAt = SystemClock.elapsedRealtime()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // اول پنجره‌ی باز بسته می‌شود، بعد برگشت به داشبورد، بعد خروج
        val js = "(function(){if(typeof tab!=='function'||app.hidden)return 0;if(!sh.hidden){sn.click();return 1}if(s0.hidden){tab(0);return 1}return 0})()"
        web.evaluateJavascript(js) { if (it != "1") askExit() }
    }

    private fun askExit() {
        val now = SystemClock.elapsedRealtime()
        if (now - backAt < 2000) finish()
        else Toast.makeText(this, "برای خروج دوباره بزنید", Toast.LENGTH_SHORT).show()
        backAt = now
    }
}

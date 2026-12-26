package com.billiards.admin

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.webkit.*

private const val HOST = "mute-water-1601bil-server.www-adsl-1395.workers.dev"

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            // فقط آدرس سرور خودمان باز می‌شود
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                request.url.scheme != "https" || request.url.host != HOST

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                val page = "<body dir=rtl style='background:#0a0f2c;color:#fff;text-align:center;padding:40px;font-family:sans-serif'>" +
                    "<p>اتصال برقرار نشد. اینترنت و VPN را بررسی کنید.</p><a style='color:#5ec3ff' href='https://$HOST/admin'>تلاش دوباره</a></body>"
                view.loadDataWithBaseURL(null, page, "text/html", "utf-8", null)
            }
        }
        web.loadUrl(Uri.parse("https://$HOST/admin").toString())
        setContentView(web)
    }
}

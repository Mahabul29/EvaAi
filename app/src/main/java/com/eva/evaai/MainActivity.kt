package com.eva.evaai

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.parseColor("#181822")
        window.navigationBarColor = Color.parseColor("#181822")

        web = WebView(this)
        web.setBackgroundColor(Color.parseColor("#0f0f14"))
        setContentView(web)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true

        web.webViewClient = object : WebViewClient() {
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    val html = "<body style='background:#0f0f14;color:#ececf4;" +
                        "font-family:sans-serif;text-align:center;padding-top:30vh'>" +
                        "<h2>Can't connect</h2><p>Check your internet connection.</p>" +
                        "<button style='padding:10px 22px;font-size:16px;border:0;" +
                        "border-radius:10px;background:#6c5ce7;color:#fff' " +
                        "onclick=\"location.href='${BuildConfig.EVA_URL}'\">Retry</button></body>"
                    view?.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
                }
            }
        }

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState)
        } else {
            web.loadUrl(BuildConfig.EVA_URL)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}

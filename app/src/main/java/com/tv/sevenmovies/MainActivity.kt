package com.tv.sevenmovies

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var rootLayout: FrameLayout

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rootLayout = FrameLayout(this)
        rootLayout.setBackgroundColor(Color.BLACK)
        setContentView(rootLayout)

        try {
            webView = WebView(this)
            webView.setBackgroundColor(Color.BLACK)
            val settings = webView.settings
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    return !(url.contains("7movies") || url.startsWith("https://"))
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript("""
                        (function() {
                            function unmuteAll() {
                                document.querySelectorAll("video").forEach(function(v) {
                                    v.muted = false;
                                    v.volume = 1.0;
                                });
                            }
                            unmuteAll();
                            document.addEventListener("play", unmuteAll, true);
                            setInterval(unmuteAll, 1500);
                        })();
                    """.trimIndent(), null)
                }
            }

            webView.webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customView != null) { callback?.onCustomViewHidden(); return }
                    customView = view
                    customViewCallback = callback
                    webView.visibility = View.GONE
                    rootLayout.addView(view, FrameLayout.LayoutParams(-1, -1))
                }
                override fun onHideCustomView() {
                    customView?.let { rootLayout.removeView(it) }
                    customView = null
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    webView.visibility = View.VISIBLE
                }
            }

            rootLayout.addView(webView, FrameLayout.LayoutParams(-1, -1))
            webView.loadUrl("https://7movies.la/")
        } catch (e: Exception) {
            val tv = TextView(this)
            tv.setTextColor(Color.WHITE)
            tv.textSize = 18f
            tv.gravity = Gravity.CENTER
            tv.text = "Startup error: ${e.message}"
            rootLayout.addView(tv, FrameLayout.LayoutParams(-1, -1))
        }
    }

    private fun runVideoJs(js: String) {
        if (!::webView.isInitialized) return
        webView.evaluateJavascript("(function(){ var v = document.querySelector(\"video\"); if (v) { $js } })();", null)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    runVideoJs("v.muted = false; v.volume = 1.0; if (v.paused) v.play(); else v.pause();")
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    runVideoJs("v.currentTime = Math.min(v.duration || v.currentTime + 10, v.currentTime + 10);")
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    runVideoJs("v.currentTime = Math.max(0, v.currentTime - 10);")
                    return true
                }
                KeyEvent.KEYCODE_MUTE -> {
                    runVideoJs("v.muted = !v.muted;")
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (customView != null) {
                        runVideoJs("v.muted = false; v.volume = 1.0; if (v.paused) v.play(); else v.pause();")
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (customView != null) {
                        runVideoJs("v.currentTime = Math.min(v.duration || v.currentTime + 10, v.currentTime + 10);")
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (customView != null) {
                        runVideoJs("v.currentTime = Math.max(0, v.currentTime - 10);")
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (customView != null) { webView.webChromeClient?.onHideCustomView() }
        else if (::webView.isInitialized && webView.canGoBack()) { webView.goBack() }
        else { super.onBackPressed() }
    }
}

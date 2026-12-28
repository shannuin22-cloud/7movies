package com.tv.sevenmovies

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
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
    private lateinit var cursorView: View
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private lateinit var rootLayout: FrameLayout
    private var cursorMode = true
    private var cursorX = 960f
    private var cursorY = 540f
    private val cursorSizePx = 28
    private val uiHandler = Handler(Looper.getMainLooper())
    private val hideOverlaysRunnable = Runnable {
        cursorMode = false
        updateCursorPosition()
        setPageHudVisible(false)
    }

    private val cleanPlayerJs = """
        (function() {
            const styleId = 'tv-clean-player-style';
            if (!document.getElementById(styleId)) {
                const style = document.createElement('style');
                style.id = styleId;
                style.textContent = `
                    [class*="embed" i], [id*="embed" i],
                    [class*="server" i], [id*="server" i],
                    [class*="rigel" i], [id*="rigel" i],
                    header, nav, .navbar, .topbar, .ads, [class*="banner" i] {
                        display: none !important;
                        visibility: hidden !important;
                        opacity: 0 !important;
                        pointer-events: none !important;
                    }
                    html, body {
                        background: #000 !important;
                        margin: 0 !important;
                        padding: 0 !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(style);
            }

            function hideFloatingBars() {
                document.querySelectorAll('button, select, div, span').forEach(el => {
                    const txt = (el.textContent || '').trim().toLowerCase();
                    const rect = el.getBoundingClientRect();
                    const nearTop = rect.top >= 0 && rect.top < 140 && rect.height < 90;
                    if (nearTop && (txt.includes('embed') || txt.includes('rigel') || txt.includes('direct'))) {
                        el.style.setProperty('display', 'none', 'important');
                    }
                });
                document.querySelectorAll('video').forEach(v => {
                    v.muted = false;
                    v.volume = 1.0;
                });
            }

            hideFloatingBars();
            document.addEventListener('play', hideFloatingBars, true);
            if (!window.__tvCleanInterval) {
                window.__tvCleanInterval = setInterval(hideFloatingBars, 1500);
            }
        })();
    """.trimIndent()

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
                    view?.evaluateJavascript(cleanPlayerJs, null)
                }
            }

            webView.webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customView = view
                    customViewCallback = callback
                    webView.visibility = View.GONE
                    rootLayout.addView(view, FrameLayout.LayoutParams(-1, -1))
                    webView.evaluateJavascript(cleanPlayerJs, null)
                    bringCursorToFront()
                }

                override fun onHideCustomView() {
                    customView?.let { rootLayout.removeView(it) }
                    customView = null
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    webView.visibility = View.VISIBLE
                    bringCursorToFront()
                }
            }

            rootLayout.addView(webView, FrameLayout.LayoutParams(-1, -1))

            cursorView = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#55FFFFFF"))
                    setStroke(3, Color.parseColor("#CCFFFFFF"))
                }
            }
            rootLayout.addView(cursorView, FrameLayout.LayoutParams(cursorSizePx, cursorSizePx))
            updateCursorPosition()
            resetIdleTimer()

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

    private fun setPageHudVisible(visible: Boolean) {
        if (!::webView.isInitialized) return
        val js = if (visible) {
            """
            (function() {
                window.dispatchEvent(new MouseEvent('mousemove', {bubbles: true}));
                document.querySelectorAll('video').forEach(v => v.dispatchEvent(new Event('mousemove')));
            })();
            """.trimIndent()
        } else {
            """
            (function() {
                document.querySelectorAll('video').forEach(v => {
                    v.controls = false;
                });
                const sId = 'tv-idle-hide-hud';
                let s = document.getElementById(sId);
                if (!s) {
                    s = document.createElement('style');
                    s.id = sId;
                    s.textContent = `
                        [class*="controls" i], [class*="overlay" i]:not(video),
                        [class*="toolbar" i], [class*="topbar" i] {
                            opacity: 0 !important;
                            pointer-events: none !important;
                            transition: opacity 0.2s ease;
                        }
                    `;
                    (document.head || document.documentElement).appendChild(s);
                }
            })();
            """.trimIndent()
        }
        webView.evaluateJavascript(js, null)
    }

    private fun clearIdleHudHide() {
        if (!::webView.isInitialized) return
        webView.evaluateJavascript(
            """
            (function() {
                const s = document.getElementById('tv-idle-hide-hud');
                if (s) s.remove();
            })();
            """.trimIndent(),
            null
        )
    }

    private fun resetIdleTimer() {
        cursorMode = true
        clearIdleHudHide()
        updateCursorPosition()
        setPageHudVisible(true)
        uiHandler.removeCallbacks(hideOverlaysRunnable)
        uiHandler.postDelayed(hideOverlaysRunnable, 2000L)
    }

    private fun bringCursorToFront() {
        if (::cursorView.isInitialized) {
            cursorView.bringToFront()
            updateCursorPosition()
        }
    }

    private fun updateCursorPosition() {
        val w = rootLayout.width.takeIf { it > 0 } ?: 1920
        val h = rootLayout.height.takeIf { it > 0 } ?: 1080
        cursorX = cursorX.coerceIn(0f, (w - cursorSizePx).toFloat())
        cursorY = cursorY.coerceIn(0f, (h - cursorSizePx).toFloat())
        cursorView.translationX = cursorX
        cursorView.translationY = cursorY
        cursorView.visibility = if (cursorMode) View.VISIBLE else View.GONE
    }

    private fun scrollPageIfNearEdge() {
        if (customView != null || !::webView.isInitialized) return
        val h = rootLayout.height.takeIf { it > 0 } ?: 1080
        val edgeMargin = 140f
        val scrollStep = 140
        when {
            cursorY >= h - cursorSizePx - edgeMargin -> webView.scrollBy(0, scrollStep)
            cursorY <= edgeMargin -> webView.scrollBy(0, -scrollStep)
        }
    }

    private fun dispatchCursorClick() {
        val target: View = customView ?: webView
        val half = cursorSizePx / 2f
        val now = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, cursorX + half, cursorY + half, 0)
        val up = MotionEvent.obtain(now, now + 40, MotionEvent.ACTION_UP, cursorX + half, cursorY + half, 0)
        target.dispatchTouchEvent(down)
        target.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun runVideoJs(js: String) {
        if (!::webView.isInitialized) return
        webView.evaluateJavascript("(function(){ var v = document.querySelector(\"video\"); if (v) { $js } })();", null)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val step = 48f
            when (event.keyCode) {
                KeyEvent.KEYCODE_MENU -> {
                    if (cursorMode) {
                        uiHandler.removeCallbacks(hideOverlaysRunnable)
                        cursorMode = false
                        updateCursorPosition()
                        setPageHudVisible(false)
                    } else {
                        resetIdleTimer()
                    }
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    runVideoJs("v.muted = false; v.volume = 1.0; if (v.paused) v.play(); else v.pause();")
                    resetIdleTimer()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    cursorY -= step
                    updateCursorPosition()
                    scrollPageIfNearEdge()
                    resetIdleTimer()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    cursorY += step
                    updateCursorPosition()
                    scrollPageIfNearEdge()
                    resetIdleTimer()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    cursorX -= step
                    updateCursorPosition()
                    resetIdleTimer()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    cursorX += step
                    updateCursorPosition()
                    resetIdleTimer()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (!cursorMode) {
                        resetIdleTimer()
                        return true
                    }
                    dispatchCursorClick()
                    resetIdleTimer()
                    return true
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
            bringCursorToFront()
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(hideOverlaysRunnable)
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (customView != null) {
            webView.webChromeClient?.onHideCustomView()
        } else if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}

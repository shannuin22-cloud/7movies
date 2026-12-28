package com.tv.sevenmovies

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.ByteArrayInputStream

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
        setIdleHudHidden(true)
    }

    private val blockedAdHosts = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "juicyads.com",
        "exoclick.com",
        "trafficjunky.com",
        "hilltopads.com",
        "adsterra.com",
        "taboola.com",
        "outbrain.com",
        "revcontent.com",
        "mgid.com",
        "zedo.com",
        "scorecardresearch.com"
    )

    private val playbackWatchJs = """
        (function() {
            if (!window.__tvNoPopupHooked) {
                window.__tvNoPopupHooked = true;
                window.open = function() { return null; };
            }

            const styleId = 'tv-playback-state-style';
            if (!document.getElementById(styleId)) {
                const style = document.createElement('style');
                style.id = styleId;
                style.textContent = `
                    [class*="ad-slot" i], [id*="ad-slot" i],
                    [class*="ad-container" i], [id*="ad-container" i],
                    [class*="popunder" i], [id*="popunder" i],
                    [class*="preroll" i], [id*="preroll" i],
                    iframe[src*="ads" i], iframe[src*="pop" i], iframe[src*="doubleclick" i] {
                        display: none !important;
                        visibility: hidden !important;
                        opacity: 0 !important;
                        pointer-events: none !important;
                    }
                    html[data-tv-playing="1"] header,
                    html[data-tv-playing="1"] nav,
                    html[data-tv-playing="1"] .navbar,
                    html[data-tv-playing="1"] .topbar,
                    html[data-tv-playing="1"] [class*="embed" i]:not(:has(input[type="search"])),
                    html[data-tv-playing="1"] [id*="embed" i]:not(:has(input[type="search"])),
                    html[data-tv-playing="1"] [class*="rigel" i],
                    html[data-tv-playing="1"] [id*="rigel" i],
                    html[data-tv-playing="1"] .ads,
                    html[data-tv-playing="1"] [class*="banner" i] {
                        display: none !important;
                        visibility: hidden !important;
                        opacity: 0 !important;
                        pointer-events: none !important;
                    }
                    html[data-tv-playing="1"].tv-idle-hud [class*="controls" i],
                    html[data-tv-playing="1"].tv-idle-hud [class*="overlay" i]:not(video),
                    html[data-tv-playing="1"].tv-idle-hud [class*="toolbar" i] {
                        opacity: 0 !important;
                        pointer-events: none !important;
                        transition: opacity 0.2s ease;
                    }
                `;
                (document.head || document.documentElement).appendChild(style);
            }

            function enableSiteAdOffToggle() {
                if (window.__tvSiteAdToggleClicked) return;
                const candidates = Array.from(document.querySelectorAll('button, input[type="checkbox"], [role="switch"], label, a, span'));
                for (const el of candidates) {
                    const meta = (
                        (el.textContent || '') + ' ' +
                        (el.getAttribute('aria-label') || '') + ' ' +
                        (el.getAttribute('title') || '') + ' ' +
                        (el.id || '') + ' ' +
                        (el.className || '')
                    ).toLowerCase();
                    const matchesAdToggle =
                        meta.includes('no ads') ||
                        meta.includes('ad free') ||
                        meta.includes('ad-free') ||
                        meta.includes('ads off') ||
                        meta.includes('turn off ads') ||
                        meta.includes('disable ads') ||
                        meta.includes('adblock') ||
                        meta.includes('ad-block');
                    if (!matchesAdToggle) continue;

                    if (el.tagName === 'INPUT' && el.type === 'checkbox') {
                        if (!el.checked) {
                            el.click();
                            window.__tvSiteAdToggleClicked = true;
                            break;
                        }
                    } else {
                        const pressed = el.getAttribute('aria-pressed') === 'true' || el.getAttribute('aria-checked') === 'true';
                        if (!pressed) {
                            el.click();
                            window.__tvSiteAdToggleClicked = true;
                            break;
                        }
                    }
                }
            }

            function syncPlaybackState() {
                enableSiteAdOffToggle();

                const videos = Array.from(document.querySelectorAll('video'));
                const isPlaying = videos.some(v => !v.paused && !v.ended && v.readyState > 2);
                const root = document.documentElement;
                if (isPlaying) {
                    root.setAttribute('data-tv-playing', '1');
                } else {
                    root.removeAttribute('data-tv-playing');
                    root.classList.remove('tv-idle-hud');
                }

                videos.forEach(v => {
                    if (!v.paused && !v.ended) {
                        v.muted = false;
                        v.volume = 1.0;
                    }
                });

                document.querySelectorAll('button, select, div, span').forEach(el => {
                    if (el.querySelector('input[type="search"], input[name*="search" i]')) return;
                    const txt = (el.textContent || '').trim().toLowerCase();
                    const rect = el.getBoundingClientRect();
                    const nearTop = rect.top >= 0 && rect.top < 140 && rect.height < 90;
                    if (nearTop && (txt.includes('embed') || txt.includes('rigel') || txt.includes('direct'))) {
                        if (isPlaying) {
                            el.style.setProperty('display', 'none', 'important');
                        } else {
                            el.style.removeProperty('display');
                        }
                    }
                });
            }

            if (!window.__tvPlaybackHooked) {
                window.__tvPlaybackHooked = true;
                ['play', 'playing', 'pause', 'ended', 'emptied', 'loadeddata'].forEach(ev => {
                    document.addEventListener(ev, syncPlaybackState, true);
                });
                window.__tvPlaybackTimer = setInterval(syncPlaybackState, 600);
            }
            syncPlaybackState();
        })();
    """.trimIndent()

    private fun isAdRequest(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.contains("7movies")) return false
        return blockedAdHosts.any { lower.contains(it) }
    }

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
            settings.setSupportMultipleWindows(false)
            settings.javaScriptCanOpenWindowsAutomatically = false

            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    if (isAdRequest(url)) return true
                    return !(url.contains("7movies") || url.startsWith("https://"))
                }

                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val url = request?.url?.toString() ?: return null
                    if (isAdRequest(url)) {
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript(playbackWatchJs, null)
                }
            }

            webView.webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    return false
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    customView = view
                    customViewCallback = callback
                    webView.visibility = View.GONE
                    rootLayout.addView(view, FrameLayout.LayoutParams(-1, -1))
                    webView.evaluateJavascript(playbackWatchJs, null)
                    bringCursorToFront()
                }

                override fun onHideCustomView() {
                    customView?.let { rootLayout.removeView(it) }
                    customView = null
                    customViewCallback?.onCustomViewHidden()
                    customViewCallback = null
                    webView.visibility = View.VISIBLE
                    webView.evaluateJavascript(playbackWatchJs, null)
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

    private fun setIdleHudHidden(hidden: Boolean) {
        if (!::webView.isInitialized) return
        val js = if (hidden) {
            "document.documentElement.classList.add('tv-idle-hud');"
        } else {
            "document.documentElement.classList.remove('tv-idle-hud'); window.dispatchEvent(new MouseEvent('mousemove', {bubbles: true}));"
        }
        webView.evaluateJavascript(js, null)
    }

    private fun resetIdleTimer() {
        cursorMode = true
        updateCursorPosition()
        setIdleHudHidden(false)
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
                        setIdleHudHidden(true)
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

package com.tv.sevenmovies

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
        private lateinit var webView: WebView
            private lateinit var cursorView: View
                private lateinit var extPlayerBtn: TextView
                    private var customView: View? = null
                        private var customViewCallback: WebChromeClient.CustomViewCallback? = null
                            private lateinit var rootLayout: FrameLayout
                                private var cursorMode = true
                                    private var cursorX = 960f
                                        private var cursorY = 540f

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
                                                                                                                                                                                                                                                                                        if (isDirectStreamUrl(url)) {
                                                                                                                                                                                                                                                                                                                    openInExternalPlayer(url)
                                                                                                                                                                                                                                                                                                                                            return true
                                                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                                                                                            return !(url.contains("7movies") || url.startsWith("https://"))
                                                                                                                                                                                                                                            }

                                                                                                                                                                                                                                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                                                                                                                                                                                                                                                    super.onPageFinished(view, url)
                                                                                                                                                                                                                                                                                                        view?.evaluateJavascript(
                                                                                                                                                                                                                                                                                                                                    """
                                                                                                                                                                                                                                                                                                                                                            (function() {
                                                                                                                                                                                                                                                                                                                                                                                            function unmuteAll() {
                                                                                                                                                                                                                                                                                                                                                                                                                                document.querySelectorAll("video").forEach(function(v) {
                                                                                                                                                                                                                                                                                                                                                                                                                                                                        v.muted = false; v.volume = 1.0;
                                                                                                                                                                                                                                                            });
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                                                        unmuteAll();
                                                                                                                                                                                                                                                                                                                    document.addEventListener("play", unmuteAll, true);
                                                                                                                                                                                                                                                                                                                                                setInterval(unmuteAll, 1500);
                                                                                                                                                                                                                                                            })();
                                                                                                                                                                                                                                                                                    """.trimIndent(),
                                                                                                                                                                                                                                                                                                            null
                                                                                                                                                                                                                                                                                                        )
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
                                                                                                                                                                                                                                                                                                                                                                                    bringOverlaysToFront()
                                                                                                                                                                                                                                                        }

                                                                                                                                                                                                                                                                        override fun onHideCustomView() {
                                                                                                                                                                                                                                                                                                customView?.let { rootLayout.removeView(it) }
                                                                                                                                                                                                                                                                                                                    customView = null
                                                                                                                                                                                                                                                                                                                                        customViewCallback?.onCustomViewHidden()
                                                                                                                                                                                                                                                                                                                                                            customViewCallback = null
                                                                                                                                                                                                                                                                                                                                                                                webView.visibility = View.VISIBLE
                                                                                                                                                                                                                                                                                                                                                                                                    bringOverlaysToFront()
                                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                    }

                                                                                                                                                                                                                                                rootLayout.addView(webView, FrameLayout.LayoutParams(-1, -1))

                                                                                                                                                                                                                                                            extPlayerBtn = TextView(this).apply {
                                                                                                                                                                                                                                                                                text = "↗ External Player"
                                                                                                                                                                                                                                                                                                setTextColor(Color.WHITE)
                                                                                                                                                                                                                                                                                                                textSize = 13f
                                                                                                                                                                                                                                                                                                                                setPadding(22, 12, 22, 12)
                                                                                                                                                                                                                                                                                                                                                alpha = 0.78f
                                                                                                                                                                                                                                                                                                                                                                background = GradientDrawable().apply {
                                                                                                                                                                                                                                                                                                                                                                                        setColor(Color.parseColor("#B3181818"))
                                                                                                                                                                                                                                                                                                                                                                                                            cornerRadius = 18f
                                                                                                                                                                                                                                                                                                                                                                                                                                setStroke(2, Color.parseColor("#88FFFFFF"))
                                                                                                                                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                                                                                                                                                setOnClickListener { tryExternalPlayerFromPage() }
                                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                                                                        val btnParams = FrameLayout.LayoutParams(
                                                                                                                                                                                                                                                                                            FrameLayout.LayoutParams.WRAP_CONTENT,
                                                                                                                                                                                                                                                                                                            FrameLayout.LayoutParams.WRAP_CONTENT,
                                                                                                                                                                                                                                                                                                                            Gravity.TOP or Gravity.END
                                                                                                                                                                                                                                                                        ).apply { setMargins(0, 28, 28, 0) }
                                                                                                                                                                                                                                                                                    rootLayout.addView(extPlayerBtn, btnParams)

                                                                                                                                                                                                                                                                                                cursorView = View(this).apply {
                                                                                                                                                                                                                                                                                                                    setBackgroundColor(Color.WHITE)
                                                                                                                                                                                                                                                                                                                                    alpha = 0.85f
                                                                                                                                                                                                                                                                                                }
                                                                                                                                                                                                                                                                                                            rootLayout.addView(cursorView, FrameLayout.LayoutParams(24, 24))
                                                                                                                                                                                                                                                                                                                        updateCursorPosition()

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

                                                    private fun isDirectStreamUrl(url: String): Boolean {
                                                                val clean = url.lowercase().substringBefore("?")
                                                                        return clean.endsWith(".mp4") || clean.endsWith(".m3u8") || clean.endsWith(".mkv") || clean.endsWith(".mpd")
                                                    }

                                                        private fun openInExternalPlayer(url: String) {
                                                                    try {
                                                                                    runVideoJs("v.pause();")
                                                                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                                                                                    setDataAndType(Uri.parse(url), "video/*")
                                                                                                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                                                                }
                                                                                                            startActivity(Intent.createChooser(intent, "Open with TV player"))
                                                                    } catch (_: ActivityNotFoundException) {
                                                                                    Toast.makeText(this, "No external video player found", Toast.LENGTH_SHORT).show()
                                                                    }
                                                        }

                                                            private fun tryExternalPlayerFromPage() {
                                                                        if (!::webView.isInitialized) return
                                                                                webView.evaluateJavascript(
                                                                                                """
                                                                                                            (function() {
                                                                                                                                var v = document.querySelector("video");
                                                                                                                                                if (v && v.currentSrc && !v.currentSrc.startsWith("blob:")) return v.currentSrc;
                                                                                                                                                                var s = document.querySelector("video source");
                                                                                                                                                                                if (s && s.src && !s.src.startsWith("blob:")) return s.src;
                                                                                                                                                                                                return "";
                                                            })();
                                                                        """.trimIndent()
                                                                                ) { raw ->
                                                                                            val url = raw?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
                                                                                                        if (url != null && !url.startsWith("blob:")) {
                                                                                                                            openInExternalPlayer(url)
                                                                                                        } else {
                                                                                                                            Toast.makeText(this, "Stream is blob/DRM-locked; use built-in player", Toast.LENGTH_SHORT).show()
                                                                                                        }
                                                                                }
                                                            }

                                                                private fun bringOverlaysToFront() {
                                                                            if (::extPlayerBtn.isInitialized) {
                                                                                            extPlayerBtn.bringToFront()
                                                                            }
                                                                                    if (::cursorView.isInitialized) {
                                                                                                    cursorView.bringToFront()
                                                                                                                updateCursorPosition()
                                                                                    }
                                                                }

                                                                    private fun updateCursorPosition() {
                                                                                val w = rootLayout.width.takeIf { it > 0 } ?: 1920
                                                                                        val h = rootLayout.height.takeIf { it > 0 } ?: 1080
                                                                                                cursorX = cursorX.coerceIn(0f, (w - 24).toFloat())
                                                                                                        cursorY = cursorY.coerceIn(0f, (h - 24).toFloat())
                                                                                                                cursorView.translationX = cursorX
                                                                                                                        cursorView.translationY = cursorY
                                                                                                                                cursorView.visibility = if (cursorMode) View.VISIBLE else View.GONE
                                                                    }

                                                                        private fun isCursorOverView(v: View): Boolean {
                                                                                    if (v.visibility != View.VISIBLE || v.width == 0 || v.height == 0) return false
                                                                                            val cx = cursorX + 12f
                                                                                                    val cy = cursorY + 12f
                                                                                                            return cx >= v.x && cx <= v.x + v.width && cy >= v.y && cy <= v.y + v.height
                                                                        }

                                                                            private fun dispatchCursorClick() {
                                                                                        if (::extPlayerBtn.isInitialized && isCursorOverView(extPlayerBtn)) {
                                                                                                        extPlayerBtn.performClick()
                                                                                                                    return
                                                                                        }
                                                                                                val target: View = customView ?: webView
                                                                                                        val now = SystemClock.uptimeMillis()
                                                                                                                val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, cursorX + 12f, cursorY + 12f, 0)
                                                                                                                        val up = MotionEvent.obtain(now, now + 40, MotionEvent.ACTION_UP, cursorX + 12f, cursorY + 12f, 0)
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
                                                                                                                                                                        cursorMode = !cursorMode
                                                                                                                                                                                            updateCursorPosition()
                                                                                                                                                                                                                return true
                                                                                                                                                }
                                                                                                                                                                KeyEvent.KEYCODE_MEDIA_TOP_MENU, KeyEvent.KEYCODE_PROG_RED -> {
                                                                                                                                                                                        tryExternalPlayerFromPage()
                                                                                                                                                                                                            return true
                                                                                                                                                                }
                                                                                                                                                                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                                                                                                                                                                                        runVideoJs("v.muted = false; v.volume = 1.0; if (v.paused) v.play(); else v.pause();")
                                                                                                                                                                                                                            return true
                                                                                                                                                                                }
                                                                                                                                                                                                KeyEvent.KEYCODE_DPAD_UP -> if (cursorMode) { cursorY -= step; updateCursorPosition(); return true }
                                                                                                                                                                                                                KeyEvent.KEYCODE_DPAD_DOWN -> if (cursorMode) { cursorY += step; updateCursorPosition(); return true }
                                                                                                                                                                                                                                KeyEvent.KEYCODE_DPAD_LEFT -> if (cursorMode) { cursorX -= step; updateCursorPosition(); return true }
                                                                                                                                                                                                                                                KeyEvent.KEYCODE_DPAD_RIGHT -> if (cursorMode) { cursorX += step; updateCursorPosition(); return true }
                                                                                                                                                                                                                                                                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> if (cursorMode) { dispatchCursorClick(); return true }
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
                                                                                                                                                    bringOverlaysToFront()
                                                                                                            }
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

                                                                                                                                                                                                                                                                                                        )
                                                                                                                                                                                                                                                                                        }
                                                                                                                                                                                                                                            }
                                                                                                                                                                                                                        }
                                                                                            }
                                                }
}
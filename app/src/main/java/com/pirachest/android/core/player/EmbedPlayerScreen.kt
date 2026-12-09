package com.pirachest.android.core.player

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import org.json.JSONTokener

private data class EmbedViewHolder(
    val webView: WebView,
    val handler: Handler,
    val poll: Runnable,
    val timeout: Runnable
)

/**
 * WebView host for hosted iframe players (Vidrift, Vidora, RiveStream, Vidy). These are web pages, not media URLs:
 * do not pass their embed URLs to ExoPlayer or fetch it with OkHttp.
 *
 * All player controls (server, quality, audio, subtitles, speed, fit/fill, cast,
 * PiP, episode picker, next episode and fullscreen) remain available in the provider's own UI.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EmbedPlayerScreen(
    title: String,
    embedUrl: String,
    playerName: String = "Vidrift",
    onEnded: () -> Unit = {},
    onEpisodeChanged: (Int, Int) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val playerOrigin = remember(embedUrl) {
        Uri.parse(embedUrl).let { uri ->
            buildString {
                append(uri.scheme ?: "https")
                append("://")
                append(uri.host ?: "embed.vidrift.net")
                if (uri.port != -1) append(":${uri.port}")
            }
        }
    }
    val playerTag = remember(playerName) { "PiraChest${playerName}" }
    var loading by remember(embedUrl) { mutableStateOf(true) }
    var error by remember(embedUrl) { mutableStateOf<String?>(null) }
    var retry by remember(embedUrl) { mutableIntStateOf(0) }
    // Spinner is only a short "opening" hint; the embedded player draws its own loader,
    // so don't keep ours up until the iframe's slow full 'load' event.
    var showSpinner by remember(embedUrl) { mutableStateOf(true) }
    // Soft hint (not a hard error): the iframe is slow to finish loading, but it may
    // still be playing, so only a small dismissible pill is shown instead of a full-screen error.
    var slowLoad by remember(embedUrl) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }

    // Same behaviour as the native players: landscape (auto-rotating between the two
    // landscape sides) + immersive as soon as the player opens, restored on close.
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val windows = rememberHostWindows()
    DisposableEffect(activity, windows) {
        val oldOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        windows.forEach { setImmersive(it, true) }
        onDispose {
            windows.forEach { setImmersive(it, false) }
            activity?.requestedOrientation = oldOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    // Re-assert landscape + immersive whenever the page enters/leaves fullscreen, since
    // the fullscreen view can reset system bars and the embedded page may try to rotate.
    val hostView = LocalView.current
    LaunchedEffect(isFullscreen) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        // The dialog window may not be attached yet on the first pass, so repeat a few
        // times to make sure the clock/battery icons and nav buttons really get hidden.
        for (wait in longArrayOf(0, 150, 500, 1200)) {
            if (wait > 0) delay(wait)
            windows.forEach { setImmersive(it, true) }
        }
    }
    // Hide the bars again whenever the window regains focus (e.g. after a swipe/notification).
    DisposableEffect(hostView, windows) {
        val listener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (hasFocus) windows.forEach { setImmersive(it, true) }
        }
        hostView.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        onDispose {
            if (hostView.viewTreeObserver.isAlive) hostView.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
        }
    }

    // Embedded players don't need the keyboard to appear on its own (e.g. RiveStream's
    // "Servers" panel auto-focuses a field). Never resize the player for the IME and
    // keep it hidden when the dialog window gains focus. A deliberate tap on a text
    // field still opens it; programmatic focus is blocked inside the page (see shim).
    LaunchedEffect(hostView) {
        val dialogWindow = (hostView.parent as? DialogWindowProvider)?.window
            ?: (hostView as? DialogWindowProvider)?.window
        dialogWindow?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
        )
    }

    // Pause playback when the app leaves the foreground (screen off / app switch),
    // like the native players do, instead of letting the WebView keep playing audio.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> webViewRef?.let { wv ->
                    wv.evaluateJavascript(
                        "document.querySelectorAll('video,audio').forEach(function(m){try{m.pause()}catch(e){}})",
                        null
                    )
                    wv.onPause()
                }
                Lifecycle.Event.ON_START -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val endedCallback by rememberUpdatedState(onEnded)
    val episodeCallback by rememberUpdatedState(onEpisodeChanged)
    val closeCallback by rememberUpdatedState(onClose)

    BackHandler {
        // Leaving the player always closes it (no extra "exit fullscreen" step).
        closeCallback()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        key(retry) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val root = FrameLayout(context).apply {
                        setBackgroundColor(AndroidColor.BLACK)
                        isFocusable = true
                        isFocusableInTouchMode = true
                        keepScreenOn = true
                        @Suppress("DEPRECATION")
                        systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    }
                    val webView = WebView(context).apply {
                        setBackgroundColor(AndroidColor.BLACK)
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        // Streaming providers must never show a popup or launch a browser tab.
                        // Windows opened WITHOUT a tap are refused outright (automatic = false).
                        // Windows opened by a tap (the classic click-to-play ad trick) get a throw-away
                        // WebView that loads nothing and is destroyed instantly; see onCreateWindow.
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportMultipleWindows(true)
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.loadsImagesAutomatically = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.textZoom = 100
                        // Player UI, not a web page: no pinch-zoom, no scrollbars/overscroll glow,
                        // and no long-press text-selection / context menu popping over the video.
                        settings.setSupportZoom(false)
                        settings.builtInZoomControls = false
                        settings.displayZoomControls = false
                        overScrollMode = View.OVER_SCROLL_NEVER
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        isHapticFeedbackEnabled = false
                        isLongClickable = false
                        setOnLongClickListener { true }
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    }
                    webViewRef = webView

                    // RiveStream's Next.js player uses Media Session APIs that Android
                    // System WebView may expose only partially. Inject the compatibility
                    // shim at document-start in the RiveStream frame (not in this wrapper),
                    // before React/Next.js executes and can crash the entire page.
                    if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                        // Shared fixes for every provider (and their nested player iframes):
                        // no auto-popping keyboard, no tap-highlight flashes / long-press menu.
                        runCatching {
                            WebViewCompat.addDocumentStartJavaScript(
                                webView,
                                EMBED_COMMON_SHIM,
                                setOf("*")
                            )
                        }.onFailure {
                            Log.w(playerTag, "Could not install common embed shim", it)
                        }
                        runCatching {
                            WebViewCompat.addDocumentStartJavaScript(
                                webView,
                                RIVE_STREAM_WEBVIEW_POLYFILL,
                                setOf(
                                    "https://www.rivestream.app",
                                    "https://watch.rivestream.app",
                                    "https://rivestream.app"
                                )
                            )
                        }.onFailure {
                            Log.w(playerTag, "Could not install RiveStream WebView compatibility shim", it)
                        }
                    } else {
                        Log.w(playerTag, "WebView does not support document-start script injection; RiveStream may show a client-side error")
                    }

                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            Log.d(playerTag, "Wrapper page started: $url")
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            Log.d(playerTag, "Wrapper page loaded: $url")
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            requestError: WebResourceError?
                        ) {
                            val message = requestError?.description?.toString() ?: "Network error"
                            Log.e(playerTag, "Web error main=${request?.isForMainFrame} url=${request?.url}: $message")
                            if (request?.isForMainFrame == true) {
                                loading = false
                                error = message
                            }
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: android.webkit.WebResourceResponse?
                        ) {
                            val status = errorResponse?.statusCode ?: return
                            Log.e(playerTag, "HTTP $status for ${request?.url}")
                            val requestUrl = request?.url
                            // Providers commonly return 4xx/5xx for ads, analytics, thumbnails,
                            // subtitles, or optional API calls while the actual player still works.
                            // Only fail the player for an HTTP error on the top-level embed document.
                            if (request?.isForMainFrame == true &&
                                requestUrl?.host == Uri.parse(embedUrl).host &&
                                status >= 400 && loading
                            ) {
                                error = "$playerName returned HTTP $status. Check your connection and try again."
                                loading = false
                            }
                        }

                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            Log.e(playerTag, "WebView renderer exited; crashed=${detail?.didCrash()}")
                            loading = false
                            error = "The video player stopped unexpectedly. Tap Retry."
                            return true
                        }

                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val uri = request?.url ?: return true
                            val scheme = uri.scheme?.lowercase()

                            // The host page is a local wrapper around the selected provider.
                            // Any attempt to navigate the top-level WebView away from that
                            // wrapper is treated as an ad/redirect and cancelled. Provider
                            // iframe and media subresources can still load normally.
                            if (request.isForMainFrame) {
                                Log.w(playerTag, "Blocked top-level navigation: $uri")
                                return true
                            }

                            // Never hand off custom schemes to Android or another app.
                            if (scheme !in setOf("http", "https", "about", "data", "blob")) {
                                Log.w(playerTag, "Blocked external navigation scheme: $uri")
                                return true
                            }
                            return false
                        }
                    }

                    val handler = Handler(Looper.getMainLooper())
                    var customView: View? = null
                    var customViewCallback: WebChromeClient.CustomViewCallback? = null

                    webView.webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: android.webkit.ConsoleMessage?): Boolean {
                            message?.let {
                                Log.d(playerTag, "JS ${it.messageLevel()}: ${it.message()} (${it.sourceId()}:${it.lineNumber()})")
                            }
                            return true
                        }

                        // Ad / anti-adblock scripts love alert()/confirm()/prompt(); prompt() in
                        // particular opens the keyboard. Swallow them all.
                        override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                            result?.cancel(); return true
                        }

                        override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                            result?.cancel(); return true
                        }

                        override fun onJsPrompt(
                            view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?
                        ): Boolean {
                            result?.cancel(); return true
                        }

                        override fun onJsBeforeUnload(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                            result?.confirm(); return true
                        }

                        // Replaces WebView's default grey "play" placeholder shown for posterless videos.
                        override fun getDefaultVideoPoster(): android.graphics.Bitmap? =
                            android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
                                .apply { eraseColor(AndroidColor.BLACK) }

                        override fun onShowCustomView(view: View?, callback: WebChromeClient.CustomViewCallback?) {
                            if (view == null) return
                            customView?.let(root::removeView)
                            customView = view
                            customViewCallback = callback
                            view.setBackgroundColor(AndroidColor.BLACK)
                            @Suppress("DEPRECATION")
                            view.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            isFullscreen = true
                            webView.visibility = View.GONE
                            root.addView(view, FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            ))
                        }

                        override fun onHideCustomView() {
                            customView?.let(root::removeView)
                            customView = null
                            isFullscreen = false
                            webView.visibility = View.VISIBLE
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                            // Exiting fullscreen from the player's own button leaves the player.
                            handler.post { closeCallback() }
                        }

                        // Ad popups: "open" them and close them straight away.
                        // Some players only start once window.open() hands back a real window, and
                        // fall back to redirecting the player itself when it returns null. So instead
                        // of refusing, give them a throw-away WebView that is never shown, can't reach
                        // the network (every request is answered empty, every navigation cancelled)
                        // and is destroyed a moment later. Nothing ever reaches a browser.
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: android.os.Message?
                        ): Boolean {
                            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                            val owner = view?.context ?: return false
                            if (!isUserGesture) return false
                            val popup = WebView(owner)
                            popup.settings.javaScriptEnabled = false
                            popup.webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(v: WebView?, request: WebResourceRequest?): Boolean {
                                    Log.i(playerTag, "Swallowed popup navigation: ${request?.url}")
                                    return true
                                }

                                override fun shouldInterceptRequest(v: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse =
                                    android.webkit.WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0)))
                            }
                            transport.webView = popup
                            resultMsg.sendToTarget()
                            Log.i(playerTag, "Opened and closed an ad popup")
                            handler.postDelayed({
                                runCatching { popup.stopLoading(); popup.destroy() }
                            }, 300L)
                            return true
                        }
                    }

                    root.addView(webView, FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    ))

                    // A slow iframe 'load' event does not mean playback failed (ads/analytics can
                    // delay it for a long time), so only raise a small non-blocking hint.
                    val timeout = Runnable {
                        if (loading && error == null) slowLoad = true
                    }
                    val poll = object : Runnable {
                        override fun run() {
                            if (!webView.isAttachedToWindow) return
                            webView.evaluateJavascript(
                                "(function(){return JSON.stringify({loaded:!!window.__pcEmbedFrameLoaded,events:(window.__pcEmbedEvents||[]).splice(0)})})()"
                            ) { raw ->
                                val parsed = runCatching {
                                    val v = JSONTokener(raw).nextValue()
                                    if (v is String) JSONObject(v) else null
                                }.getOrNull()
                                if (parsed != null) {
                                    if (parsed.optBoolean("loaded")) {
                                        loading = false
                                        handler.removeCallbacks(timeout)
                                    }
                                    val events = parsed.optJSONArray("events")
                                    if (events != null && events.length() > 0) {
                                        // The player is alive and talking to us.
                                        showSpinner = false
                                        slowLoad = false
                                        loading = false
                                        handler.removeCallbacks(timeout)
                                    }
                                    if (events != null) {
                                        for (i in 0 until events.length()) {
                                            val event = events.optJSONObject(i) ?: continue
                                            when (event.optString("type")) {
                                                "vidrift:exit" -> closeCallback()
                                                "vidrift:ended" -> endedCallback()
                                                "vidrift:episode" -> {
                                                    val season = event.optInt("season", 0)
                                                    val episode = event.optInt("episode", 0)
                                                    if (season > 0 && episode > 0) episodeCallback(season, episode)
                                                }
                                                "vidrift:wont-play" -> {
                                                    error = "$playerName couldn't find a working source for this title. Try another provider from the dropdown, or retry in a bit."
                                                    loading = false
                                                }
                                                "vidrift:command-error" -> Log.w(playerTag, "Player command error: $event")
                                            }
                                        }
                                    }
                                }
                            }
                            handler.postDelayed(this, 500L)
                        }
                    }

                    val safeUrl = htmlAttribute(embedUrl)
                    val safeTitle = htmlAttribute(title)
                    val html = """
                        <!doctype html>
                        <html>
                        <head>
                          <meta charset="utf-8">
                          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
                          <meta name="referrer" content="strict-origin-when-cross-origin">
                          <style>
                            html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
                            iframe { position:absolute; inset:0; width:100%; height:100%; border:0; background:#000; }
                          </style>
                        </head>
                        <body>
                          <iframe id="vidrift-player"
                            src="$safeUrl"
                            title="$safeTitle"
                            allow="encrypted-media; autoplay *; fullscreen *"
                            allowfullscreen
                            referrerpolicy="strict-origin-when-cross-origin"></iframe>
                          <script>
                            window.__pcEmbedFrameLoaded = false;
                            window.__pcEmbedEvents = [];
                            window.addEventListener('message', function(event) {
                              if (event.origin !== '$playerOrigin' || !event.data || typeof event.data.type !== 'string') return;
                              window.__pcEmbedEvents.push(event.data);
                              if (window.__pcEmbedEvents.length > 40) window.__pcEmbedEvents.shift();
                            });
                            var frame = document.getElementById('vidrift-player');
                            frame.addEventListener('load', function() {
                              window.__pcEmbedFrameLoaded = true;
                              setTimeout(function() {
                                try { frame.contentWindow.postMessage({type:'vidrift:get-state'}, '$playerOrigin'); } catch (e) {}
                              }, 250);
                            });
                          </script>
                        </body>
                        </html>
                    """.trimIndent()

                    webView.loadDataWithBaseURL(
                        "https://pirachest.app/",
                        html,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    handler.postDelayed(timeout, 12_000L)
                    handler.postDelayed({ showSpinner = false }, 2_500L)
                    handler.postDelayed(poll, 500L)
                    root.tag = EmbedViewHolder(webView, handler, poll, timeout)
                    root
                },
                update = { root ->
                    (root.tag as? EmbedViewHolder)?.webView?.let { webViewRef = it }
                },
                onRelease = { root ->
                    (root.tag as? EmbedViewHolder)?.let { holder ->
                        holder.handler.removeCallbacks(holder.poll)
                        holder.handler.removeCallbacks(holder.timeout)
                        holder.webView.stopLoading()
                        holder.webView.loadUrl("about:blank")
                        holder.webView.removeAllViews()
                        holder.webView.destroy()
                    }
                    webViewRef = null
                    root.removeAllViews()
                }
            )
        }

        if (loading && showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Slow-load hint: small pill at the bottom, never covers the player's own controls.
        if (loading && slowLoad && error == null) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xE6202020)
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("$playerName is taking a while…", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        slowLoad = false
                        error = null
                        loading = true
                        showSpinner = true
                        retry++
                    }) { Text("Retry") }
                    TextButton(onClick = { closeCallback() }) { Text("Close") }
                }
            }
        }

        error?.let { message ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = Color(0xF0202020)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp).widthIn(max = 420.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            message,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { closeCallback() }) { Text("Close") }
                            Button(onClick = {
                                error = null
                                slowLoad = false
                                loading = true
                                showSpinner = true
                                retry++
                            }) { Text("Retry") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Injected at document-start into EVERY frame of EVERY embedded provider (and their
 * nested player iframes). Provider-agnostic fixes only:
 *  - stops scripts from auto-focusing text fields, which pops the Android keyboard
 *    (e.g. RiveStream focusing its search box when "Servers" is tapped). A field only
 *    gets focus when the user actually tapped it;
 *  - removes the blue tap-highlight flash and the long-press selection/context menu.
 */
private const val EMBED_COMMON_SHIM = """
(function () {
  if (window.__pcCommonShimInit) return;
  window.__pcCommonShimInit = true;

  var lastTarget = null;
  var lastTime = 0;
  ['touchstart', 'pointerdown', 'mousedown'].forEach(function (name) {
    document.addEventListener(name, function (e) {
      lastTarget = e.target;
      lastTime = Date.now();
    }, true);
  });

  var TEXT_TYPES = ['', 'text', 'search', 'email', 'url', 'tel', 'password', 'number'];
  function isTextField(el) {
    if (!el || !el.tagName) return false;
    if (el.tagName === 'TEXTAREA') return true;
    if (el.tagName === 'INPUT') return TEXT_TYPES.indexOf((el.getAttribute('type') || '').toLowerCase()) >= 0;
    return !!el.isContentEditable;
  }

  // True only if the user's own touch landed on this field (or its label) just now.
  function userIntended(el) {
    if (!lastTarget || Date.now() - lastTime > 800) return false;
    try {
      if (lastTarget === el || el.contains(lastTarget)) return true;
      var labels = el.labels;
      if (labels) {
        for (var i = 0; i < labels.length; i++) {
          if (labels[i].contains(lastTarget)) return true;
        }
      }
    } catch (e) {}
    return false;
  }

  try {
    var originalFocus = HTMLElement.prototype.focus;
    HTMLElement.prototype.focus = function () {
      if (isTextField(this) && !userIntended(this)) return;
      return originalFocus.apply(this, arguments);
    };
  } catch (e) {}

  // Covers the 'autofocus' attribute, which bypasses the JS focus() call above.
  document.addEventListener('focusin', function (e) {
    var el = e.target;
    if (isTextField(el) && !userIntended(el)) {
      try { el.blur(); } catch (x) {}
    }
  }, true);

  // The player is a UI, not a document: no text selection or long-press menus.
  document.addEventListener('contextmenu', function (e) {
    if (!isTextField(e.target)) e.preventDefault();
  }, true);

  function addStyle() {
    try {
      var style = document.createElement('style');
      style.textContent =
        '*{-webkit-tap-highlight-color:transparent;}' +
        'html,body{-webkit-touch-callout:none;}' +
        'body *:not(input):not(textarea):not([contenteditable]){-webkit-user-select:none;user-select:none;}';
      (document.head || document.documentElement).appendChild(style);
    } catch (e) {}
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', addStyle);
  else addStyle();
})();
"""

/**
 * RiveStream-only shim.
 *  1. RiveStream's Next.js page can crash in Android System WebView because WebView
 *     may expose navigator.mediaSession without implementing MediaMetadata. The
 *     polyfill is inert: it only makes sure the constructor/methods exist.
 *  2. "Servers & Mode" and "Quick Menu" fade out after inactivity like normal player
 *     controls. They stay visible while the video is paused or one of Rive's menus /
 *     dialogs is open, and any touch brings them back.
 */
private const val RIVE_STREAM_WEBVIEW_POLYFILL = """
(function () {
  if (window.__pcRivePolyfillsInit) return;
  window.__pcRivePolyfillsInit = true;

  if (typeof window.MediaMetadata === 'undefined') {
    window.MediaMetadata = function MediaMetadata(init) {
      init = init || {};
      this.title = init.title || '';
      this.artist = init.artist || '';
      this.album = init.album || '';
      this.artwork = init.artwork || [];
    };
  }

  var RIVE_CONTROLS_IDLE_MS = 3500;
  var LABELS = ['servers & mode', 'quick menu'];
  var targets = [];
  var visible = true;
  var hideTimer = null;
  var scanTimer = null;

  function norm(s) { return (s || '').replace(/\s+/g, ' ').trim().toLowerCase(); }

  function scanTargets() {
    var found = [];
    try {
      document.querySelectorAll('button,a,[role="button"],div,span').forEach(function (node) {
        var label = norm(node.textContent);
        if (LABELS.indexOf(label) < 0 && LABELS.indexOf(norm(node.getAttribute('aria-label'))) < 0) return;
        // Prefer the real interactive control; never hide a big surrounding layout.
        var target = node.closest('button,a,[role="button"]') || node;
        if (found.indexOf(target) === -1) found.push(target);
      });
    } catch (e) {}
    targets = found;
  }

  function applyVisibility() {
    targets.forEach(function (target) {
      target.style.setProperty('transition', 'opacity 250ms ease', 'important');
      target.style.setProperty('opacity', visible ? '1' : '0', 'important');
      target.style.setProperty('pointer-events', visible ? 'auto' : 'none', 'important');
      target.setAttribute('aria-hidden', visible ? 'false' : 'true');
    });
  }

  // Keep the controls up while the user is clearly using them.
  function shouldStayVisible() {
    try {
      var video = document.querySelector('video');
      if (video && video.paused && !video.ended && video.readyState > 0) return true;
      if (document.querySelector('[role="dialog"],[role="menu"],[role="listbox"],[data-state="open"]')) return true;
    } catch (e) {}
    return false;
  }

  function showAndScheduleHide() {
    if (hideTimer) clearTimeout(hideTimer);
    visible = true;
    applyVisibility();
    hideTimer = setTimeout(function () {
      hideTimer = null;
      if (shouldStayVisible()) { showAndScheduleHide(); return; }
      visible = false;
      applyVisibility();
    }, RIVE_CONTROLS_IDLE_MS);
  }

  ['touchstart', 'pointerdown', 'mousemove', 'keydown', 'play', 'pause'].forEach(function (name) {
    document.addEventListener(name, showAndScheduleHide, true);
  });

  // The video's time/progress UI mutates the DOM several times a second, so re-scan
  // at most twice per second instead of on every mutation.
  function scheduleScan() {
    if (scanTimer) return;
    scanTimer = setTimeout(function () {
      scanTimer = null;
      scanTargets();
      applyVisibility();
    }, 500);
  }

  scanTargets();
  showAndScheduleHide();
  try {
    new MutationObserver(scheduleScan).observe(document.documentElement || document, {
      childList: true, subtree: true
    });
  } catch (e) {}

  try {
    var session = navigator.mediaSession;
    if (!session) {
      Object.defineProperty(navigator, 'mediaSession', {
        configurable: true,
        value: {
          metadata: null,
          playbackState: 'none',
          setActionHandler: function () {},
          setPositionState: function () {},
          setCameraActive: function () {},
          setMicrophoneActive: function () {}
        }
      });
    } else {
      if (typeof session.setActionHandler !== 'function') session.setActionHandler = function () {};
      if (typeof session.setPositionState !== 'function') session.setPositionState = function () {};
    }
  } catch (e) {}
})();
"""

private fun htmlAttribute(value: String): String = value
    .replace("&", "&amp;")
    .replace("\"", "&quot;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")

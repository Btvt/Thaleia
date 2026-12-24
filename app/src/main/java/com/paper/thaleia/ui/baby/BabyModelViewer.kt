package com.paper.thaleia.ui.baby

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewAssetLoader
import com.paper.thaleia.BuildConfig
import com.paper.thaleia.R
import com.paper.thaleia.domain.BabyStageContent
import java.io.ByteArrayInputStream
import java.util.Locale

/** Local origin served by WebViewAssetLoader. No real network host exists behind it. */
internal const val BABY_VIEWER_HOST = "appassets.androidplatform.net"
internal const val BABY_VIEWER_ORIGIN = "https://$BABY_VIEWER_HOST"
private const val BABY_VIEWER_ASSET_DIR = "/assets/baby/"
private const val BABY_VIEWER_LOG_TAG = "BabyViewer"
private const val BABY_VIEWER_HEIGHT_DP = 340

/**
 * Interactive local 3D viewer for the Baby page.
 *
 * The WebView only loads files from assets/baby/ through WebViewAssetLoader. Every other
 * request is answered with a local 404 and navigation is blocked, so the viewer stays offline.
 * The WebView is created lazily with the Baby page and destroyed when the page leaves.
 *
 * The stage chooses its own local model through [BabyStageContent.modelId]. When the shown
 * stage changes (for example from the timeline preview), the page keeps the WebView and asks
 * the viewer to swap models with a short fade, so only the needed GLB is loaded.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BabyModelViewer(
    stage: BabyStageContent,
    language: String,
    modifier: Modifier = Modifier,
    showPersonalNote: Boolean = false,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val modelId = stage.modelId
    val animations = remember(stage.id) { stage.animations.joinToString(",") }

    val resetText = stringResource(R.string.baby_model_reset)
    val loadingText = stringResource(R.string.baby_model_loading)
    val webglText = stringResource(R.string.baby_model_webgl_unavailable)
    val failedText = stringResource(R.string.baby_model_load_failed)
    val accessibilityText = stringResource(R.string.baby_model_accessibility)
    val personalNote = stringResource(R.string.baby_model_personal_note)

    val foreground = MaterialTheme.colorScheme.onSurfaceVariant
    val chip = MaterialTheme.colorScheme.surfaceContainerLowest
    val line = MaterialTheme.colorScheme.outlineVariant
    val background = MaterialTheme.colorScheme.surfaceContainerHigh
    val glow = lerp(background, MaterialTheme.colorScheme.primary, 0.30f)

    val viewerTexts = remember(loadingText, webglText, failedText) {
        ViewerTexts(loadingText, webglText, failedText)
    }
    val modelSignature = "$modelId|$animations"
    // The page URL only changes when the language or theme changes. Stage changes keep the
    // WebView and ask the viewer to swap models with a short fade instead of reloading.
    val pageUrl = remember(language, viewerTexts, foreground, background, glow) {
        buildViewerUrl(
            modelId = modelId,
            animations = animations,
            language = language,
            texts = viewerTexts,
            foreground = foreground.toArgb(),
            background = background.toArgb(),
            glow = glow.toArgb(),
        )
    }

    var failed by remember { mutableStateOf(false) }

    val assetLoader = remember(context) {
        WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
            .build()
    }

    val webView = remember(context, assetLoader) {
        createBabyWebView(context, assetLoader) { failed = true }
    }

    DisposableEffect(lifecycleOwner, webView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    webView.onResume()
                    webView.resumeTimers()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    webView.onPause()
                    webView.pauseTimers()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.evaluateJavascript("window.babyViewer && babyViewer.dispose && babyViewer.dispose()", null)
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BABY_VIEWER_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_baby),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = failedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            AndroidView(
                factory = {
                    webView.apply {
                        tag = ViewerPage(pageUrl, modelSignature)
                        contentDescription = accessibilityText
                        loadUrl(pageUrl)
                    }
                },
                update = { view ->
                    val page = view.tag as? ViewerPage
                    when {
                        page == null || page.pageUrl != pageUrl -> {
                            view.tag = ViewerPage(pageUrl, modelSignature)
                            view.contentDescription = accessibilityText
                            view.loadUrl(pageUrl)
                        }
                        page.modelSignature != modelSignature -> {
                            view.tag = ViewerPage(pageUrl, modelSignature)
                            view.evaluateJavascript(
                                "window.babyViewer && babyViewer.setStage('$modelId','$animations')",
                                null,
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = accessibilityText },
            )
            Surface(
                onClick = { webView.evaluateJavascript("window.babyViewer && babyViewer.reset && babyViewer.reset()", null) },
                shape = RoundedCornerShape(50),
                color = chip,
                border = BorderStroke(1.dp, line),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                Text(
                    text = resetText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
            if (showPersonalNote) {
                Text(
                    text = personalNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

private data class ViewerPage(
    val pageUrl: String,
    val modelSignature: String,
)

private data class ViewerTexts(
    val loading: String,
    val webgl: String,
    val failed: String,
)

private fun hexColor(argb: Int): String = String.format(Locale.ROOT, "#%06X", argb and 0x00FFFFFF)

private fun buildViewerUrl(
    modelId: String,
    animations: String,
    language: String,
    texts: ViewerTexts,
    foreground: Int,
    background: Int,
    glow: Int,
): String {
    val builder = Uri.parse("$BABY_VIEWER_ORIGIN/assets/baby/index.html").buildUpon()
    builder.appendQueryParameter("lang", language)
    builder.appendQueryParameter("model", modelId)
    builder.appendQueryParameter("anims", animations)
    builder.appendQueryParameter("loading", texts.loading)
    builder.appendQueryParameter("webgl", texts.webgl)
    builder.appendQueryParameter("failed", texts.failed)
    builder.appendQueryParameter("fg", hexColor(foreground))
    builder.appendQueryParameter("bg", hexColor(background))
    builder.appendQueryParameter("glow", hexColor(glow))
    return builder.build().toString()
}

@SuppressLint("SetJavaScriptEnabled")
private fun createBabyWebView(
    context: android.content.Context,
    assetLoader: WebViewAssetLoader,
    onFailed: () -> Unit,
): WebView = WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )
    setBackgroundColor(Color.TRANSPARENT)
    setLayerType(View.LAYER_TYPE_HARDWARE, null)
    setOnTouchListener { view, event ->
        // Keep page scroll away while a finger is on the 3D viewer.
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> view.parent?.requestDisallowInterceptTouchEvent(true)
            android.view.MotionEvent.ACTION_UP,
            android.view.MotionEvent.ACTION_CANCEL,
            -> view.parent?.requestDisallowInterceptTouchEvent(false)
            else -> Unit
        }
        false
    }
    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        setSupportZoom(false)
        builtInZoomControls = false
        displayZoomControls = false
        mediaPlaybackRequiresUserGesture = true
        cacheMode = WebSettings.LOAD_DEFAULT
    }
    webViewClient = BabyViewerClient(assetLoader, onFailed)
    webChromeClient = object : WebChromeClient() {
        override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
            if (BuildConfig.DEBUG) {
                Log.d(BABY_VIEWER_LOG_TAG, "${message.messageLevel()}: ${message.message()}")
            }
            return true
        }
    }
}

/**
 * Allows only files inside assets/baby/ on the local WebViewAssetLoader origin.
 * All other requests, including any remote URL, get a local empty 404 response.
 */
private class BabyViewerClient(
    private val assetLoader: WebViewAssetLoader,
    private val onFailed: () -> Unit,
) : WebViewClient() {
    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val url = request.url
        return if (url.scheme == "https" && url.host == BABY_VIEWER_HOST && url.path?.startsWith(BABY_VIEWER_ASSET_DIR) == true) {
            assetLoader.shouldInterceptRequest(url) ?: blockedResponse()
        } else {
            if (BuildConfig.DEBUG) Log.d(BABY_VIEWER_LOG_TAG, "Blocked request: ${url.scheme}://${url.host}${url.path}")
            blockedResponse()
        }
    }

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) onFailed()
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onFailed()
        return true
    }

    private fun blockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", 404, "Not found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
}

package com.example.ui.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.PortalUiState

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPortalScreen(
    uiState: PortalUiState,
    onPageStarted: (String?) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onPageFinished: (String?, Boolean, Boolean) -> Unit,
    onPageTitleChanged: (String?) -> Unit,
    onWebError: (String?) -> Unit,
    onUpdateHistory: (Boolean, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onReloadClick: () -> Unit,
    onOpenExternalBrowser: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var destroyedWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedTargetUrl by remember { mutableStateOf(uiState.currentWebUrl) }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    var rendererCrashed by remember { mutableStateOf(false) }

    BackHandler(enabled = uiState.canGoBack) {
        webViewRef?.let { webView ->
            if (webView.canGoBack()) {
                webView.goBack()
                onUpdateHistory(webView.canGoBack(), webView.canGoForward())
            }
        }
    }

    LaunchedEffect(uiState.currentWebUrl) {
        if (uiState.currentWebUrl != lastLoadedTargetUrl) {
            lastLoadedTargetUrl = uiState.currentWebUrl
            if (rendererCrashed) {
                rendererCrashed = false
                webViewGeneration++
            } else {
                webViewRef?.loadUrl(uiState.currentWebUrl)
            }
        }
    }

    LaunchedEffect(uiState.reloadSignal) {
        if (uiState.reloadSignal > 0) {
            if (rendererCrashed || webViewRef == null) {
                rendererCrashed = false
                webViewGeneration++
            } else {
                webViewRef?.reload()
            }
        }
    }

    LaunchedEffect(uiState.backSignal) {
        if (uiState.backSignal > 0) {
            webViewRef?.let { webView ->
                if (webView.canGoBack()) {
                    webView.goBack()
                    onUpdateHistory(webView.canGoBack(), webView.canGoForward())
                }
            }
        }
    }

    LaunchedEffect(uiState.forwardSignal) {
        if (uiState.forwardSignal > 0) {
            webViewRef?.let { webView ->
                if (webView.canGoForward()) {
                    webView.goForward()
                    onUpdateHistory(webView.canGoBack(), webView.canGoForward())
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("portal_screen")
    ) {
        PortalBrowserBar(
            currentUrl = uiState.currentWebUrl,
            canGoBack = uiState.canGoBack,
            canGoForward = uiState.canGoForward,
            onBackClick = onBackClick,
            onForwardClick = onForwardClick,
            onReloadClick = onReloadClick,
            onCopyUrl = { onCopyUrl(uiState.currentWebUrl) },
            onOpenExternalBrowser = { onOpenExternalBrowser(uiState.currentWebUrl) }
        )

        AnimatedVisibility(visible = uiState.isLoading && !uiState.hasError) {
            LinearProgressIndicator(
                progress = { (uiState.loadingProgress.coerceIn(5, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            key(webViewGeneration) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("portal_webview"),
                    factory = { context ->
                        WebView(context).apply {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                setRendererPriorityPolicy(
                                    WebView.RENDERER_PRIORITY_IMPORTANT,
                                    false
                                )
                            }
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                loadsImagesAutomatically = true
                                mediaPlaybackRequiresUserGesture = false
                                javaScriptCanOpenWindowsAutomatically = true
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    onProgressChanged(newProgress)
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    onPageTitleChanged(title)
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUri = request?.url ?: return false
                                    val scheme = targetUri.scheme?.lowercase()
                                    if (scheme == "http" || scheme == "https") {
                                        return false
                                    }
                                    return try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, targetUri).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                        true
                                    } catch (_: ActivityNotFoundException) {
                                        true
                                    }
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    onPageStarted(url)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    onPageFinished(
                                        url,
                                        view?.canGoBack() ?: false,
                                        view?.canGoForward() ?: false
                                    )
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        onWebError(error?.description?.toString())
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    val crashed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        detail?.didCrash() ?: false
                                    } else {
                                        false
                                    }
                                    Log.w("WebPortalScreen", "WebView renderer gone (didCrash=$crashed); detaching and showing recovery UI")
                                    if (webViewRef === view) {
                                        webViewRef = null
                                    }
                                    view?.let { deadView ->
                                        destroyedWebViewRef = deadView
                                        (deadView.parent as? ViewGroup)?.removeView(deadView)
                                        deadView.destroy()
                                    }
                                    rendererCrashed = true
                                    onWebError(null)
                                    return true
                                }
                            }
                            loadUrl(uiState.currentWebUrl)
                            webViewRef = this
                        }
                    },
                    update = { view ->
                        webViewRef = view
                    },
                    onRelease = { view ->
                        if (webViewRef === view) {
                            webViewRef = null
                        }
                        if (destroyedWebViewRef !== view) {
                            view.stopLoading()
                            view.onPause()
                            view.webChromeClient = null
                            (view.parent as? ViewGroup)?.removeView(view)
                            view.destroy()
                        } else {
                            destroyedWebViewRef = null
                        }
                    }
                )
            }

            if (uiState.hasError) {
                PortalErrorOverlay(
                    errorMessage = uiState.errorMessage,
                    onRetry = onReloadClick,
                    onOpenExternalBrowser = { onOpenExternalBrowser(uiState.currentWebUrl) }
                )
            }
        }
    }
}

@Composable
private fun PortalBrowserBar(
    currentUrl: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onReloadClick: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenExternalBrowser: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onCopyUrl,
                modifier = Modifier
                    .weight(1f)
                    .testTag("portal_url_pill"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = Uri.parse(currentUrl).host ?: currentUrl,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.portal_cd_copy_url),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            IconButton(
                onClick = onBackClick,
                enabled = canGoBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("portal_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.portal_cd_back)
                )
            }

            IconButton(
                onClick = onForwardClick,
                enabled = canGoForward,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("portal_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.portal_cd_forward)
                )
            }

            IconButton(
                onClick = onReloadClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("portal_reload_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.portal_cd_reload)
                )
            }

            IconButton(
                onClick = onOpenExternalBrowser,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("portal_external_browser_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = stringResource(R.string.portal_cd_open_browser)
                )
            }
        }
    }
}

@Composable
private fun PortalErrorOverlay(
    errorMessage: String?,
    onRetry: () -> Unit,
    onOpenExternalBrowser: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.portal_error_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = errorMessage?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.portal_error_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("portal_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_retry))
                    }
                    OutlinedButton(
                        onClick = onOpenExternalBrowser,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("portal_error_browser_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_open_external_browser))
                    }
                }
            }
        }
    }
}

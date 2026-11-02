package com.scampy_hippos.deals.ui.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebViewDatabase
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader
import com.scampy_hippos.deals.ui.theme.White
import kotlinx.coroutines.delay

// ============================================================================
// PRIVATE BROWSER
// Opens a bank (or any https site) inside the app without leaving a trace:
//  - not Chrome / Custom Tabs, so nothing lands in the phone's browser history, cookies or autofill
//  - cookies, site storage, cache and history are wiped when it opens AND when it closes
//    (opening covers a session cut short by the app being killed)
//  - no saved passwords or form data, no downloads, no camera/mic/location, no other apps
//  - screenshots and the recent-apps preview are blocked while it's open
// Phone links (tel:) open the phone app with the number filled in - the person still chooses to call.
// Used by Safety Net's "Find a shelter"; e.g.
//   PrivateBrowserScreen(startUrl = link.url, title = link.name, onClose = ...)
// ============================================================================

@Composable
fun PrivateBrowserScreen(
    startUrl: String,
    title: String,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    var webView by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(startUrl) }
    var progress by remember { mutableFloatStateOf(0f) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showPrivacyNote by remember { mutableStateOf(true) }

    // No screenshots or recent-apps thumbnail of someone's bank account
    if (!isPreview) {
        DisposableEffect(Unit) {
            val window = context.findActivity()?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        }
    }

    // Blocked-link messages disappear on their own
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000)
            notice = null
        }
    }

    BackHandler {
        val view = webView
        if (view != null && view.canGoBack()) view.goBack() else onClose()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(White)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        PrivateBrowserTopBar(
            title = title,
            host = PrivateBrowserPolicy.displayHost(currentUrl),
            isSecure = PrivateBrowserPolicy.decide(currentUrl) == PrivateBrowserPolicy.Decision.LOAD,
            canGoBack = canGoBack,
            canGoForward = canGoForward,
            onClose = onClose,
            onBack = { webView?.goBack() },
            onForward = { webView?.goForward() },
            onReload = { webView?.reload() }
        )

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = Purple,
                trackColor = SoftGreenHeader
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        if (showPrivacyNote) {
            PrivacyNote(onDismiss = { showPrivacyNote = false })
        }

        Box(modifier = Modifier.weight(1f)) {
            if (isPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFF4F4F4)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Web page", color = Navy.copy(alpha = 0.5f))
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        wipePrivateBrowsingData(viewContext, null)
                        createPrivateWebView(
                            context = viewContext,
                            onPageStarted = { url ->
                                currentUrl = url
                                isLoading = true
                            },
                            onPageFinished = { isLoading = false },
                            onProgress = { progress = it / 100f },
                            onHistoryChanged = { view ->
                                canGoBack = view.canGoBack()
                                canGoForward = view.canGoForward()
                                view.url?.let { currentUrl = it }
                            },
                            onBlocked = { notice = it }
                        ).also {
                            webView = it
                            it.loadUrl(startUrl)
                        }
                    },
                    onRelease = { view ->
                        wipePrivateBrowsingData(view.context, view)
                        view.destroy()
                        webView = null
                    }
                )
            }

            notice?.let { message ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Navy,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Text(
                        text = message,
                        color = White,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

// ============================================================================
// TOP BAR + PRIVACY NOTE
// ============================================================================

@Composable
private fun PrivateBrowserTopBar(
    title: String,
    host: String,
    isSecure: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit
) {
    Surface(color = SoftGreenHeader, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(40.dp)
                    .background(Purple, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close and clear", tint = White)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // The real address, so the user can check they're on their bank's site
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSecure) {
                        Icon(Icons.Default.Lock, contentDescription = "Secure", tint = Navy, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = host,
                        fontSize = 12.sp,
                        color = Navy.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onBack, enabled = canGoBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Navy.copy(alpha = if (canGoBack) 1f else 0.3f))
            }
            IconButton(onClick = onForward, enabled = canGoForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = Navy.copy(alpha = if (canGoForward) 1f else 0.3f))
            }
            IconButton(onClick = onReload) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Navy)
            }
        }
    }
}

@Composable
private fun PrivacyNote(onDismiss: () -> Unit) {
    Surface(
        color = PaleLavenderCard,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nothing you do here is saved on this phone. Your bank may still email or text you about a new sign-in.",
                fontSize = 12.sp,
                color = Navy,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) { Text("OK", color = Purple, fontWeight = FontWeight.Bold) }
        }
    }
}

// ============================================================================
// WEBVIEW SETUP + WIPING
// ============================================================================

@SuppressLint("SetJavaScriptEnabled") // Bank sites don't work without JavaScript
private fun createPrivateWebView(
    context: Context,
    onPageStarted: (String) -> Unit,
    onPageFinished: () -> Unit,
    onProgress: (Int) -> Unit,
    onHistoryChanged: (WebView) -> Unit,
    onBlocked: (String) -> Unit
): WebView = WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

    // Keep passwords and card numbers out of Google's / the keyboard's autofill and password manager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true // Needed to sign in; wiped on close
        cacheMode = WebSettings.LOAD_NO_CACHE
        allowFileAccess = false
        allowContentAccess = false
        setGeolocationEnabled(false)
        // Links that open a new window load here instead
        setSupportMultipleWindows(false)
        javaScriptCanOpenWindowsAutomatically = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
    }

    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            val decision = PrivateBrowserPolicy.decide(url)
            if (decision == PrivateBrowserPolicy.Decision.DIAL) {
                PrivateBrowserPolicy.phoneNumber(url)?.let { openDialer(view.context, it, onBlocked) }
                return true
            }
            PrivateBrowserPolicy.blockedMessage(decision)?.let {
                onBlocked(it)
                return true
            }
            return false
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = onPageStarted(url)

        override fun onPageFinished(view: WebView, url: String) {
            onPageFinished()
            onHistoryChanged(view)
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = onHistoryChanged(view)

        // SSL errors aren't overridden: the default cancels the page, which is what a bank needs
    }

    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) = onProgress(newProgress)

        // No camera, microphone or location for websites
        override fun onPermissionRequest(request: PermissionRequest) = request.deny()

        override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) =
            callback.invoke(origin, false, false)

        // No file uploads - the file picker could expose the phone's photos and files
        override fun onShowFileChooser(
            webView: WebView,
            filePathCallback: ValueCallback<Array<android.net.Uri>>,
            fileChooserParams: FileChooserParams
        ): Boolean = false
    }

    // Statements etc. would land in Downloads, where anyone with the phone could find them
    setDownloadListener { _, _, _, _, _ -> onBlocked(PrivateBrowserPolicy.DOWNLOAD_BLOCKED_MESSAGE) }
}

/**
 * Clears everything a browsing session can leave on the phone. Cookies and site storage are
 * shared by every WebView in the app, so this works without [webView]; the cache and history
 * need the instance.
 */
private fun wipePrivateBrowsingData(context: Context, webView: WebView?) {
    webView?.apply {
        stopLoading()
        clearHistory()
        clearCache(true)
        clearFormData()
        clearSslPreferences()
    }
    CookieManager.getInstance().apply {
        removeAllCookies(null)
        removeSessionCookies(null)
        flush()
    }
    WebStorage.getInstance().deleteAllData()
    WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()
}

private fun openDialer(context: Context, phone: String, onFailed: (String) -> Unit) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))
    } catch (_: ActivityNotFoundException) {
        onFailed("No phone app found. The number is $phone")
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true)
@Composable
fun PrivateBrowserScreenPreview() {
    PrivateBrowserScreen(
        startUrl = canadianBankLinks[0].url,
        title = canadianBankLinks[0].name,
        onClose = {}
    )
}

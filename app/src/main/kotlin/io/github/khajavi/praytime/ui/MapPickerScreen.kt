package io.github.khajavi.praytime.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.Locale

private const val MAP_ORIGIN = "https://appassets.androidplatform.net"
private const val MAP_BASE_URL = "$MAP_ORIGIN/assets/map/"
private const val TAG = "MapPickerScreen"

/**
 * Interactive OpenStreetMap / Esri Satellite location picker using Kahoo's vendored Leaflet assets.
 * Assets are served from a virtual HTTPS origin via [WebViewClient.shouldInterceptRequest] so
 * tile servers receive a valid HTTPS Referer header while keeping file access disabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapPickerScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val surfaceColorArgb = MaterialTheme.colorScheme.surface.toArgb()
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val initialUrl = remember {
        val darkFlag = if (isDark) 1 else 0
        String.format(
            Locale.US,
            "%sindex.html?lat=%.6f&lon=%.6f&z=13&dark=%d",
            MAP_BASE_URL,
            uiState.location.latitude,
            uiState.location.longitude,
            darkFlag
        )
    }

    fun fetchGpsAndUpdateMap() {
        viewModel.fetchCurrentGpsCoordinates(
            onSuccess = { lat, lon ->
                webViewRef?.post {
                    val js = String.format(Locale.US, "window.setPickedLocation(%.6f, %.6f, 16);", lat, lon)
                    webViewRef?.evaluateJavascript(js, null)
                }
            },
            onFailure = { message ->
                webViewRef?.post {
                    webViewRef?.evaluateJavascript("window.onGeoLookupFinished();", null)
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsAndUpdateMap()
        } else {
            webViewRef?.post {
                webViewRef?.evaluateJavascript("window.onGeoLookupFinished();", null)
            }
            Toast.makeText(context, "دسترسی به موقعیت مکانی رد شد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestMyLocation() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            fetchGpsAndUpdateMap()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                removeJavascriptInterface("AndroidBridge")
                destroy()
            }
            webViewRef = null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "انتخاب مکان روی نقشه",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        BackChevron(color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            factory = { ctx ->
                @SuppressLint("SetJavaScriptEnabled")
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(surfaceColorArgb)

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    @Suppress("DEPRECATION")
                    settings.allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    settings.allowUniversalAccessFromFileURLs = false
                    settings.userAgentString = "${settings.userAgentString} PrayTimeWidget/1.0"

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                            Log.w(TAG, "JS [${msg.messageLevel()}] ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})")
                            return true
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url ?: return null
                            val full = url.toString()
                            if (!full.startsWith(MAP_BASE_URL)) return null

                            val relPath = (url.path ?: return null)
                                .removePrefix("/assets/map/")
                                .trimStart('/')
                            if (relPath.isEmpty() || relPath.contains("..")) return null

                            val mimeType = when (relPath.substringAfterLast('.', "").lowercase(Locale.US)) {
                                "html" -> "text/html"
                                "css" -> "text/css"
                                "js" -> "application/javascript"
                                "png" -> "image/png"
                                "svg" -> "image/svg+xml"
                                "jpg", "jpeg" -> "image/jpeg"
                                else -> "application/octet-stream"
                            }

                            return try {
                                val stream = ctx.assets.open("map/$relPath")
                                WebResourceResponse(mimeType, "UTF-8", stream)
                            } catch (e: IOException) {
                                Log.w(TAG, "Missing map asset: map/$relPath", e)
                                WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null)
                            }
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val uri = request?.url ?: return true
                            if (uri.toString().startsWith(MAP_BASE_URL)) {
                                return false
                            }
                            if (uri.scheme == "http" || uri.scheme == "https") {
                                runCatching {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri.toString())))
                                }
                            }
                            return true
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            Log.w(TAG, "WebError ${error?.errorCode}: ${error?.description} for ${request?.url}")
                        }

                        override fun onReceivedHttpError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            errorResponse: WebResourceResponse?
                        ) {
                            Log.w(TAG, "HTTP ${errorResponse?.statusCode} for ${request?.url}")
                        }
                    }

                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onLocationPicked(lat: Double, lon: Double) {
                                if (lat.isNaN() || lon.isNaN() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                                    return
                                }
                                post {
                                    viewModel.setLocationFromMap(lat, lon)
                                    onNavigateBack()
                                }
                            }

                            @JavascriptInterface
                            fun onRequestMyLocation() {
                                post { requestMyLocation() }
                            }
                        },
                        "AndroidBridge"
                    )

                    loadUrl(initialUrl)
                    webViewRef = this
                }
            },
            update = { webView ->
                webView.post {
                    webView.evaluateJavascript("window.dispatchEvent(new Event('resize'));", null)
                }
            }
        )
    }
}

@Composable
private fun BackChevron(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.35f, h * 0.2f)
            lineTo(w * 0.65f, h * 0.5f)
            lineTo(w * 0.35f, h * 0.8f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

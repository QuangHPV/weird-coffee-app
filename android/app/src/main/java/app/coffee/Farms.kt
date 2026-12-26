package app.coffee

import android.annotation.SuppressLint
import android.content.Intent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView

private const val HOST = "farms.local"   // not a real site: every file is answered from inside the app

private fun Color.css() = "#%06X".format(toArgb() and 0xFFFFFF)

/** The page's colour names, filled from the app's theme. */
private fun themeCss(p: Palette): String {
    val base = ":root { --bg: ${p.bg.css()}; --panel: ${p.panel.css()}; --text: ${p.text.css()}; --muted: ${p.muted.css()}; --line: ${p.line.css()}; --accent: ${p.accent.css()}; }"
    return if (p.dark) "$base .farm-stage, .farm-thumb { --land: #242a30; --origin: #3d4a44; --hi: #5fe0cf; --halo: #14181c; --coast: #14181c; --dot: #f2b45a; }" else base
}

/** The Farms map: the Mac page's own map (assets/farms), drawn from the beans saved on this phone. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FarmsScreen(vm: AppState) {
    val p = LocalPalette.current
    val beans = vm.beansJson
    key(p.name, beans) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            onRelease = { it.destroy() },
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(p.bg.toArgb())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true    // remembers the map theme
                    val web = this
                    addJavascriptInterface(object {
                        @JavascriptInterface fun takeLot(): String = (vm.mapLot ?: "").also { vm.mapLot = null }
                        @JavascriptInterface fun openLot(id: String): Boolean {
                            if (vm.beans.none { it.id == id && it.roaster in vm.roasters }) return false
                            web.post { vm.openLot(id) }   // the screen changes on the main thread
                            return true
                        }
                    }, "app")
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            if (request.url.host != HOST) return null
                            val name = request.url.lastPathSegment ?: return null
                            val type = when (name.substringAfterLast('.')) {
                                "html" -> "text/html"; "js" -> "text/javascript"; "css" -> "text/css"; else -> "application/json"
                            }
                            val body = when (name) {
                                "beans.json" -> beans.byteInputStream()
                                "theme.css" -> themeCss(p).byteInputStream()
                                else -> runCatching { context.assets.open("farms/$name") }.getOrNull() ?: return null
                            }
                            return WebResourceResponse(type, "utf-8", body)
                        }

                        // A bean's link opens in the browser.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            if (request.url.host == HOST) return false
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
                            return true
                        }
                    }
                    loadUrl("https://$HOST/index.html")
                }
            },
        )
    }
}

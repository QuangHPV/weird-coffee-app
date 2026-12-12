package app.coffee

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/** First screen: pair this phone with the Mac. The Mac's Devices tab shows a QR code, an address and a code. */
@Composable
fun ConnectScreen(vm: AppState) {
    val p = LocalPalette.current
    var host by remember { mutableStateOf(vm.settings.host) }
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf(Build.MODEL ?: "Phone") }
    var error by remember { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }

    fun pair(h: String, c: String, others: List<String> = emptyList()) {
        working = true; error = null
        vm.connect(h, c, name, others) { message -> working = false; error = message }
    }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val text = result.contents ?: return@rememberLauncherForActivityResult
        val link = Uri.parse(text)
        val scannedHost = link.getQueryParameter("host")
        val scannedCode = link.getQueryParameter("code")
        if (link.scheme == "anothercup" && scannedHost != null && scannedCode != null) { host = scannedHost; code = scannedCode; pair(scannedHost, scannedCode, link.getQueryParameters("alt")) }
        else error = "That is not an Another Cup code."
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(56.dp))
        Image(painterResource(R.drawable.ic_launcher_art), null, Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Heading("Another Cup", size = 34f)
            Txt("Connect this phone to your Mac.", size = 16f, color = p.muted)
        }
        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Step(1, "On the Mac, open Another Cup and choose the Devices tab.")
            Step(2, "Choose Connect a phone.")
            Step(3, "Scan the QR code it shows.")
        }
        Spacer(Modifier.height(4.dp))
        Btn("Scan QR code", {
            scanner.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setPrompt("Scan the code on the Mac").setBeepEnabled(false).setOrientationLocked(false))
        }, Modifier.fillMaxWidth(), primary = true, enabled = !working, icon = Icons.Scan)
        if (!manual) Txt(
            "Enter the address and code instead", Modifier.fillMaxWidth().tap(true) { manual = true }.padding(vertical = 8.dp), size = 14f, weight = 600, color = p.accent,
            align = androidx.compose.ui.text.style.TextAlign.Center,
        ) else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Eyebrow("Mac address")
            Field(host, { host = it }, placeholder = "192.168.0.35:8000", keyboard = KeyboardType.Uri)
            Eyebrow("Pairing code")
            Field(code, { code = it.uppercase() }, placeholder = "ABCD-1234")
            Eyebrow("Name of this phone")
            Field(name, { name = it })
            Btn(if (working) "Connecting…" else "Connect", { pair(host, code) }, Modifier.fillMaxWidth(), enabled = host.isNotBlank() && code.isNotBlank() && !working)
        }
        error?.let { Txt(it, size = 13.5f, color = p.no) }
        if (working && !manual) Muted("Connecting…")
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Step(n: Int, text: String) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.Top) {
        Txt("$n", Modifier.width(30.dp), size = 15f, weight = 700, color = p.accent, font = androidx.compose.ui.text.font.FontFamily.Monospace, lineHeight = 22f)
        Txt(text, Modifier.weight(1f), size = 15f, lineHeight = 22f)
    }
}

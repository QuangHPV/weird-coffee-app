package app.coffee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp

private val ROW_HEIGHT = 60.dp

@Composable
private fun Row2(label: String, value: String? = null, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).tap(true, onClick).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(label, Modifier.weight(1f), size = 15.5f)
        if (value != null) Txt(value, size = 14f, color = p.muted)
        Spacer(Modifier.width(8.dp))
        Glyph(Icons.Forward, p.muted, 17.dp)
    }
}

/** Settings: a list of sections; each opens as its own page, the way the Mac's Settings does. */
@Composable
fun SettingsScreen(vm: AppState, askNotifications: () -> Unit) {
    val p = LocalPalette.current
    var page by remember { mutableStateOf<String?>(null) }
    BackHandler(page != null) { page = null }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        when (page) {
            null -> {
                Row2("Appearance", themeName(vm.theme)) { page = "appearance" }
                Hairline(Modifier.padding(horizontal = 20.dp))
                Row2("Roasters", "${vm.roasters.size} of ${vm.allRoasters.size}") { page = "roasters" }
                Hairline(Modifier.padding(horizontal = 20.dp))
                Row(Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Txt("Notifications", size = 15.5f); Muted("New beans and new app versions", size = 12.5f) }
                    Toggle(vm.notifications) { on -> vm.chooseNotifications(on); if (on) askNotifications() }
                }
                Hairline(Modifier.padding(horizontal = 20.dp))
                Row2("This phone", null) { page = "phone" }
            }
            "appearance" -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SubHead("Appearance") { page = null }
                for ((key, label, note) in listOf(
                    Triple("system", "System", "Neutral by day, Dark by night"), Triple("neutral", "Neutral", "White, black hairlines, color only for taste"),
                    Triple("coffee", "Coffee", "Warm paper and brown"), Triple("dark", "Dark", "Pure black"),
                )) {
                    val on = vm.theme == key
                    val swatch = when (key) { "dark" -> DarkPalette; "coffee" -> CoffeePalette; else -> NeutralPalette }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).border(1.dp, if (on) p.accent else p.line, RoundedCornerShape(6.dp)).tap(true) { vm.chooseTheme(key) }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)).background(swatch.bg).border(1.dp, swatch.line, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                            Box(Modifier.size(22.dp, 14.dp).background(swatch.quads.getValue("funky-rich").active, RoundedCornerShape(2.dp)))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) { Txt(label, size = 15.5f, weight = 650); Muted(note, size = 12.5f) }
                        if (on) Glyph(Icons.Check, p.accent, 20.dp)
                    }
                }
            }
            "roasters" -> {
                var chosen by remember { mutableStateOf(vm.roasters) }
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubHead("Roasters") { page = null }
                    Muted("The roasters that appear in Browse and Activity.")
                    for (name in vm.allRoasters) CheckRow(name, name in chosen, { on -> chosen = if (on) chosen + name else chosen - name })
                    Spacer(Modifier.height(8.dp))
                    Btn("Save", { vm.saveRoasters(chosen) }, primary = true, enabled = chosen.isNotEmpty() && chosen != vm.roasters && true)
                }
            }
            else -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SubHead("This phone") { page = null }
                Row { Txt("Mac", Modifier.width(110.dp), size = 14f, color = p.muted); Txt(vm.settings.host, size = 14f) }
                Row { Txt("App version", Modifier.width(110.dp), size = 14f, color = p.muted); Txt(BuildConfig.VERSION_NAME, size = 14f) }
                if (vm.updateState == "ready") Muted("Update ${vm.updateName} is ready to install.")
                Btn("Disconnect this phone", { vm.disconnect() }, danger = true)
            }
        }
    }
}

private fun themeName(key: String) = key.replaceFirstChar { it.uppercase() }

@Composable
private fun SubHead(title: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.tap(true, onBack), verticalAlignment = Alignment.CenterVertically) { Glyph(Icons.Back, p.muted, 18.dp); Txt("Settings", size = 13.5f, color = p.muted, weight = 600) }
        Heading(title, size = 24f)
    }
}

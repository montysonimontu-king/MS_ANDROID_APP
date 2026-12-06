package com.ms.mobileai
import android.Manifest
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Gold = Color(0xFFD4AF37)
class MainActivity : ComponentActivity() { override fun onCreate(s: Bundle?) { super.onCreate(s); setContent { App() } } }

@Composable fun App() {
    val c = LocalContext.current; val p = remember { P.get(c) }
    var step by remember { mutableStateOf(p.getString("step", "name")!!.let { if (it == "home") "lock" else it }) }
    var name by remember { mutableStateOf("") }; var pin by remember { mutableStateOf("") }; var key by remember { mutableStateOf("") }
    var cmd by remember { mutableStateOf("") }; var log by remember { mutableStateOf("") }
    fun go(s: String) { if (s != "lock") p.edit().putString("step", s).apply(); step = s }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    MaterialTheme(colorScheme = darkColorScheme(primary = Gold, onPrimary = Color.Black, background = Color.Black, surface = Color(0xFF0D0D0D))) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(Modifier.padding(24.dp).statusBarsPadding().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("MS MOBILE AI", color = Gold, style = MaterialTheme.typography.headlineLarge)
                Text("Your Phone. Your Voice. Your AI.", color = Color.Gray)
                when (step) {
                    "name" -> { Text("स्वागत है! तुम्हारा नाम?"); OutlinedTextField(name, { name = it }, label = { Text("नाम") })
                        Text("भाषा चुनो:"); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ p.edit().putString("name", name).putString("lang", "hi").apply(); go("pin") }) { Text("हिंदी") }
                            Button({ p.edit().putString("name", name).putString("lang", "en").apply(); go("pin") }) { Text("English") } } }
                    "pin" -> { Text("4-6 अंकों का PIN बनाओ"); OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text("PIN") })
                        Button({ if (pin.length >= 4) { p.edit().putString("pin", pin).apply(); pin = ""; go("key") } }) { Text("आगे") } }
                    "key" -> { Text("Claude API key डालो"); OutlinedTextField(key, { key = it }, label = { Text("sk-ant-...") })
                        Button({ p.edit().putString("key", key.trim()).apply(); go("perm") }) { Text("आगे") } }
                    "perm" -> { Text("परमिशन: हर बटन दबाकर अनुमति दो")
                        Button({ perm.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE, Manifest.permission.POST_NOTIFICATIONS)) }) { Text("1. माइक, कॉल, नोटिफिकेशन") }
                        Text("2. Accessibility = फोन पर पूरा कंट्रोल (टैप, टाइप, स्क्रॉल). लिस्ट में MS MOBILE AI ढूंढकर ON करो।", color = Color.Gray)
                        Button({ c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("2. Accessibility खोलो") }
                        Button({ c.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.packageName))) }) { Text("3. बैटरी छूट") }
                        Button({ go("lock") }) { Text("पूरा हुआ") } }
                    "lock" -> { Text("PIN डालो"); OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text("PIN") })
                        Button({ if (pin == p.getString("pin", null)) { pin = ""; go("home"); p.edit().putString("step", "home").apply() } }) { Text("खोलो") } }
                    else -> { Text("नमस्ते ${p.getString("name", "")}!", color = Gold)
                        Text(if (ControlService.inst != null) "Accessibility: ON ✅" else "Accessibility: OFF ❌ (परमिशन स्क्रीन से चालू करो)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button({ c.startForegroundService(Intent(c, AssistantService::class.java)) }) { Text("असिस्टेंट चालू") }
                            Button({ c.stopService(Intent(c, AssistantService::class.java)) }) { Text("बंद") } }
                        Text("बोलो: \"Hey MS, WhatsApp खोलो\"", color = Color.Gray)
                        OutlinedTextField(cmd, { cmd = it }, label = { Text("या यहां कमांड लिखो") }, modifier = Modifier.fillMaxWidth())
                        Button({ Brain.run(c, cmd) { log += "AI: $it\n" }; log += "तुम: $cmd\n"; cmd = "" }) { Text("भेजो") }
                        Text(log)
                        TextButton({ go("perm") }) { Text("परमिशन दोबारा") } }
                }
            }
        }
    }
}

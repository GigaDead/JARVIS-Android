package dev.jarvis.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.provider.Settings
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Cyan = Color(0xFF38DDFB)
private val Deep = Color(0xFF030B16)

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
        }
        setContent { JarvisScreen(
            onSpeak = { speak(it) },
            onCommand = { runCommand(it) },
            onToast = { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        ) }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    private fun runCommand(raw: String) {
        val command = raw.trim()
        val lower = command.lowercase(Locale.ROOT)
        when {
            lower.startsWith("open ") -> {
                val target = lower.removePrefix("open ").trim()
                val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                val match = apps.firstOrNull {
                    packageManager.getApplicationLabel(it).toString().lowercase().contains(target)
                }
                if (match != null) {
                    val launch = packageManager.getLaunchIntentForPackage(match.packageName)
                    if (launch != null) { startActivity(launch); speak("Opening $target") }
                    else speak("I can't launch that app.")
                } else speak("I couldn't find an app called $target.")
            }
            lower.contains("wifi") -> {
                startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)); speak("Opening Wi-Fi settings.")
            }
            lower.contains("bluetooth") -> {
                startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); speak("Opening Bluetooth settings.")
            }
            lower.contains("settings") -> {
                startActivity(Intent(Settings.ACTION_SETTINGS)); speak("Opening settings.")
            }
            lower.startsWith("search ") -> {
                val query = command.drop(7)
                startActivity(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query))
                speak("Searching the web for $query")
            }
            lower.startsWith("remind me") || lower.startsWith("set an alarm") -> {
                val i = Intent( if (lower.startsWith("set an alarm")) "android.intent.action.SET_ALARM" else "android.intent.action.SET_TIMER" )
                i.putExtra("android.intent.extra.alarm.MESSAGE", "JARVIS reminder")
                if (i.resolveActivity(packageManager) != null) startActivity(i)
                else speak("Your device does not have a compatible clock app.")
            }
            lower == "hello" || lower.contains("who are you") -> speak("At your service. I am JARVIS, your Android assistant.")
            else -> speak("I heard: $command. I can open apps, search the web, and open Wi-Fi, Bluetooth, or system settings.")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun JarvisScreen(onSpeak: (String) -> Unit, onCommand: (String) -> Unit, onToast: (String) -> Unit) {
    var transcript by remember { mutableStateOf("Systems online. Awaiting your command.") }
    var listening by remember { mutableStateOf(false) }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listening = false
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            transcript = spoken
            onCommand(spoken)
        } else transcript = "I didn't catch that. Try again."
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, background = Deep, surface = Color(0xFF081827),
        onBackground = Color(0xFFE4F8FF), onSurface = Color(0xFFE4F8FF)
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF06192A), Deep, Color.Black))).padding(22.dp)) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("J.A.R.V.I.S.", color = Cyan, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("ANDROID INTELLIGENCE", color = Cyan.copy(alpha = .65f), fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                Spacer(Modifier.height(30.dp))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(250.dp)) {
                    Box(Modifier.size(230.dp).border(1.dp, Cyan.copy(alpha = .24f), CircleShape))
                    Box(Modifier.size(190.dp).border(1.dp, Cyan.copy(alpha = .38f), CircleShape))
                    Box(Modifier.size(150.dp).border(2.dp, Cyan.copy(alpha = .72f), CircleShape).padding(12.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Cyan.copy(alpha = .24f), Color.Transparent)), CircleShape), contentAlignment = Alignment.Center) {
                            Text("J", color = Cyan, fontSize = 76.sp, fontWeight = FontWeight.ExtraLight)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(if (listening) "LISTENING..." else "ALL SYSTEMS NOMINAL", color = Cyan, fontSize = 12.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(22.dp))
                Surface(color = Color(0x660B2638), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, Cyan.copy(alpha = .22f), RoundedCornerShape(16.dp))) {
                    Text(transcript, Modifier.padding(18.dp), color = Color(0xFFD6F7FF), fontSize = 15.sp)
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
                        }
                        try { listening = true; voice.launch(intent) }
                        catch (_: Exception) { listening = false; onToast("Speech recognition isn't available on this device.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Color(0xFF00121C)),
                    shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth().height(58.dp)
                ) { Text("TAP TO SPEAK", fontWeight = FontWeight.Bold, letterSpacing = 2.sp) }
                Spacer(Modifier.height(12.dp))
                Text("VOICE INPUT • APP CONTROL • WEB SEARCH", color = Cyan.copy(alpha = .55f), fontSize = 9.sp, letterSpacing = 1.sp)
            }
        }
    }
}

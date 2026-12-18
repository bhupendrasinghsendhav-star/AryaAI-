package ai.aryaai.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AryaChatScreen() } }
    }
}
private data class ChatLine(val question: String, val answer: String)

@Composable
private fun AryaChatScreen() {
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatLine>() }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(18.dp)) {
            Text("AryaAI", style = MaterialTheme.typography.headlineLarge)
            Text("Private • On-device AI", style = MaterialTheme.typography.bodyMedium)
            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp)) {
                if (messages.isEmpty()) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("नमस्ते! मैं AryaAI हूँ।", style = MaterialTheme.typography.titleLarge)
                        Text("आप क्या जानना चाहते हैं?")
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(messages) { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.question, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)).padding(12.dp))
                                Text(item.answer, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(12.dp))
                            }
                        }
                    }
                }
            }
            OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), placeholder = { Text("अपना सवाल लिखें…") }, maxLines = 4)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                Button(enabled = input.isNotBlank(), onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        messages.add(ChatLine(q, "अभी local AI engine जोड़ा जा रहा है। यह शुरुआती native chat interface है।"))
                        input = ""
                    }
                }) { Text("Send") }
            }
        }
    }
}

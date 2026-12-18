package ai.aryaai.mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AryaChatScreen() } }
    }
}

@Composable
private fun AryaChatScreen(model: AryaChatViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    var modelMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? -> uri?.let(model::importModel) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("AryaAI", style = MaterialTheme.typography.headlineLarge)
            Text("On-device AI • केवल चुना हुआ model RAM में", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Model Manager", style = MaterialTheme.typography.titleMedium)
                    Text("Starter: Qwen3 0.6B Dynamic INT4 • लगभग 329 MB • Apache-2.0")
                    Text(
                        "Model APK में शामिल नहीं है। पहली बार इसे अलग से डाउनलोड करके import करें। Load करने पर ही RAM इस्तेमाल होगी।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "RAM की जरूरत फोन के अनुसार बदलती है; कुछ devices पर लगभग 2 GB या उससे अधिक working memory लग सकती है।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ModelCatalogue.starter.modelCardUrl)))
                        }) { Text("Model देखें") }
                        OutlinedButton(
                            onClick = { importPicker.launch(arrayOf("*/*")) },
                            enabled = !state.importing
                        ) { Text(if (state.importing) "Import…" else "Import .litertlm") }
                    }
                    if (state.models.isNotEmpty()) {
                        Box {
                            OutlinedButton(onClick = { modelMenu = true }, enabled = state.loadedModelName == null) {
                                Text(state.selectedModelName ?: "Model चुनें")
                            }
                            DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                                state.models.forEach { localModel ->
                                    DropdownMenuItem(
                                        text = { Text("${localModel.name} • ${localModel.sizeBytes / (1024 * 1024)} MB") },
                                        onClick = { model.selectModel(localModel.name); modelMenu = false }
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = model::loadSelectedModel,
                            enabled = state.selectedModelName != null && state.loadedModelName == null && !state.loading && !state.importing
                        ) { Text(if (state.loading) "Loading…" else "Load model") }
                        OutlinedButton(
                            onClick = model::unloadModel,
                            enabled = state.loadedModelName != null && !state.busy
                        ) { Text("Unload RAM") }
                        OutlinedButton(
                            onClick = model::deleteSelectedModel,
                            enabled = state.selectedModelName != null && state.loadedModelName != state.selectedModelName && !state.loading
                        ) { Text("Delete") }
                    }
                    Text(state.status, style = MaterialTheme.typography.bodySmall)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(AiTask.CHAT, AiTask.REASONING, AiTask.CODING).forEach { task ->
                    FilterChip(
                        selected = state.selectedTask == task,
                        onClick = { model.selectTask(task) },
                        label = { Text(when (task) {
                            AiTask.CHAT -> "Chat"
                            AiTask.REASONING -> "Reasoning"
                            AiTask.CODING -> "Coding"
                            else -> task.name
                        }) }
                    )
                }
            }
            Text("Image और Voice के अलग models अगले चरण में जोड़े जाएँगे।", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.messages.isEmpty()) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("नमस्ते! मैं AryaAI हूँ।", style = MaterialTheme.typography.titleLarge)
                        Text(if (state.loadedModelName == null) "पहले model import और load करें।" else "आपका सवाल सुनने के लिए तैयार हूँ।")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.messages) { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    item.question,
                                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)).padding(12.dp)
                                )
                                Text(
                                    item.answer.ifBlank { if (state.busy) "सोच रहा हूँ…" else "" },
                                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)).padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("अपना सवाल लिखें…") },
                maxLines = 4,
                enabled = state.loadedModelName != null && !state.busy
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                Button(
                    enabled = input.isNotBlank() && state.loadedModelName != null && !state.busy,
                    onClick = { model.sendMessage(input); input = "" }
                ) { Text(if (state.busy) "Thinking…" else "Send") }
            }
        }
    }
}

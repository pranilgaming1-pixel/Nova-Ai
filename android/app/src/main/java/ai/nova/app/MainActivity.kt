package ai.nova.app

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NovaScreen() }
    }
}

private data class ChatLine(val role: String, val text: String)

private suspend fun request(endpoint: String, path: String, body: JSONObject? = null): JSONObject =
    withContext(Dispatchers.IO) {
        val connection = (URL(endpoint.trimEnd('/') + path).openConnection() as HttpURLConnection)
        connection.requestMethod = if (body == null) "GET" else "POST"
        connection.connectTimeout = 8000
        connection.readTimeout = 120000
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream.bufferedReader().use { it.readText() }
        connection.disconnect()
        val result = JSONObject(text)
        if (code !in 200..299) error(result.optString("detail", "Request failed ($code)"))
        result
    }

@Composable
private fun NovaScreen() {
    var endpoint by remember { mutableStateOf("http://10.0.2.2:8000") }
    var input by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Connect to your NOVA backend") }
    var busy by remember { mutableStateOf(false) }
    var conversationId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    val lines = remember { mutableStateListOf(ChatLine("assistant", "Hello. I'm NOVA. What would you like to work on?")) }
    val scope = rememberCoroutineScope()
    val background = Brush.verticalGradient(listOf(Color(0xFF123D73), Color(0xFF07162E), Color(0xFF050D1C)))

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF4CA8FF), background = Color(0xFF07162E))) {
        Column(Modifier.fillMaxSize().background(background).padding(16.dp)) {
            Text("N O V A", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFBFEAFF))
            Text("PERSONAL AI", color = Color(0xFF80B9E8), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Backend URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    scope.launch {
                        status = try {
                            val h = request(endpoint, "/health")
                            "API: " + h.optString("api") + " · Ollama: " + h.optString("ollama") + " · " + h.optString("model")
                        } catch (e: Exception) { "Connection failed: " + (e.message ?: "unknown error") }
                    }
                }) { Text("Connect") }
                OutlinedButton(onClick = {
                    lines.clear()
                    conversationId = UUID.randomUUID().toString()
                    lines.add(ChatLine("assistant", "New conversation started."))
                }) { Text("New chat") }
            }
            Text(status, color = Color(0xFF9AB9D9), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(lines) { line ->
                    Surface(
                        color = if (line.role == "user") Color(0xFF155A9C) else Color(0xFF102A49),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(if (line.role == "user") 0.88f else 1f)
                    ) { Text(line.text, Modifier.padding(14.dp), color = Color(0xFFEAF5FF)) }
                }
            }
            OutlinedTextField(input, { input = it }, label = { Text("Message NOVA") }, modifier = Modifier.fillMaxWidth(), enabled = !busy)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val message = input.trim()
                    if (message.isNotEmpty() && !busy) {
                        input = ""
                        lines.add(ChatLine("user", message))
                        busy = true
                        scope.launch {
                            try {
                                val result = request(endpoint, "/chat", JSONObject().put("message", message).put("conversation_id", conversationId))
                                conversationId = result.getString("conversation_id")
                                lines.add(ChatLine("assistant", result.getString("response")))
                            } catch (e: Exception) {
                                lines.add(ChatLine("assistant", "Error: " + (e.message ?: "Could not reach NOVA")))
                            } finally { busy = false }
                        }
                    }
                },
                enabled = !busy && input.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Thinking…" else "Send") }
        }
    }
}

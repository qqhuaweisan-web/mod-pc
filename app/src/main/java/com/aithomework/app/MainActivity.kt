package com.aithomework.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeworkScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeworkScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Математика") }
    var endpoint by remember { mutableStateOf("https://api.openai.com/v1/chat/completions") }
    var model by remember { mutableStateOf("gpt-4o-mini") }
    var apiKey by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    val subjects = listOf("Математика", "Физика", "Химия", "История", "Биология", "Русский язык", "Английский язык", "Другой предмет")

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            error = ""
            try {
                val image = InputImage.fromFilePath(context, uri)
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener { result ->
                        question = listOf(question, result.text).filter { it.isNotBlank() }.joinToString("\n")
                        if (result.text.isBlank()) error = "Не удалось распознать текст. Попробуй более чёткое фото."
                        busy = false
                    }
                    .addOnFailureListener {
                        error = "Не получилось прочитать фото. Попробуй другое изображение."
                        busy = false
                    }
            } catch (_: Exception) {
                error = "Не удалось открыть изображение."
                busy = false
            }
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF3857D6))) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text("AI Homework") },
                actions = { TextButton(onClick = { showSettings = true }) { Text("Настройки") } }
            )
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Помощник по учёбе", style = MaterialTheme.typography.headlineSmall)
                Text("Добавь условие задания — ИИ объяснит решение по шагам.")
                Text("Предмет", style = MaterialTheme.typography.titleMedium)
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = subject, onValueChange = {}, readOnly = true,
                        label = { Text("Выбери предмет") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        subjects.forEach { item ->
                            DropdownMenuItem(text = { Text(item) }, onClick = { subject = item; expanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = question, onValueChange = { question = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp),
                    label = { Text("Условие задания") },
                    placeholder = { Text("Напиши или вставь сюда задание…") }
                )
                OutlinedButton(
                    onClick = { picker.launch(arrayOf("image/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text("Выбрать фото задания") }
                Button(
                    onClick = {
                        if (question.isBlank()) {
                            error = "Сначала добавь текст задания или фото."
                        } else if (endpoint.isBlank()) {
                            error = "Открой настройки и укажи HTTPS-адрес ИИ-сервиса."
                        } else {
                            busy = true
                            error = ""
                            answer = ""
                            scope.launch {
                                try {
                                    answer = askAssistant(endpoint.trim(), model.trim(), apiKey, subject, question)
                                } catch (e: Exception) {
                                    error = e.message ?: "Не удалось получить ответ. Проверь подключение и настройки."
                                } finally { busy = false }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text(if (busy) "Обрабатываю…" else "Объяснить решение") }

                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                if (answer.isNotBlank()) {
                    HorizontalDivider()
                    Text("Разбор задания", style = MaterialTheme.typography.titleLarge)
                    Text(answer)
                }
                Text(
                    "Фото обрабатывается на устройстве. Текст задания отправляется только на указанный тобой ИИ-сервис.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Подключение ИИ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Нужен совместимый с OpenAI Chat Completions HTTPS-сервис. Не вводи ключ, которому не доверяешь.")
                    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("HTTPS endpoint") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Название модели") }, singleLine = true)
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API-ключ (не сохраняется)") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Готово") } },
            dismissButton = { TextButton(onClick = { apiKey = ""; showSettings = false }) { Text("Очистить ключ") } }
        )
    }
}

private suspend fun askAssistant(
    endpoint: String,
    model: String,
    apiKey: String,
    subject: String,
    question: String
): String = withContext(Dispatchers.IO) {
    require(endpoint.startsWith("https://", ignoreCase = true)) { "Разрешены только HTTPS-адреса." }
    require(model.isNotBlank()) { "Укажи название модели в настройках." }
    val client = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
    val messages = JSONArray()
        .put(JSONObject().put("role", "system").put("content",
            "Ты — доброжелательный учебный помощник. Предмет: $subject. Объясняй на русском языке простыми словами, " +
            "показывай ход решения по шагам, проверяй вычисления и в конце дай краткий ответ. " +
            "Если условия недостаточно, укажи, что нужно уточнить. Не выдумывай данные."))
        .put(JSONObject().put("role", "user").put("content", question))
    val payload = JSONObject().put("model", model).put("messages", messages).put("temperature", 0.2)
    val builder = Request.Builder()
        .url(endpoint)
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
    if (apiKey.isNotBlank()) builder.header("Authorization", "Bearer $apiKey")
    val response = client.newCall(builder.build()).execute()
    response.use {
        val body = it.body?.string().orEmpty()
        if (!it.isSuccessful) throw IllegalStateException("Сервис вернул ошибку HTTP ${it.code}. Проверь endpoint, модель и ключ.")
        val json = JSONObject(body)
        json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }
}

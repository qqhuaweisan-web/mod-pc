package com.aithomework.app

import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private val ChatBlack = Color(0xFF080808)
private val Panel = Color(0xFF202020)
private val PanelSoft = Color(0xFF171717)
private val ChatWhite = Color(0xFFF5F5F5)
private val Muted = Color(0xFFAAAAAA)
private val Accent = Color(0xFF19C37D)

class MainActivity : ComponentActivity() {
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        window.decorView.systemUiVisibility = 0
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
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
    var showSubjects by remember { mutableStateOf(false) }
    var hasStarted by remember { mutableStateOf(false) }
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

    val submit: () -> Unit = {
        if (question.isBlank()) {
            error = "Сначала добавь текст задания или фото."
        } else if (endpoint.isBlank()) {
            error = "Открой настройки и укажи HTTPS-адрес ИИ-сервиса."
        } else {
            hasStarted = true
            busy = true
            error = ""
            answer = ""
            scope.launch {
                try {
                    answer = askAssistant(endpoint.trim(), model.trim(), apiKey, subject, question)
                } catch (e: Exception) {
                    error = e.message ?: "Не удалось получить ответ. Проверь подключение и настройки."
                } finally {
                    busy = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color.Black,
            background = ChatBlack,
            onBackground = ChatWhite,
            surface = Panel,
            onSurface = ChatWhite,
            surfaceVariant = PanelSoft,
            onSurfaceVariant = Muted,
            error = Color(0xFFFF6B6B)
        )
    ) {
        Scaffold(
            containerColor = ChatBlack,
            topBar = {
                Row(
                    Modifier.fillMaxWidth().background(ChatBlack).padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(38.dp).background(Panel, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("✦", color = Accent, fontSize = 22.sp) }
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text("AI Homework", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ChatWhite)
                            Text("Учебный помощник", fontSize = 12.sp, color = Muted)
                        }
                    }
                    TextButton(onClick = { showSettings = true }) {
                        Text("⋮", fontSize = 26.sp, color = ChatWhite)
                    }
                }
            },
            bottomBar = {
                Surface(color = ChatBlack, tonalElevation = 0.dp) {
                    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp)) {
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Panel, RoundedCornerShape(28.dp))
                                .padding(horizontal = 7.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            TextButton(
                                onClick = { picker.launch(arrayOf("image/*")) },
                                enabled = !busy,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) { Text("＋", fontSize = 27.sp, color = ChatWhite) }
                            TextField(
                                value = question,
                                onValueChange = { question = it },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                                placeholder = { Text("Спроси что-нибудь…", color = Muted, fontSize = 15.sp) },
                                maxLines = 5,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    cursorColor = Accent
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Button(
                                onClick = submit,
                                enabled = !busy,
                                modifier = Modifier.size(46.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black)
                            ) { Text(if (busy) "…" else "↑", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                        }
                        Text(
                            "Фото распознаётся на устройстве · Проверяй ответы ИИ",
                            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                            color = Muted,
                            fontSize = 10.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Предмет:", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Box {
                        Surface(
                            onClick = { showSubjects = true },
                            color = Panel,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("$subject  ▾", Modifier.padding(horizontal = 13.dp, vertical = 8.dp), color = ChatWhite, fontSize = 13.sp)
                        }
                        DropdownMenu(expanded = showSubjects, onDismissRequest = { showSubjects = false }) {
                            subjects.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item) },
                                    onClick = { subject = item; showSubjects = false }
                                )
                            }
                        }
                    }
                }

                if (!hasStarted && answer.isBlank()) {
                    Spacer(Modifier.height(34.dp))
                    Box(
                        Modifier.size(54.dp).background(Panel, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text("✦", color = Accent, fontSize = 30.sp) }
                    Text("Чем займёмся?", fontSize = 29.sp, fontWeight = FontWeight.Bold, color = ChatWhite)
                    Text(
                        "Пришли фото или напиши задание — помогу разобраться и объясню решение по шагам.",
                        color = Muted,
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Suggestion("Решить задачу по математике") { question = "Помоги решить задачу по математике и объясни каждый шаг." }
                        Suggestion("Объяснить сложную тему") { question = "Объясни мне сложную тему простыми словами." }
                        Suggestion("Проверить моё решение") { question = "Проверь моё решение и объясни, где могут быть ошибки." }
                    }
                }

                if (question.isNotBlank() && hasStarted) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Surface(color = Panel, shape = RoundedCornerShape(22.dp)) {
                            Text(question, Modifier.widthIn(max = 310.dp).padding(15.dp), color = ChatWhite, fontSize = 15.sp, lineHeight = 22.sp)
                        }
                    }
                }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Accent, strokeWidth = 2.dp)
                        Text("Думаю над заданием…", color = Muted, fontSize = 14.sp)
                    }
                }
                if (error.isNotBlank()) {
                    Surface(color = Color(0xFF351D1D), shape = RoundedCornerShape(16.dp)) {
                        Text(error, Modifier.fillMaxWidth().padding(14.dp), color = Color(0xFFFFB4AB), fontSize = 14.sp)
                    }
                }
                if (answer.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) {
                            Text("✦", color = Accent, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(9.dp))
                        Text("AI Homework", color = ChatWhite, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    Text(answer, color = ChatWhite, fontSize = 15.sp, lineHeight = 24.sp)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = Panel,
            titleContentColor = ChatWhite,
            textContentColor = Muted,
            title = { Text("Настройки ИИ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Для ответов ИИ нужен совместимый HTTPS-сервис. Не вводи ключ, которому не доверяешь.", fontSize = 13.sp)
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

@Composable
private fun Suggestion(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = PanelSoft,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = ChatWhite, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text("↗", color = Muted, fontSize = 18.sp)
        }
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
    val client = OkHttpClient.Builder().callTimeout(90, TimeUnit.SECONDS).build()
    val messages = JSONArray()
        .put(JSONObject().put("role", "system").put("content",
            "Ты — доброжелательный учебный помощник. Предмет: $subject. Объясняй на русском языке простыми словами, " +
                "показывай ход решения по шагам, проверяй вычисления и в конце дай краткий ответ. " +
                "Если условия недостаточно, укажи, что нужно уточнить. Не выдумывай данные."))
        .put(JSONObject().put("role", "user").put("content", question))
    val payload = JSONObject().put("model", model).put("messages", messages).put("temperature", 0.2)
    val builder = Request.Builder().url(endpoint)
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
    if (apiKey.isNotBlank()) builder.header("Authorization", "Bearer $apiKey")
    val response = client.newCall(builder.build()).execute()
    response.use {
        val body = it.body?.string().orEmpty()
        if (!it.isSuccessful) throw IllegalStateException("Сервис вернул ошибку HTTP ${it.code}. Проверь endpoint, модель и ключ.")
        JSONObject(body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }
}

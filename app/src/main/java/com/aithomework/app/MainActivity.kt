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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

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
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Математика") }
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

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF4057D6),
        secondary = Color(0xFF7654D8),
        background = Color(0xFFFFFAFF)
    )) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text("AI Homework") },
                actions = { Text("ОФЛАЙН", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 16.dp)) }
            )
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Твой помощник по учёбе", style = MaterialTheme.typography.headlineSmall)
                Text("Работает без API-ключей и отправки заданий в интернет.")
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = subject, onValueChange = {}, readOnly = true,
                        label = { Text("Предмет") },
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
                    placeholder = { Text("Напиши пример, уравнение или вставь условие…") }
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
                        } else {
                            error = ""
                            answer = OfflineSolver.solve(question, subject)
                            if (answer.isBlank()) error = "Не удалось распознать поддерживаемый тип задания. Сейчас офлайн-режим умеет решать арифметические выражения и простые вычисления."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) { Text("Решить офлайн") }

                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                if (answer.isNotBlank()) {
                    HorizontalDivider()
                    Text("Объяснение решения", style = MaterialTheme.typography.titleLarge)
                    Text(answer)
                }
                Text(
                    "Распознавание фото выполняется на устройстве. Текст задания никуда не отправляется. Офлайн-решатель поддерживает арифметику; другие типы заданий будут добавляться постепенно.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private object OfflineSolver {
    fun solve(raw: String, subject: String): String {
        val candidate = raw.trim()
            .replace(',', '.')
            .replace('×', '*')
            .replace('·', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace(Regex("(?i)ответ\\s*[:：]?"), "")
            .trim()
        val expression = Regex("^[\\d\\s()+*/.\\-]+$")
        val line = candidate.lines().firstOrNull { expression.matches(it.trim()) && it.any(Char::isDigit) }?.trim()
            ?: candidate.takeIf { expression.matches(it) && it.any(Char::isDigit) }
            ?: return ""
        return try {
            val parser = ArithmeticParser(line)
            val result = parser.parse()
            if (!result.isFinite()) return ""
            val formatted = if (result % 1.0 == 0.0) result.toLong().toString() else "%.6f".format(java.util.Locale.US, result).trimEnd('0').trimEnd('.')
            "Предмет: $subject\n\n1. Исходное выражение: $line\n2. Выполняем действия по правилам приоритета: сначала скобки, затем умножение и деление, после этого сложение и вычитание.\n3. Получаем результат: $formatted\n\nОтвет: $formatted"
        } catch (_: Exception) {
            ""
        }
    }
}

private class ArithmeticParser(private val input: String) {
    private var pos = 0

    fun parse(): Double {
        val value = expression()
        skipSpaces()
        require(pos == input.length) { "Unexpected input" }
        return value
    }

    private fun expression(): Double {
        var value = term()
        while (true) {
            skipSpaces()
            value = when {
                take('+') -> value + term()
                take('-') -> value - term()
                else -> return value
            }
        }
    }

    private fun term(): Double {
        var value = factor()
        while (true) {
            skipSpaces()
            value = when {
                take('*') -> value * factor()
                take('/') -> value / factor()
                else -> return value
            }
        }
    }

    private fun factor(): Double {
        skipSpaces()
        if (take('+')) return factor()
        if (take('-')) return -factor()
        if (take('(')) {
            val value = expression()
            skipSpaces()
            require(take(')')) { "Missing closing bracket" }
            return value
        }
        val start = pos
        while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
        require(pos > start) { "Number expected" }
        return input.substring(start, pos).toDouble()
    }

    private fun take(char: Char): Boolean {
        if (pos < input.length && input[pos] == char) {
            pos++
            return true
        }
        return false
    }

    private fun skipSpaces() {
        while (pos < input.length && input[pos].isWhitespace()) pos++
    }
}

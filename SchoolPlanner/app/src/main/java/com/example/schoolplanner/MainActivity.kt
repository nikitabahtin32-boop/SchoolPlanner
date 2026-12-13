package com.example.schoolplanner

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF101114)
private val Panel = Color(0xFF1B1D23)
private val Accent = Color(0xFFA78BFA)
private val Muted = Color(0xFF9295A1)

 data class Homework(val id: Long, val subject: String, val task: String, val due: String, val done: Boolean, val photo: String)
 data class Grade(val id: Long, val subject: String, val value: Int, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SchoolApp() }
    }
}

@Composable
fun SchoolApp() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var homework by remember { mutableStateOf(loadHomework(context)) }
    var grades by remember { mutableStateOf(loadGrades(context)) }
    fun save() { saveData(context, homework, grades) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = Panel)) {
        Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(18.dp))
            Text("ШКОЛЬНИК", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text(if (tab == 0) "Сегодня" else if (tab == 1) "Расписание" else "Дневник", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Сегодня", "Неделя", "Дневник").forEachIndexed { index, label ->
                    Box(Modifier.weight(1f).background(if (tab == index) Accent.copy(alpha = .2f) else Color.Transparent, RoundedCornerShape(12.dp)).clickable { tab = index }.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = if (tab == index) Accent else Muted, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            when (tab) {
                0 -> TodayScreen()
                1 -> WeekScreen()
                else -> DiaryScreen(homework, grades, { homework = it; save() }, { grades = it; save() })
            }
        }
    }
}

@Composable
fun TodayScreen() {
    val day = SimpleDateFormat("EEEE, d MMMM", Locale("ru")).format(Date()).replaceFirstChar { it.uppercase() }
    Column(Modifier.fillMaxWidth()) {
        Text(day, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(14.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp)) {
                Text("Расписание на сегодня", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Добавь предметы и точное время звонков в настройках проекта — пока расписание не заполнено.", color = Muted, lineHeight = 21.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, null, tint = Accent)
                Spacer(Modifier.width(12.dp))
                Column { Text("Таймер урока", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Появится после настройки расписания", color = Muted, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun WeekScreen() {
    val days = listOf("Понедельник" to 7, "Вторник" to 6, "Среда" to 7, "Четверг" to 7, "Пятница" to 6, "Суббота" to 5)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        items(days) { (day, count) ->
            Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(15.dp)).padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(day, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("$count уроков", color = Accent)
            }
        }
        item { Text("Предметы и время занятий можно будет заполнить после получения фото расписания.", color = Muted, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
fun DiaryScreen(homework: List<Homework>, grades: List<Grade>, onHomework: (List<Homework>) -> Unit, onGrades: (List<Grade>) -> Unit) {
    var section by remember { mutableIntStateOf(0) }
    var showAddHomework by remember { mutableStateOf(false) }
    var showAddGrade by remember { mutableStateOf(false) }
    val average = if (grades.isEmpty()) "—" else String.format(Locale.US, "%.2f", grades.map { it.value }.average())
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Заданий", homework.count { !it.done }.toString(), Modifier.weight(1f))
            StatCard("Средний балл", average, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = section == 0, onClick = { section = 0 }, label = { Text("Домашка") })
            FilterChip(selected = section == 1, onClick = { section = 1 }, label = { Text("Оценки") })
            Spacer(Modifier.weight(1f))
            FilledIconButton(onClick = { if (section == 0) showAddHomework = true else showAddGrade = true }) { Icon(Icons.Default.Add, "Добавить") }
        }
        if (section == 0) {
            if (homework.isEmpty()) EmptyState("Пока заданий нет", "Нажми +, чтобы записать домашнюю работу")
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(homework, key = { it.id }) { item ->
                    HomeworkCard(item, onToggle = { onHomework(homework.map { if (it.id == item.id) it.copy(done = !it.done) else it }) }, onDelete = { onHomework(homework.filterNot { it.id == item.id }) })
                }
            }
        } else {
            if (grades.isEmpty()) EmptyState("Оценок пока нет", "Добавляй оценки — средний балл посчитается автоматически")
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(grades, key = { it.id }) { grade ->
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(grade.subject, color = Color.White, fontWeight = FontWeight.SemiBold); Text(grade.date, color = Muted, fontSize = 12.sp) }
                        Text(grade.value.toString(), color = if (grade.value >= 4) Color(0xFF8EE0B0) else Color(0xFFFFB28B), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onGrades(grades.filterNot { it.id == grade.id }) }) { Icon(Icons.Default.Delete, null, tint = Muted) }
                    }
                }
            }
        }
    }
    if (showAddHomework) AddHomeworkDialog(onDismiss = { showAddHomework = false }) { subject, task, due, photo -> onHomework(homework + Homework(System.currentTimeMillis(), subject, task, due, false, photo)); showAddHomework = false }
    if (showAddGrade) AddGradeDialog(onDismiss = { showAddGrade = false }) { subject, value -> onGrades(grades + Grade(System.currentTimeMillis(), subject, value, SimpleDateFormat("d MMM", Locale("ru")).format(Date()))); showAddGrade = false }
}

@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(15.dp)) { Text(label, color = Muted, fontSize = 12.sp); Spacer(Modifier.height(5.dp)); Text(value, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
}

@Composable fun HomeworkCard(item: Homework, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(15.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = item.done, onCheckedChange = { onToggle() }, colors = CheckboxDefaults.colors(checkedColor = Accent))
        Column(Modifier.weight(1f)) {
            Text(item.subject, color = if (item.done) Muted else Color.White, fontWeight = FontWeight.SemiBold)
            Text(item.task, color = Muted, fontSize = 13.sp)
            Text("Сдать: ${item.due}" + if (item.photo.isNotBlank()) "  ·  📎 фото" else "", color = Accent, fontSize = 11.sp)
        }
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = Muted) }
    }
}

@Composable fun EmptyState(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = 55.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.MenuBook, null, tint = Accent, modifier = Modifier.size(42.dp)); Spacer(Modifier.height(12.dp)); Text(title, color = Color.White, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable fun AddHomeworkDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var subject by remember { mutableStateOf("") }; var task by remember { mutableStateOf("") }; var due by remember { mutableStateOf(SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date())) }; var photo by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> if (uri != null) { photo = uri.toString() } }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Новое задание") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
            OutlinedTextField(task, { task = it }, label = { Text("Что задали") }, minLines = 2)
            OutlinedTextField(due, { due = it }, label = { Text("Срок сдачи") }, singleLine = true)
            OutlinedButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text(if (photo.isBlank()) "Прикрепить фото" else "Фото прикреплено ✓") }
        }
    }, confirmButton = { TextButton(onClick = { if (subject.isNotBlank() && task.isNotBlank()) onSave(subject.trim(), task.trim(), due.trim(), photo) }, enabled = subject.isNotBlank() && task.isNotBlank()) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}

@Composable fun AddGradeDialog(onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var subject by remember { mutableStateOf("") }; var value by remember { mutableStateOf("5") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Новая оценка") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(subject, { subject = it }, label = { Text("Предмет") }, singleLine = true)
            OutlinedTextField(value, { value = it.filter(Char::isDigit).take(1) }, label = { Text("Оценка от 2 до 5") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { val n = value.toIntOrNull(); if (subject.isNotBlank() && n != null && n in 2..5) onSave(subject.trim(), n) }, enabled = subject.isNotBlank() && (value.toIntOrNull()?.let { it in 2..5 } == true)) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } })
}

private fun loadHomework(context: Context): List<Homework> = try {
    val arr = JSONArray(context.getSharedPreferences("school", 0).getString("homework", "[]"))
    (0 until arr.length()).map { val o = arr.getJSONObject(it); Homework(o.getLong("id"), o.getString("subject"), o.getString("task"), o.getString("due"), o.getBoolean("done"), o.optString("photo")) }
} catch (_: Exception) { emptyList() }
private fun loadGrades(context: Context): List<Grade> = try {
    val arr = JSONArray(context.getSharedPreferences("school", 0).getString("grades", "[]"))
    (0 until arr.length()).map { val o = arr.getJSONObject(it); Grade(o.getLong("id"), o.getString("subject"), o.getInt("value"), o.getString("date")) }
} catch (_: Exception) { emptyList() }
private fun saveData(context: Context, homework: List<Homework>, grades: List<Grade>) {
    val h = JSONArray(); homework.forEach { h.put(JSONObject().put("id", it.id).put("subject", it.subject).put("task", it.task).put("due", it.due).put("done", it.done).put("photo", it.photo)) }
    val g = JSONArray(); grades.forEach { g.put(JSONObject().put("id", it.id).put("subject", it.subject).put("value", it.value).put("date", it.date)) }
    context.getSharedPreferences("school", 0).edit().putString("homework", h.toString()).putString("grades", g.toString()).apply()
}

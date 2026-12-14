package ir.maharat.zendegi

import android.os.Bundle
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LessonSection(val heading: String, val body: String)
data class Lesson(
    val course: String,
    val number: Int,
    val title: String,
    val intro: String,
    val sections: List<LessonSection>,
    val activity: String,
    val questions: List<String>,
    val answers: List<String>
)

class MainActivity : ComponentActivity() {
    private fun readLessons(fileName: String, courseName: String): List<Lesson> {
        val raw = assets.open(fileName).bufferedReader().use { it.readText() }
        val array = JSONObject(raw).getJSONArray("lessons")
        return (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val sectionArray = item.getJSONArray("sections")
            val sections = (0 until sectionArray.length()).map { j ->
                val pair = sectionArray.getJSONArray(j)
                LessonSection(pair.getString(0), pair.getString(1))
            }
            val q = item.getJSONArray("questions")
            val a = item.getJSONArray("answers")
            Lesson(
                courseName, item.getInt("number"), item.getString("title"), item.getString("intro"),
                sections, item.getString("activity"),
                (0 until q.length()).map { q.getString(it) },
                (0 until a.length()).map { a.getString(it) }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val courseLessons = readLessons("lessons.json", "مهارت‌های زندگی امروز") +
            readLessons("health-lessons.json", "سلامت جسم و روح، حجاب و موسیقی")
        setContent { AppScreen(courseLessons) }
    }
}

@Composable
fun AppScreen(lessons: List<Lesson>) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Lesson?>(null) }
    var dark by remember { mutableStateOf(false) }
    var selectedCourse by remember { mutableStateOf("مهارت‌های زندگی امروز") }
    val courseNames = lessons.map { it.course }.distinct()
    val visibleLessons = lessons.filter { it.course == selectedCourse }
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            if (selected == null) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(selectedCourse, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text("آموزش کاربردی برای زندگی آگاهانه")
                        }
                        Switch(checked = dark, onCheckedChange = { dark = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        courseNames.forEach { name ->
                            FilterChip(selected = selectedCourse == name, onClick = { selectedCourse = name; selected = null; query = "" }, label = { Text(name, maxLines = 1) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("جست‌وجوی درس") },
                        leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true
                    )
                    Text("تعداد درس‌ها: ${visibleLessons.size}", Modifier.padding(top = 14.dp), fontWeight = FontWeight.Bold)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                        items(visibleLessons.filter { it.title.contains(query, true) || it.number.toString().contains(query) }) { item ->
                            Card(Modifier.fillMaxWidth().clickable { selected = item }) {
                                Column(Modifier.padding(15.dp)) {
                                    Text("درس " + item.number, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                    Text(item.intro, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            } else {
                val lesson = selected!!
                Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, "بازگشت") }
                        Text("بازگشت به فهرست")
                    }
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        item {
                            Text("درس " + lesson.number, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(lesson.title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Text(lesson.intro, fontSize = 17.sp, lineHeight = 28.sp)
                        }
                        items(lesson.sections) { section ->
                            Text(section.heading, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 5.dp))
                            Text(section.body, fontSize = 16.sp, lineHeight = 27.sp)
                        }
                        item {
                            Text("تمرین کاربردی", fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                            Text(lesson.activity, fontSize = 16.sp, lineHeight = 27.sp)
                            Text("پرسش‌های مرور", fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                        }
                        items(lesson.questions.indices.toList()) { index ->
                            Text((index + 1).toString() + ". " + lesson.questions[index], fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                            var showAnswer by remember(lesson.number, index) { mutableStateOf(false) }
                            TextButton(onClick = { showAnswer = !showAnswer }) { Text(if (showAnswer) "پنهان کردن پاسخ" else "نمایش پاسخ") }
                            if (showAnswer && index < lesson.answers.size) Text(lesson.answers[index], color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

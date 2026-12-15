package ir.maharat.zendegi

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

data class LessonSection(val heading: String, val body: String)
data class Lesson(
    val course: String, val number: Int, val title: String, val intro: String,
    val sections: List<LessonSection>, val activity: String,
    val questions: List<String>, val answers: List<String>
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
            Lesson(courseName, item.getInt("number"), item.getString("title"), item.getString("intro"),
                sections, item.getString("activity"),
                (0 until q.length()).map { q.getString(it) },
                (0 until a.length()).map { a.getString(it) })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lessons = readLessons("lessons.json", "مهارت‌های زندگی امروز") +
            readLessons("health-lessons.json", "سلامت جسم و روح")
        setContent { AppScreen(lessons) }
    }
}

private fun normalizeSearch(value: String): String =
    value.lowercase().replace('ي', 'ی').replace('ك', 'ک').replace('ۀ', 'ه').trim()

private fun Lesson.searchableText(): String = buildString {
    append(title).append(' ').append(intro).append(' ')
    sections.forEach { append(it.heading).append(' ').append(it.body).append(' ') }
    append(activity).append(' ')
    questions.forEach { append(it).append(' ') }
    answers.forEach { append(it).append(' ') }
}

private fun Lesson.matchesSearch(query: String): Boolean {
    val words = normalizeSearch(query).split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return true
    val content = normalizeSearch(searchableText())
    return words.all { content.contains(it) }
}

private fun highlighted(value: String, query: String, color: Color): AnnotatedString {
    val words = normalizeSearch(query).split(Regex("\\s+")).filter { it.length > 0 }.distinct()
    return buildAnnotatedString {
        append(value)
        if (words.isEmpty()) return@buildAnnotatedString
        val normalized = value.lowercase().replace('ي', 'ی').replace('ك', 'ک').replace('ۀ', 'ه')
        words.forEach { word ->
            var start = 0
            while (start < normalized.length) {
                val index = normalized.indexOf(word, start)
                if (index < 0) break
                addStyle(SpanStyle(background = color, fontWeight = FontWeight.Bold), index, index + word.length)
                start = index + word.length.coerceAtLeast(1)
            }
        }
    }
}

private fun topicGroup(number: Int): String = when (number) {
    in 1..16 -> "سلامت، اخلاق و خودمدیریتی"
    in 17..33 -> "ارتباطات و روابط اجتماعی"
    in 34..40 -> "سلامت و ایمنی"
    in 41..64 -> "یادگیری، کار و زندگی روزمره"
    in 65..84 -> "سلامت و تندرستی"
    in 85..127 -> "دانش و مهارت‌های یادگیری"
    in 128..165 -> "طبیعت، محیط‌زیست و میراث"
    in 166..180 -> "اقتصاد و مهارت‌های شغلی"
    else -> "حقوق، جامعه و آینده"
}

@Composable
fun AppScreen(lessons: List<Lesson>) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Lesson?>(null) }
    var selectedCourse by remember { mutableStateOf<String?>(null) }
    var selectedTopic by remember { mutableStateOf("همه موضوعات") }
    var dark by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showAds by remember { mutableStateOf(false) }
    var showPlans by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("maharat_progress", Context.MODE_PRIVATE) }
    var completed by remember {
        mutableStateOf(prefs.getStringSet("completed_lessons", emptySet())?.toSet() ?: emptySet())
    }
    val healthLessons = lessons.filter { it.course == "سلامت جسم و روح" }
    val lifeLessons = lessons.filter { it.course == "مهارت‌های زندگی امروز" }
    val selectedLessons = when (selectedCourse) {
        "سلامت جسم و روح" -> healthLessons
        "مهارت‌های زندگی امروز" -> lifeLessons
        else -> lessons
    }
    val topics = if (selectedCourse == "مهارت‌های زندگی امروز")
        listOf("همه موضوعات") + lifeLessons.map { topicGroup(it.number) }.distinct()
        else listOf("همه موضوعات")
    val filtered = selectedLessons.filter { lesson ->
        (selectedTopic == "همه موضوعات" || topicGroup(lesson.number) == selectedTopic) &&
            lesson.matchesSearch(query)
    }
    val xp = completed.size * 10
    val scheme = if (dark) darkColorScheme(
        primary = Color(0xFF80CBC4), secondary = Color(0xFFFFD180),
        background = Color(0xFF101820), surface = Color(0xFF1B2732),
        onSurface = Color(0xFFEAF2F5), onBackground = Color(0xFFEAF2F5)
    ) else lightColorScheme(
        primary = Color(0xFF176B67), secondary = Color(0xFFB36B25),
        background = Color(0xFFF3F7F6), surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1D3033), onBackground = Color(0xFF1D3033)
    )

    MaterialTheme(colorScheme = scheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (selected != null) {
                LessonPage(selected!!, query, completed.contains("${selected!!.course}:${selected!!.number}"),
                    onBack = { selected = null },
                    onComplete = {
                        val key = "${selected!!.course}:${selected!!.number}"
                        val next = completed + key
                        completed = next
                        prefs.edit().putStringSet("completed_lessons", next).apply()
                    })
            } else if (showAbout) {
                AboutPage(onBack = { showAbout = false })
            } else if (showAds) {
                AdvertisementPage(onBack = { showAds = false })
            } else if (showPlans) {
                SubscriptionPage(onBack = { showPlans = false })
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("مهارت‌های زندگی امروز", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary)
                                Text("یاد بگیر، تمرین کن، پیشرفتت را ببین", fontSize = 14.sp)
                                Text("۲۰ درس رایگان در هر دوره؛ دسترسی کامل با اشتراک", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(onClick = { dark = !dark }) {
                                Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, "تغییر تم")
                            }
                            IconButton(onClick = { showAbout = true }) {
                                Icon(Icons.Default.Info, "شناسنامه برنامه")
                            }
                        }
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.file_00000000f9f481f4b674b24548e91297),
                                contentDescription = "تصویر معرفی برنامه مهارت‌های زندگی امروز",
                                modifier = Modifier.fillMaxWidth().height(205.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    item {
                        OutlinedButton(onClick = { showPlans = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Star, null); Spacer(Modifier.width(8.dp)); Text("مشاهده اشتراک‌ها و قیمت‌ها")
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(
                            containerColor = if (dark) Color(0xFF24464A) else Color(0xFFDCEFEB)
                        )) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.EmojiEvents, null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مسیر پیشرفت تو", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Spacer(Modifier.weight(1f))
                                    Text("$xp امتیاز", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("درس‌های تکمیل‌شده: ${completed.size}", fontSize = 14.sp)
                                LinearProgressIndicator(
                                    progress = { (completed.size.toFloat() / lessons.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    when {
                                        completed.size >= 50 -> "نشان‌آورِ دانایی؛ عالی پیش می‌روی!"
                                        completed.size >= 20 -> "یادگیرنده پرتلاش؛ ادامه بده!"
                                        completed.size >= 5 -> "شروع خوبی داری؛ هر درس یک قدم جلوتر!"
                                        else -> "با تکمیل هر درس ۱۰ امتیاز بگیر."
                                    }, fontSize = 13.sp
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = query, onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("جست‌وجو در همه متن درس‌ها...") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            trailingIcon = if (query.isNotEmpty()) ({ IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "پاک کردن") } }) else null,
                            singleLine = true, shape = RoundedCornerShape(18.dp)
                        )
                    }
                    if (selectedCourse == null) {
                        item { Text("دوره‌های آموزشی", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        item {
                            CourseCard("سلامت جسم و روح", "۲۰ درس رایگان؛ سایر درس‌ها با اشتراک",
                                healthLessons.size, Icons.Default.Favorite, Color(0xFF287C78)) {
                                selectedCourse = "سلامت جسم و روح"; selectedTopic = "همه موضوعات"
                            }
                        }
                        item {
                            CourseCard("مهارت‌های زندگی امروز", "۲۰ درس رایگان؛ سایر درس‌ها با اشتراک",
                                lifeLessons.size, Icons.Default.School, Color(0xFF4968A8)) {
                                selectedCourse = "مهارت‌های زندگی امروز"; selectedTopic = "همه موضوعات"
                            }
                        }

                        item {
                            Text("اطلاعات و ارتباط با ما", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { showAbout = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.MenuBook, null); Spacer(Modifier.width(6.dp)); Text("شناسنامه برنامه")
                                }
                                Button(onClick = { showAds = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Campaign, null); Spacer(Modifier.width(6.dp)); Text("تبلیغات")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val updateIntent = Intent(Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/javademorady1354-coder/Maharat/releases"))
                                    context.startActivity(updateIntent)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.SystemUpdate, null)
                                Spacer(Modifier.width(8.dp))
                                Text("بررسی و دریافت بروزرسانی")
                            }
                        }
                        item {
                            Card(Modifier.fillMaxWidth().clickable { showAds = true }, shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F3E8))) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lightbulb, null, tint = Color(0xFF24764A), modifier = Modifier.size(42.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("هر روز یک مهارت تازه؛ هر روز یک قدم پیشرفت!", color = Color(0xFF174D35), fontWeight = FontWeight.ExtraBold)
                                        Text("برای دیدن پیام تبلیغاتی و راه‌های ارتباطی، اینجا را لمس کنید.", color = Color(0xFF285A43), fontSize = 12.sp)
                                    }
                                    Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF24764A))
                                }
                            }
                        }
                        if (query.isNotBlank()) {
                            item { Text("نتایج جست‌وجو در همه دوره‌ها: ${lessons.count { it.matchesSearch(query) }}", fontWeight = FontWeight.Bold) }
                            items(lessons.filter { it.matchesSearch(query) }) { lesson ->
                                val locked = lesson.number > 20
                                LessonCard(lesson, query, completed.contains("${lesson.course}:${lesson.number}"), locked) {
                                    if (locked) showPlans = true else selected = lesson
                                }
                            }
                        }
                    } else {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { selectedCourse = null; selectedTopic = "همه موضوعات" }) {
                                    Icon(Icons.Default.ArrowBack, "بازگشت به دوره‌ها")
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(selectedCourse!!, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                    Text("تعداد درس‌ها: ${selectedLessons.size}", fontSize = 13.sp)
                                }
                                Text("${selectedLessons.count { completed.contains("${it.course}:${it.number}") }} تکمیل", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (selectedCourse == "مهارت‌های زندگی امروز") {
                            item {
                                Text("دسته‌بندی موضوعی", fontWeight = FontWeight.Bold)
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    items(topics) { topic ->
                                        FilterChip(selected = selectedTopic == topic, onClick = { selectedTopic = topic },
                                            label = { Text(topic, maxLines = 1) })
                                    }
                                }
                            }
                        }
                        item { Text("درس‌های این بخش: ${filtered.size}", fontWeight = FontWeight.Bold) }
                        items(filtered) { lesson ->
                            val locked = lesson.number > 20
                            LessonCard(lesson, query, completed.contains("${lesson.course}:${lesson.number}"), locked) {
                                if (locked) showPlans = true else selected = lesson
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseCard(title: String, subtitle: String, count: Int,
                       icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).background(tint.copy(alpha = .14f), RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(29.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .72f))
                Text("$count درس", color = tint, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
            }
            Icon(Icons.Default.ChevronRight, null, tint = tint)
        }
    }
}

@Composable
private fun LessonCard(lesson: Lesson, query: String, done: Boolean, locked: Boolean = false, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("درس ${lesson.number}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (locked) Icon(Icons.Default.Lock, "نیازمند اشتراک", tint = MaterialTheme.colorScheme.secondary)
                else if (done) Icon(Icons.Default.CheckCircle, "تکمیل شده", tint = Color(0xFF2E9D65))
                else Text(lesson.course, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f))
            }
            Text(highlighted(lesson.title, query, Color(0xFFFFE082)), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(highlighted(lesson.intro, query, Color(0xFFFFE082)), maxLines = 2, fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = .8f))
        }
    }
}

@Composable
private fun LessonPage(lesson: Lesson, query: String, done: Boolean, onBack: () -> Unit, onComplete: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
            Text("بازگشت به فهرست", modifier = Modifier.weight(1f))
            if (done) Icon(Icons.Default.CheckCircle, "تکمیل شده", tint = Color(0xFF2E9D65))
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
            item {
                Text("درس ${lesson.number} • ${lesson.course}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(highlighted(lesson.title, query, Color(0xFFFFE082)), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(top = 7.dp, bottom = 12.dp))
                Text(highlighted(lesson.intro, query, Color(0xFFFFE082)), fontSize = 17.sp, lineHeight = 29.sp)
            }
            items(lesson.sections) { section ->
                Text(highlighted(section.heading, query, Color(0xFFFFE082)), fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                Text(highlighted(section.body, query, Color(0xFFFFE082)), fontSize = 16.sp, lineHeight = 28.sp)
            }
            item {
                Text("تمرین کاربردی", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                Text(highlighted(lesson.activity, query, Color(0xFFFFE082)), fontSize = 16.sp, lineHeight = 28.sp)
                Text("پرسش‌های مرور", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
            }
            items(lesson.questions.indices.toList()) { index ->
                Text(highlighted("${index + 1}. ${lesson.questions[index]}", query, Color(0xFFFFE082)),
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                var showAnswer by remember(lesson.course, lesson.number, index) { mutableStateOf(false) }
                TextButton(onClick = { showAnswer = !showAnswer }) {
                    Text(if (showAnswer) "پنهان کردن پاسخ" else "نمایش پاسخ")
                }
                if (showAnswer && index < lesson.answers.size) {
                    Text(highlighted(lesson.answers[index], query, Color(0xFFFFE082)),
                        color = MaterialTheme.colorScheme.secondary, lineHeight = 26.sp)
                }
            }
        }
        Button(onClick = onComplete, enabled = !done, modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Default.EmojiEvents, null)
            Spacer(Modifier.width(8.dp))
            Text(if (done) "این درس تکمیل شده است" else "تکمیل درس و دریافت ۱۰ امتیاز")
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
            Text("شناسنامه برنامه", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Card(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Default.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                Text("مهارت‌های زندگی امروز", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                Divider()
                InfoLine("تاریخ تولید", "۲۴ آذر ۱۴۰۵")
                InfoLine("تولیدکننده", "جواد مرادی طیولا")
                InfoLine("نوع برنامه", "آموزشی و مهارت‌محور")
                InfoLine("محتوا", "آفلاین؛ بدون نیاز به اینترنت")
            }
        }
    }
}


@Composable
private fun AdvertisementPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
            Text("تبلیغات و ارتباط با ما", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Card(shape = RoundedCornerShape(20.dp)) {
            Image(painter = painterResource(id = R.drawable.speed_reading_poster),
                contentDescription = "پوستر تبلیغاتی کلاس تندخوانی",
                modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
        }
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF123D65))) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(150.dp).background(
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF2E86C1), Color(0xFF123D65), Color(0xFF1D665C))
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Psychology, null, tint = Color(0xFFFFD66B), modifier = Modifier.size(72.dp))
                        Text("یادگیری، رشد، زندگی بهتر", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                }
                Text("یک گام به‌سوی زندگی آگاهانه‌تر!", color = Color(0xFFFFD66B), fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("با آموزش‌های کاربردی مهارت‌های فردی و اجتماعی، سلامت جسم و روح و دانستنی‌های زندگی، هر روز توانمندتر شوید. یادگیری را به عادت روزانه تبدیل کنید؛ برای انتخاب‌های بهتر، ارتباط‌های سالم‌تر و آینده‌ای روشن‌تر.", color = Color.White,
                    fontSize = 16.sp, lineHeight = 28.sp, textAlign = TextAlign.Center)
                Text("مهارت‌های زندگی امروز؛ همراه شما در مسیر آگاهی و پیشرفت", color = Color(0xFFFFE6A6),
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
        Card(shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تماس با ما", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("۰۹۳۵۴۱۷۴۹۳۷", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("جواد مرادی", fontSize = 14.sp)
                    }
                }
                Divider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Send, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("ایتا و بله", fontWeight = FontWeight.Bold)
                        Text("@Yafatematozzahraashfaeelana", fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(value, fontSize = 17.sp)
    }
}


@Composable
private fun SubscriptionPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "بازگشت") }
            Text("اشتراک و دسترسی کامل", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Text("با اشتراک ویژه، همه درس‌های دو دوره و محتوای تازه آینده در دسترس قرار می‌گیرند.", fontSize = 15.sp, lineHeight = 25.sp)
        PlanCard("یک‌ماهه", "۵۹٬۰۰۰ تومان", "برای شروع")
        PlanCard("سه‌ماهه", "۱۵۹٬۰۰۰ تومان", "ماهیانه ۵۳٬۰۰۰ تومان")
        PlanCard("شش‌ماهه", "۲۷۹٬۰۰۰ تومان", "ماهیانه ۴۶٬۵۰۰ تومان")
        PlanCard("یک‌ساله", "۴۹۹٬۰۰۰ تومان", "ماهیانه حدود ۴۱٬۵۰۰ تومان")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("دسترسی رایگان", fontWeight = FontWeight.Bold)
                Text("۲۰ درس نخست هر دوره رایگان است. درس‌های بعدی با اشتراک قابل استفاده خواهند بود.")
            }
        }
        Text("خرید اینترنتی هنوز در این نسخه فعال نیست. این صفحه فقط قیمت‌ها را نمایش می‌دهد و هیچ پرداخت یا فعال‌سازی اشتراکی انجام نمی‌دهد.", color = MaterialTheme.colorScheme.error, fontSize = 13.sp, lineHeight = 21.sp)
    }
}

@Composable
private fun PlanCard(title: String, price: String, note: String) {
    Card(shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("اشتراک $title", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
            }
            Text(price, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

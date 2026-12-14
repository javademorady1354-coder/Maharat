package ir.maharat.zendegi

import android.os.Bundle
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

data class Lesson(val number: Int, val title: String, val summary: String)
private val lessons = listOf(
 Lesson(166,"اقتصاد مقاومتی و تاب‌آوری اقتصادی","شناخت تاب‌آوری اقتصادی و مدیریت سنجیده منابع."),
 Lesson(167,"مالیات، خدمات عمومی و مسئولیت شهروندی","آشنایی با مالیات و نقش آن در تأمین خدمات عمومی."),
 Lesson(168,"کسب‌وکارهای کوچک و اقتصاد محلی","شناخت کسب‌وکارهای محلی و نقش آن‌ها در اشتغال."),
 Lesson(169,"تجارت داخلی و بین‌المللی و نقش آن در اقتصاد","آشنایی با مبادله کالا و خدمات."),
 Lesson(170,"کار گروهی، تعاونی‌ها و مشارکت اقتصادی","یادگیری همکاری و تصمیم‌گیری جمعی."),
 Lesson(171,"سواد بیمه و مدیریت خطرهای مالی","آشنایی با مفهوم بیمه و مدیریت خطر."),
 Lesson(172,"آشنایی با بازار سرمایه و سرمایه‌گذاری مسئولانه","شناخت مقدماتی ریسک و تصمیم‌گیری آگاهانه."),
 Lesson(173,"کار، تولید و ارزش‌آفرینی در جامعه","درک ارزش کار مفید و تولید."),
 Lesson(174,"بهره‌وری و استفاده درست از منابع","استفاده سنجیده از زمان و منابع."),
 Lesson(175,"فقر، نابرابری اقتصادی و عدالت اجتماعی","شناخت عوامل نابرابری و عدالت اجتماعی.")
)
class MainActivity : ComponentActivity() { override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AppScreen() } } }
@Composable fun AppScreen() {
 var query by remember { mutableStateOf("") }; var selected by remember { mutableStateOf<Lesson?>(null) }; var dark by remember { mutableStateOf(false) }
 MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
  Surface(Modifier.fillMaxSize()) {
   if (selected == null) Column(Modifier.fillMaxSize().padding(18.dp)) {
    Row(verticalAlignment=Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("مهارت‌های زندگی امروز",fontSize=25.sp,fontWeight=FontWeight.Bold); Text("آموزش کاربردی برای زندگی آگاهانه") }; Switch(dark,{dark=it}) }
    Spacer(Modifier.height(14.dp))
    OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("جست‌وجوی درس")},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true)
    Text("ادامه دوره؛ درس ۱۶۶ به بعد",Modifier.padding(top=14.dp),fontWeight=FontWeight.Bold)
    LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=10.dp)) { items(lessons.filter { it.title.contains(query,true) || it.number.toString().contains(query) }) { item -> Card(Modifier.fillMaxWidth().clickable { selected=item }) { Column(Modifier.padding(15.dp)) { Text("درس "+item.number,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold); Text(item.title,fontWeight=FontWeight.SemiBold,fontSize=17.sp); Text(item.summary) } } } }
   } else Column(Modifier.fillMaxSize().padding(20.dp)) {
    IconButton(onClick={selected=null}) { Icon(Icons.Default.ArrowBack,"بازگشت") }
    Text("درس "+selected!!.number,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
    Text(selected!!.title,fontSize=24.sp,fontWeight=FontWeight.Bold)
    Spacer(Modifier.height(16.dp)); Text(selected!!.summary,fontSize=18.sp,lineHeight=29.sp)
    Text("محتوای کامل آموزشی، مثال‌ها، تمرین‌ها و پرسش‌های مرور در مراحل بعدی افزوده می‌شوند.",Modifier.padding(top=18.dp))
   }
  }
 }
}

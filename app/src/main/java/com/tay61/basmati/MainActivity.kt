package com.tay61.basmati

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { BasmatiApp() } }
    }
}

data class Employee(val id: String, val code: String, val name: String)

class SupabaseApi {
    private val client = OkHttpClient()
    private val base = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val key = BuildConfig.SUPABASE_KEY
    var token: String? = null

    private fun call(path: String, method: String, body: String? = null, prefer: String? = null): String {
        val builder = Request.Builder().url(base + path)
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer " + (token ?: key))
        if (prefer != null) builder.addHeader("Prefer", prefer)
        val media = "application/json; charset=utf-8".toMediaType()
        when (method) {
            "POST" -> builder.post((body ?: "{}").toRequestBody(media))
            "PATCH" -> builder.patch((body ?: "{}").toRequestBody(media))
            "DELETE" -> builder.delete()
            else -> builder.get()
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("خطأ من الخادم (${response.code}): $text")
            return text
        }
    }

    fun signIn(email: String, password: String) {
        val json = JSONObject().put("email", email).put("password", password)
        val result = JSONObject(call("/auth/v1/token?grant_type=password", "POST", json.toString()))
        token = result.getString("access_token")
    }

    fun signUp(username: String, email: String, password: String) {
        val data = JSONObject().put("username", username).put("full_name", username)
        val json = JSONObject().put("email", email).put("password", password).put("data", data)
        call("/auth/v1/signup", "POST", json.toString())
    }

    fun employees(): List<Employee> {
        val arr = JSONArray(call("/rest/v1/employees?select=id,employee_code,full_name&order=created_at.desc", "GET"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Employee(o.getString("id"), o.getString("employee_code"), o.getString("full_name"))
        }
    }

    fun addEmployee(code: String, name: String) {
        val user = JSONObject(call("/auth/v1/user", "GET"))
        val json = JSONObject().put("employee_code", code).put("full_name", name)
            .put("user_id", user.getString("id"))
        call("/rest/v1/employees", "POST", json.toString(), "return=minimal")
    }
}

@Composable
fun BasmatiApp() {
    val api = remember { SupabaseApi() }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf("login") }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var employeeName by remember { mutableStateOf("") }
    var employees by remember { mutableStateOf<List<Employee>>(emptyList()) }
    var message by remember { mutableStateOf("أهلاً بك في بصمتي") }
    var busy by remember { mutableStateOf(false) }

    fun runTask(task: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try { withContext(Dispatchers.IO) { task() } }
            catch (e: Exception) { message = e.message ?: "حدث خطأ غير معروف" }
            finally { busy = false }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("بصمتي", style = MaterialTheme.typography.headlineLarge)
                Text("نظام إدارة حضور وانصراف الموظفين")
                if (screen == "login" || screen == "signup") {
                    if (screen == "signup") {
                        OutlinedTextField(username, { username = it }, label = { Text("اسم المستخدم") }, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(email, { email = it }, label = { Text("البريد الإلكتروني") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(password, { password = it }, label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    Button(enabled = !busy, onClick = {
                        if (email.isBlank() || password.isBlank() || (screen == "signup" && username.isBlank())) {
                            message = "يرجى إكمال جميع الحقول"
                        } else if (screen == "signup") {
                            runTask {
                                api.signUp(username.trim(), email.trim(), password)
                                message = "تم إرسال طلب إنشاء الحساب. تحقق من بريدك إذا كان تأكيد البريد مفعّلاً."
                                screen = "login"
                            }
                        } else {
                            runTask {
                                api.signIn(email.trim(), password)
                                employees = api.employees()
                                screen = "home"
                                message = "تم تسجيل الدخول"
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (busy) "يرجى الانتظار..." else if (screen == "signup") "إنشاء حساب" else "تسجيل الدخول")
                    }
                    TextButton(onClick = { screen = if (screen == "login") "signup" else "login" }) {
                        Text(if (screen == "login") "إنشاء حساب جديد" else "العودة لتسجيل الدخول")
                    }
                    Text("تسجيل الدخول بالبريد الإلكتروني حالياً. خيار اسم المستخدم يحتاج خدمة خادمية آمنة.")
                } else {
                    Text("إدارة الموظفين", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(code, { code = it }, label = { Text("الرقم الوظيفي") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(employeeName, { employeeName = it }, label = { Text("اسم الموظف") }, modifier = Modifier.fillMaxWidth())
                    Button(enabled = !busy, onClick = {
                        if (code.isBlank() || employeeName.isBlank()) message = "أدخل الرقم الوظيفي والاسم"
                        else runTask {
                            api.addEmployee(code.trim(), employeeName.trim())
                            employees = api.employees()
                            code = ""; employeeName = ""
                            message = "تمت إضافة الموظف"
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("إضافة موظف") }
                    OutlinedButton(enabled = !busy, onClick = {
                        runTask { employees = api.employees(); message = "تم تحديث القائمة" }
                    }, modifier = Modifier.fillMaxWidth()) { Text("تحديث الموظفين") }
                    LazyColumn { items(employees) { employee ->
                        ListItem(
                            headlineContent = { Text(employee.name) },
                            supportingContent = { Text("الرقم الوظيفي: ${employee.code}") }
                        )
                    } }
                    Text("قارئ Futronic FS80H: يحتاج دمج SDK الرسمي قبل تسجيل أو مطابقة البصمات.")
                    TextButton(onClick = { api.token = null; screen = "login" }) { Text("تسجيل الخروج") }
                }
                HorizontalDivider()
                Text(message, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

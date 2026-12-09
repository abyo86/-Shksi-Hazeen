package com.abyo86.shksihazeen

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 9, 13)
    private val red = Color.rgb(181, 9, 36)
    private val white = Color.rgb(245, 241, 242)
    private val client = OkHttpClient()
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private var accessToken: String? = null
    private var selectedVideo: Uri? = null
    private var adminPanel: LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        showHome()
        loadVideos()
    }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(24, 20, 24, 20)
        setBackgroundColor(bg)
    }

    private fun title(text: String, size: Float): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(white)
        gravity = Gravity.CENTER
        setPadding(0, 10, 0, 10)
    }

    private fun action(text: String, onTap: () -> Unit): Button = Button(this).apply {
        this.text = text
        setTextColor(white)
        setBackgroundColor(red)
        setOnClickListener { onTap() }
    }

    private fun field(hintText: String, password: Boolean = false): EditText = EditText(this).apply {
        hint = hintText
        setHintTextColor(Color.LTGRAY)
        setTextColor(white)
        textSize = 16f
        if (password) inputType = 129
    }

    private fun showHome() {
        val root = base()
        root.addView(title("شكسي حزين", 30f))
        root.addView(title("أهلاً وسهلاً بكم", 19f))
        root.addView(action("تحديث المكتبة") { loadVideos() })
        root.addView(action("تسجيل الدخول / إنشاء حساب") { toggleAdminPanel(root) })
        adminPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(adminPanel)
        status = title("جاري تحميل المكتبة...", 15f)
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun toggleAdminPanel(root: LinearLayout) {
        val panel = adminPanel ?: return
        if (panel.childCount > 0) {
            panel.removeAllViews()
            return
        }
        if (accessToken != null) {
            panel.addView(title("أنت مسجّل دخولك", 16f))
            panel.addView(action("اختيار فيديو ورفعه") { chooseVideo() })
            panel.addView(action("تسجيل الخروج") {
                accessToken = null
                selectedVideo = null
                panel.removeAllViews()
                status.text = "تم تسجيل الخروج"
            })
            return
        }
        val email = field("البريد الإلكتروني")
        email.inputType = 33
        val password = field("كلمة المرور", true)
        panel.addView(title("دخول أو إنشاء حساب", 18f))
        panel.addView(email)
        panel.addView(password)
        panel.addView(action("تسجيل الدخول") {
            signIn(email.text.toString().trim(), password.text.toString())
        })
        panel.addView(action("إنشاء حساب جديد") {
            signUp(email.text.toString().trim(), password.text.toString())
        })
    }

    private fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            status.text = "اكتب البريد وكلمة المرور"
            return
        }
        status.text = "جاري تسجيل الدخول..."
        worker.execute {
            try {
                val body = JSONObject().put("email", email).put("password", password)
                    .toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL}/auth/v1/token?grant_type=password")
                    .post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Content-Type", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) throw Exception("بيانات الدخول غير صحيحة")
                    val token = JSONObject(raw).optString("access_token")
                    if (token.isBlank()) throw Exception("تعذر الحصول على جلسة الحساب")
                    runOnUiThread {
                        accessToken = token
                        adminPanel?.removeAllViews()
                        adminPanel?.addView(title("تم تسجيل الدخول بنجاح", 16f))
                        adminPanel?.addView(action("اختيار فيديو ورفعه") { chooseVideo() })
                        adminPanel?.addView(action("تسجيل خروج المدير") {
                            accessToken = null
                            selectedVideo = null
                            adminPanel?.removeAllViews()
                            status.text = "تم تسجيل الخروج"
                        })
                        status.text = "تگدر هسه تنشر فيديو"
                        loadVideos()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل الدخول: ${e.message}" }
            }
        }
    }

    private fun signUp(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            status.text = "اكتب بريدك وكلمة مرور من 6 أحرف على الأقل"
            return
        }
        status.text = "جاري إنشاء الحساب..."
        worker.execute {
            try {
                val body = JSONObject().put("email", email).put("password", password)
                    .toString().toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL}/auth/v1/signup")
                    .post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Content-Type", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) throw Exception("تعذر إنشاء الحساب: تأكد من البريد أو جرّب بريد آخر")
                    val token = JSONObject(raw).optString("access_token")
                    if (token.isNotBlank()) {
                        runOnUiThread {
                            accessToken = token
                            adminPanel?.removeAllViews()
                            adminPanel?.addView(title("تم إنشاء الحساب وتسجيل الدخول", 16f))
                            adminPanel?.addView(action("اختيار فيديو ورفعه") { chooseVideo() })
                            adminPanel?.addView(action("تسجيل الخروج") {
                                accessToken = null
                                adminPanel?.removeAllViews()
                                list.removeAllViews()
                                status.text = "تم تسجيل الخروج"
                            })
                            loadVideos()
                        }
                    } else {
                        runOnUiThread { status.text = "تم إنشاء الحساب. افتح بريدك وأكّد الحساب، وبعدها سجّل دخولك." }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل إنشاء الحساب: ${e.message}" }
            }
        }
    }
    private fun chooseVideo() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
        }
        startActivityForResult(intent, 501)
    }

    @Deprecated("Deprecated by Android, kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 501 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            selectedVideo = uri
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            status.text = "تم اختيار الفيديو، جاري رفعه..."
            uploadVideo(uri)
        }
    }

    private fun uploadVideo(uri: Uri) {
        val token = accessToken
        if (token.isNullOrBlank()) {
            status.text = "سجّل دخولك أولاً"
            return
        }
        worker.execute {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw Exception("ما كدرنا نقرأ الفيديو")
                val original = (contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                } ?: "video.mp4")
                val safeName = original.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val objectName = "${System.currentTimeMillis()}_$safeName"
                val encoded = URLEncoder.encode(objectName, "UTF-8").replace("+", "%20")
                val mime = contentResolver.getType(uri) ?: "video/mp4"
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL}/storage/v1/object/posts/$encoded")
                    .post(bytes.toRequestBody(mime.toMediaType()))
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", mime)
                    .header("x-upsert", "false")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("فشل الرفع (HTTP ${response.code}). راجع صلاحيات التخزين في Supabase.")
                    runOnUiThread {
                        status.text = "تم نشر الفيديو بنجاح"
                        loadVideos()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل رفع الفيديو: ${e.message}" }
            }
        }
    }

    private fun loadVideos() {
        val token = accessToken
        if (token.isNullOrBlank()) {
            list.removeAllViews()
            status.text = "سجّل دخولك حتى تشوف الفيديوهات وتنزّلها وتنشر"
            return
        }
        status.text = "جاري تحميل المكتبة..."
        list.removeAllViews()
        worker.execute {
            try {
                val body = """{"prefix":"","limit":100,"offset":0,"sortBy":{"column":"created_at","order":"desc"}}"""
                    .toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL}/storage/v1/object/list/posts")
                    .post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("HTTP ${response.code}: تأكد من وجود bucket باسم posts وسياسة القراءة")
                    val data = JSONArray(response.body?.string() ?: "[]")
                    runOnUiThread {
                        list.removeAllViews()
                        var count = 0
                        for (i in 0 until data.length()) {
                            val item = data.getJSONObject(i)
                            val name = item.optString("name")
                            val mime = item.optJSONObject("metadata")?.optString("mimetype", "") ?: ""
                            if (name.isNotBlank() && (mime.startsWith("video/") || name.matches(Regex("(?i).*\\.(mp4|mov|m4v|webm)$")))) {
                                count++
                                val row = LinearLayout(this).apply {
                                    orientation = LinearLayout.VERTICAL
                                    setPadding(8, 10, 8, 10)
                                }
                                row.addView(title(name, 15f))
                                row.addView(action("تنزيل الفيديو") { downloadVideo(name) })
                                list.addView(row)
                            }
                        }
                        status.text = if (count == 0) "المكتبة فارغة حالياً" else "عدد الفيديوهات: $count"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "تعذر تحميل المكتبة: ${e.message}" }
            }
        }
    }

    private fun downloadVideo(name: String) {
        val token = accessToken
        if (token.isNullOrBlank()) {
            status.text = "سجّل دخولك أولاً"
            return
        }
        status.text = "جاري تجهيز رابط التنزيل..."
        worker.execute {
            try {
                val encoded = name.split("/").joinToString("/") {
                    URLEncoder.encode(it, "UTF-8").replace("+", "%20")
                }
                val body = """{"expiresIn":3600}""".toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url("${BuildConfig.SUPABASE_URL}/storage/v1/object/sign/posts/$encoded")
                    .post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("تعذر إنشاء رابط التنزيل (HTTP ${response.code})")
                    val signed = JSONObject(response.body?.string() ?: "{}").optString("signedURL")
                    if (signed.isBlank()) throw Exception("لم يصل رابط التنزيل")
                    val full = if (signed.startsWith("http")) signed else BuildConfig.SUPABASE_URL + signed
                    runOnUiThread { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full))) }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل التنزيل: ${e.message}" }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}

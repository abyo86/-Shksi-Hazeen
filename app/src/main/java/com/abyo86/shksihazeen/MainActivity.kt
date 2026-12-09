package com.abyo86.shksihazeen

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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
        setPadding(24, 24, 24, 24)
        setBackgroundColor(bg)
    }

    private fun title(text: String, size: Float): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(white)
        gravity = Gravity.CENTER
        setPadding(0, 12, 0, 12)
    }

    private fun action(text: String, onTap: () -> Unit): Button = Button(this).apply {
        this.text = text
        setTextColor(white)
        setBackgroundColor(red)
        setOnClickListener { onTap() }
    }

    private fun showHome() {
        val root = base()
        root.addView(title("شكسي حزين", 30f))
        root.addView(title("أهلاً بيك", 20f))
        root.addView(action("تحديث المكتبة") { loadVideos() })
        status = title("جاري تحميل الفيديوهات...", 16f)
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun loadVideos() {
        status.text = "جاري تحميل الفيديوهات..."
        list.removeAllViews()
        worker.execute {
            try {
                val url = "${BuildConfig.SUPABASE_URL}/storage/v1/object/list/posts"
                val body = """{"prefix":"","limit":100,"offset":0,"sortBy":{"column":"created_at","order":"desc"}}"""
                    .toRequestBody("application/json".toMediaType())
                val request = Request.Builder().url(url).post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer ${BuildConfig.SUPABASE_PUBLISHABLE_KEY}")
                    .header("Content-Type", "application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("تعذر جلب المكتبة (HTTP ${response.code}). تأكد من وجود bucket باسم posts وصلاحيات القراءة.")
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
                                    setPadding(8, 12, 8, 12)
                                }
                                row.addView(title(name, 16f))
                                row.addView(action("تنزيل الفيديو") { downloadVideo(name) })
                                list.addView(row)
                            }
                        }
                        status.text = if (count == 0) "المكتبة فارغة حالياً" else "عدد الفيديوهات: $count"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "ما كدرنا نحمل المكتبة: ${e.message ?: "خطأ اتصال"}"
                }
            }
        }
    }

    private fun downloadVideo(name: String) {
        status.text = "جاري تجهيز رابط التنزيل..."
        worker.execute {
            try {
                val encoded = name.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                val url = "${BuildConfig.SUPABASE_URL}/storage/v1/object/sign/posts/$encoded"
                val body = """{"expiresIn":3600}""".toRequestBody("application/json".toMediaType())
                val request = Request.Builder().url(url).post(body)
                    .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer ${BuildConfig.SUPABASE_PUBLISHABLE_KEY}")
                    .header("Content-Type", "application/json").build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw Exception("تعذر إنشاء رابط التنزيل (HTTP ${response.code}). تحقق من صلاحيات bucket posts.")
                    val json = JSONObject(response.body?.string() ?: "{}")
                    val signed = json.optString("signedURL")
                    if (signed.isBlank()) throw Exception("لم يصل رابط التنزيل")
                    val full = if (signed.startsWith("http")) signed else BuildConfig.SUPABASE_URL + signed
                    runOnUiThread {
                        status.text = "تم تجهيز رابط الفيديو"
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full)))
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "فشل التنزيل: ${e.message ?: "خطأ"}" }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}

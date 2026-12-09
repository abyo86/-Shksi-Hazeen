package com.abyo86.shksihazeen

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 9, 13)
    private val red = Color.rgb(181, 9, 36)
    private val white = Color.rgb(245, 241, 242)
    private val prefs by lazy { getSharedPreferences("shksi", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        if (prefs.getBoolean("adult_confirmed", false)) showHome() else showGate()
    }

    private fun base(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(28, 32, 28, 32)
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

    private fun showGate() {
        val layout = base()
        layout.addView(title("SHKSI HAZEEN", 28f))
        layout.addView(title("شكسي حزين", 24f))
        layout.addView(title("هذا التطبيق مخصص للبالغين فقط. بالمتابعة تؤكد أن عمرك 18 سنة أو أكثر وأن استخدامك للمحتوى قانوني.", 16f))
        layout.addView(action("عمري 18 سنة أو أكثر — دخول") {
            prefs.edit().putBoolean("adult_confirmed", true).apply()
            showHome()
        })
        layout.addView(action("خروج") { finish() })
        setContentView(layout)
    }

    private fun showHome() {
        val layout = base()
        layout.addView(title("شكسي حزين", 30f))
        layout.addView(title("أهلاً بيك", 20f))
        layout.addView(title("المكتبة فارغة حالياً", 18f))
        layout.addView(title("هذه نسخة أولية من التطبيق. رفع الفيديوهات ومشاركتها بين المستخدمين يحتاج ربط خدمة تخزين وحساب مدير آمن.", 15f))
        layout.addView(action("تحديث") { showHome() })
        setContentView(layout)
    }
}

package com.mekky.caller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val (host, port, key) = Sender.load(this)
        val pad = (16 * resources.displayMetrics.density).toInt()
        fun field(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT) =
            EditText(this).apply { this.hint = hint; setText(value); inputType = type; layoutDirection = View.LAYOUT_DIRECTION_LTR; gravity = Gravity.START }
        fun label(t: String) = TextView(this).apply { text = t; textSize = 16f; setPadding(0, pad, 0, 0) }
        val hostF = field("عنوان الكمبيوتر مثل 192.168.1.20", host)
        val portF = field("المنفذ", port, InputType.TYPE_CLASS_NUMBER)
        val keyF = field("رمز الاقتران", key, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        status = TextView(this).apply { text = permissionText() }
        fun save() = Sender.save(this, hostF.text.toString(), portF.text.toString(), keyF.text.toString())

        val saveB = Button(this).apply { text = "حفظ"; setOnClickListener { save(); toast("تم الحفظ") } }
        val testB = Button(this).apply {
            text = "اختبار الاتصال"
            setOnClickListener {
                save(); status.text = "جارٍ الاختبار..."
                thread {
                    val err = Sender.request(applicationContext, "/api/caller-id/ping", null)
                    runOnUiThread { status.text = (if (err == null) "متصل بالكمبيوتر ✅" else "غير متصل ❌ $err") + "\n" + permissionText() }
                }
            }
        }
        val permB = Button(this).apply { text = "السماح بإذن الهاتف"; setOnClickListener { askPermission() } }

        setContentView(ScrollView(this).apply {
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, pad)
                listOf(
                    label("عنوان IP لكمبيوتر الكاشير (مثل 192.168.1.20)"), hostF,
                    label("المنفذ (9124)"), portF,
                    label("رمز الاقتران (نفس pairingKey في config.json)"), keyF,
                    saveB, testB, permB, status,
                ).forEach { addView(it) }
            })
        })
        if (!hasPermission()) askPermission()
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    private fun permissionText() = if (hasPermission()) "إذن الهاتف: مسموح ✅" else "إذن الهاتف: غير مسموح ❌ (بدونه لا يظهر رقم المتصل)"
    private fun askPermission() = ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_PHONE_STATE), 1)
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
    override fun onRequestPermissionsResult(r: Int, p: Array<out String>, g: IntArray) {
        super.onRequestPermissionsResult(r, p, g); status.text = permissionText()
    }
}

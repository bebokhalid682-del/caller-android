package com.mekky.caller

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Sender {
    private const val PREFS = "mekky_caller"

    fun save(c: Context, host: String, port: String, key: String) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("host", host.trim()).putString("port", port.trim()).putString("key", key.trim()).apply()

    fun load(c: Context): Triple<String, String, String> {
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Triple(p.getString("host", "") ?: "", p.getString("port", "9124") ?: "9124", p.getString("key", "") ?: "")
    }

    /** يوحّد الرقم (الخادم يتحقق أيضًا). يرجع null لو غير متاح. */
    fun normalize(raw: String?): String? {
        var d = (raw ?: "").filter { it.isDigit() }
        if (d.startsWith("0020")) d = "0" + d.substring(4)
        else if (d.startsWith("20") && d.length == 12) d = "0" + d.substring(2)
        return if (Regex("^01[0125]\\d{8}$").matches(d)) d else null
    }

    /** يرجع null عند النجاح أو رسالة الخطأ. يُستدعى من خيط خلفي فقط. */
    fun request(c: Context, path: String, number: String?): String? {
        val (host, port, key) = load(c)
        if (host.isBlank() || key.isBlank()) return "اضبط العنوان ورمز الاقتران أولًا"
        var lastError = "تعذر الاتصال بالكمبيوتر"
        repeat(3) { attempt ->   // إعادة المحاولة عند انقطاع الشبكة
            try {
                val conn = URL("http://$host:$port$path").openConnection() as HttpURLConnection
                conn.connectTimeout = 3000; conn.readTimeout = 3000
                conn.setRequestProperty("Authorization", "Bearer $key")
                if (number != null) {
                    conn.requestMethod = "POST"; conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(JSONObject().put("number", number).toString().toByteArray()) }
                }
                val code = conn.responseCode
                conn.disconnect()
                if (code == 200) return null
                if (code == 401) return "رمز الاقتران غير صحيح"
                return "رفض الكمبيوتر الطلب ($code)"
            } catch (e: Exception) {
                lastError = "تعذر الاتصال بالكمبيوتر: ${e.message ?: ""}"
                if (attempt < 2) Thread.sleep(700)
            }
        }
        return lastError
    }
}

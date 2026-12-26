package uz.toxta.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** Namuna serveri bilan aloqa. Faqat fon oqimida chaqiring. */
object Server {
    private fun open(base: String, path: String) =
        (URL(base.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
        }

    private fun deviceId(context: Context): String {
        val prefs = context.getSharedPreferences("device", Context.MODE_PRIVATE)
        return prefs.getString("id", null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString("id", it).apply() }
    }

    fun report(context: Context, base: String, number: String) {
        val c = open(base, "/report")
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        val body = JSONObject().put("number", number).put("device", deviceId(context))
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        check(c.responseCode == 200) { "Server rad etdi" }
    }

    fun sync(context: Context, base: String) {
        val text = open(base, "/blocklist").inputStream.bufferedReader().use { it.readText() }
        val array = JSONArray(text)
        BlockList(context).setShared((0 until array.length()).map { array.getString(it) }.toSet())
    }
}

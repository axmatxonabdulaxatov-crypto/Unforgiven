package uz.toxta.app

import android.content.Context

class BlockList(context: Context) {
    private val prefs = context.getSharedPreferences("blocklist", Context.MODE_PRIVATE)

    fun all(): Set<String> = prefs.getStringSet("numbers", emptySet())!!.toSet()

    private fun shared(): Set<String> = prefs.getStringSet("shared", emptySet())!!.toSet()

    fun setShared(numbers: Set<String>) {
        prefs.edit().putStringSet("shared", numbers).apply()
    }

    fun add(raw: String): Boolean {
        val number = normalize(raw) ?: return false
        prefs.edit().putStringSet("numbers", all() + number).apply()
        return true
    }

    fun remove(number: String) {
        prefs.edit().putStringSet("numbers", all() - number).apply()
    }

    fun contains(raw: String) = normalize(raw)?.let { it in all() || it in shared() } ?: false

    /** "+998 90 123-45-67" va "901234567" bir xil ko'rinishga keladi. */
    private fun normalize(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 9 -> "998$digits"
            digits.length >= 7 -> digits
            else -> null
        }
    }
}

package uz.toxta.app

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var blockList: BlockList
    private lateinit var listLayout: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        blockList = BlockList(this)

        val enable = Button(this).apply {
            text = "Himoyani yoqish"
            setOnClickListener {
                val roles = getSystemService(RoleManager::class.java)
                if (roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) toast("Himoya yoqilgan")
                else startActivityForResult(
                    roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 1
                )
            }
        }
        val input = EditText(this).apply {
            hint = "Firibgar raqami"
            inputType = InputType.TYPE_CLASS_PHONE
        }
        val add = Button(this).apply {
            text = "Qora ro'yxatga qo'shish"
            setOnClickListener {
                if (blockList.add(input.text.toString())) { input.text.clear(); refresh() }
                else toast("Raqam noto'g'ri")
            }
        }
        val prefs = getSharedPreferences("server", MODE_PRIVATE)
        val address = EditText(this).apply {
            hint = "Server manzili: http://192.168.1.5:8000"
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setText(prefs.getString("url", ""))
        }
        fun online(done: String, work: (String) -> Unit) {
            val base = address.text.toString().trim()
            prefs.edit().putString("url", base).apply()
            Thread {
                val message = try { work(base); done } catch (e: Exception) { "Xato: ${e.message}" }
                runOnUiThread { toast(message) }
            }.start()
        }
        val report = Button(this).apply {
            text = "Firibgar deb xabar berish"
            setOnClickListener {
                val number = input.text.toString()
                online("Shikoyat yuborildi") { Server.report(applicationContext, it, number) }
            }
        }
        val sync = Button(this).apply {
            text = "Umumiy ro'yxatni yangilash"
            setOnClickListener { online("Ro'yxat yangilandi") { Server.sync(applicationContext, it) } }
        }
        listLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 160, 48, 48)
            addView(enable); addView(input); addView(add); addView(report)
            addView(address); addView(sync); addView(listLayout)
        }
        setContentView(ScrollView(this).apply { addView(root) })
        refresh()

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2)
        }
    }

    private fun refresh() {
        listLayout.removeAllViews()
        blockList.all().sorted().forEach { number ->
            listLayout.addView(Button(this).apply {
                text = "+$number  (o'chirish)"
                setOnClickListener { blockList.remove(number); refresh() }
            })
        }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

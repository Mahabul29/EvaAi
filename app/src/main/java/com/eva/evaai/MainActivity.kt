package com.eva.evaai

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException

class MainActivity : Activity() {

    companion object {
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
        const val SYSTEM_PROMPT =
            "You are EvaAi, a friendly and helpful AI assistant. " +
                "Give clear, concise answers."
    }

    private val cBg = Color.parseColor("#0f0f14")
    private val cPanel = Color.parseColor("#181822")
    private val cUser = Color.parseColor("#6c5ce7")
    private val cBot = Color.parseColor("#1f1f2c")
    private val cText = Color.parseColor("#ececf4")
    private val cMuted = Color.parseColor("#8b8ba0")

    private var history = JSONArray()
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var sendBtn: Button

    @Volatile
    private var busy = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun prefs() = getSharedPreferences("eva", Context.MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = cPanel
        window.navigationBarColor = cPanel

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(cPanel)
            setPadding(dp(16), dp(8), dp(8), dp(8))
        }
        val title = TextView(this).apply {
            text = "EvaAi"
            textSize = 20f
            setTextColor(cText)
        }
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(flatButton("New chat") { newChat() })
        header.addView(flatButton("API key") { showKeyDialog() })
        root.addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Messages
        messages = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        scroll = ScrollView(this)
        scroll.addView(messages, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Input row
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(cPanel)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        input = EditText(this).apply {
            hint = "Message EvaAi..."
            setHintTextColor(cMuted)
            setTextColor(cText)
            maxLines = 5
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(cBg)
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#33334a"))
            }
        }
        row.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        sendBtn = Button(this).apply {
            text = "Send"
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(cUser)
                cornerRadius = dp(20).toFloat()
            }
            setOnClickListener { send() }
        }
        val sendLp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        sendLp.leftMargin = dp(8)
        row.addView(sendBtn, sendLp)
        root.addView(row, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(root)

        addBubble("Hi, I'm EvaAi 👋  Ask me anything.", false)
        if (prefs().getString("api_key", "").isNullOrEmpty()) showKeyDialog()
    }

    private fun flatButton(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(cMuted)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { onClick() }
        }

    private fun addBubble(text: String, isUser: Boolean): TextView {
        val tv = TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(Color.WHITE.takeIf { isUser } ?: cText)
            setTextIsSelectable(true)
            maxWidth = (resources.displayMetrics.widthPixels * 0.85).toInt()
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(if (isUser) cUser else cBot)
                cornerRadius = dp(16).toFloat()
            }
        }
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.gravity = if (isUser) Gravity.END else Gravity.START
        lp.topMargin = dp(5)
        lp.bottomMargin = dp(5)
        messages.addView(tv, lp)
        scrollDown()
        return tv
    }

    private fun scrollDown() {
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun newChat() {
        if (busy) return
        history = JSONArray()
        messages.removeAllViews()
        addBubble("New chat started. Ask me anything.", false)
    }

    private fun showKeyDialog() {
        val et = EditText(this).apply {
            hint = "Paste your Gemini API key"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(prefs().getString("api_key", ""))
        }
        val modelEt = EditText(this).apply {
            hint = "Model (default $DEFAULT_MODEL)"
            setSingleLine(true)
            setText(currentModel())
        }
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(8), dp(20), 0)
        box.addView(et)
        box.addView(modelEt)
        AlertDialog.Builder(this)
            .setTitle("Gemini API key")
            .setMessage("Get a free key at aistudio.google.com/apikey. It is stored only on this device. You can change the model below if Google retires it.")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                prefs().edit()
                    .putString("api_key", et.text.toString().trim())
                    .putString("model", modelEt.text.toString().trim().ifEmpty { DEFAULT_MODEL })
                    .apply()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Old builds saved retired models (e.g. gemini-2.5-flash) on the device.
    // Auto-migrate those to the current default.
    private fun currentModel(): String {
        val saved = prefs().getString("model", null)?.trim().orEmpty()
        if (saved.isEmpty() || saved.startsWith("gemini-1") || saved.startsWith("gemini-2")) {
            prefs().edit().putString("model", DEFAULT_MODEL).apply()
            return DEFAULT_MODEL
        }
        return saved
    }

    private fun turn(role: String, text: String): JSONObject =
        JSONObject().put("role", role).put(
            "parts", JSONArray().put(JSONObject().put("text", text)))

    private fun send() {
        val text = input.text.toString().trim()
        if (text.isEmpty() || busy) return
        val key = prefs().getString("api_key", "") ?: ""
        if (key.isEmpty()) {
            showKeyDialog()
            return
        }
        input.setText("")
        addBubble(text, true)
        val bot = addBubble("…", false)
        history.put(turn("user", text))
        val snapshot = JSONArray(history.toString())
        busy = true
        sendBtn.isEnabled = false

        Thread {
            val sb = StringBuilder()
            try {
                streamGemini(key, snapshot) { chunk ->
                    sb.append(chunk)
                    val now = sb.toString()
                    runOnUiThread {
                        bot.text = now
                        scrollDown()
                    }
                }
                history.put(turn("model", sb.toString()))
            } catch (e: Exception) {
                history.remove(history.length() - 1) // drop the unanswered user turn
                val msg = if (e is UnknownHostException) "No internet connection."
                else (e.message ?: e.javaClass.simpleName)
                val shown = (if (sb.isNotEmpty()) sb.toString() + "\n\n" else "") + "⚠ " + msg
                runOnUiThread { bot.text = shown }
            } finally {
                busy = false
                runOnUiThread { sendBtn.isEnabled = true }
            }
        }.start()
    }

    private fun streamGemini(key: String, contents: JSONArray, onChunk: (String) -> Unit) {
        val model = currentModel()
        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                "$model:streamGenerateContent?alt=sse")
        val body = JSONObject()
            .put("system_instruction", JSONObject().put(
                "parts", JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT))))
            .put("contents", contents)

        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 20000
            conn.readTimeout = 90000
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", key)
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code != 200) {
                val err = conn.errorStream?.bufferedReader()?.readText() ?: ""
                val msg = try {
                    JSONObject(err).getJSONObject("error").getString("message")
                } catch (e: Exception) {
                    err.take(300)
                }
                if (code == 404 && model != DEFAULT_MODEL) {
                    prefs().edit().putString("model", DEFAULT_MODEL).apply()
                    throw RuntimeException("Model \"$model\" is retired. Switched to $DEFAULT_MODEL — send again.")
                }
                throw RuntimeException("HTTP $code: $msg")
            }

            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                var line = reader.readLine()
                while (line != null) {
                    if (line.startsWith("data:")) {
                        val payload = line.substring(5).trim()
                        if (payload.isNotEmpty() && payload != "[DONE]") {
                            val cands = JSONObject(payload).optJSONArray("candidates")
                            if (cands != null && cands.length() > 0) {
                                val parts = cands.getJSONObject(0)
                                    .optJSONObject("content")?.optJSONArray("parts")
                                if (parts != null) {
                                    for (i in 0 until parts.length()) {
                                        val t = parts.getJSONObject(i).optString("text", "")
                                        if (t.isNotEmpty()) onChunk(t)
                                    }
                                }
                            }
                        }
                    }
                    line = reader.readLine()
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}

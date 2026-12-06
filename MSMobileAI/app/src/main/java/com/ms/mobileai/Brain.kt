package com.ms.mobileai
import android.content.*
import android.net.Uri
import androidx.security.crypto.*
import org.json.*
import java.net.*

object P { fun get(c: Context): SharedPreferences = EncryptedSharedPreferences.create(c, "ms",
    MasterKey.Builder(c).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM) }

object Brain {
    const val MODEL = "claude-sonnet-5-5"
    private const val SYS = """You are MS MOBILE AI, a voice assistant that controls an Android phone. Reply ONLY with JSON:
{"speak":"short reply in the user's language","actions":[{"type":"...",...}],"done":true|false}
Action types: open_app{name}, open_url{url}, call{number}, tap{text}, type{text}, press{key:back|home|recents|notifications|quick_settings|lock}, swipe{dir:up|down|left|right}, wait.
Set done=false if you need to see the screen to continue; you will then receive the screen text. Set done=true when finished or when only answering.
Never send money, buy, delete data, or touch passwords/OTP/banking: refuse and tell the user."""

    private fun call(key: String, sys: String, msgs: JSONArray): String {
        val c = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 20000; c.readTimeout = 60000
        c.setRequestProperty("x-api-key", key); c.setRequestProperty("anthropic-version", "2023-06-01"); c.setRequestProperty("content-type", "application/json")
        c.outputStream.write(JSONObject().put("model", MODEL).put("max_tokens", 1000).put("system", sys).put("messages", msgs).toString().toByteArray())
        val s = (if (c.responseCode < 400) c.inputStream else c.errorStream).bufferedReader().readText()
        if (c.responseCode >= 400) throw Exception("API ${c.responseCode}")
        return JSONObject(s).getJSONArray("content").getJSONObject(0).getString("text")
    }
    private fun m(r: String, t: String) = JSONObject().put("role", r).put("content", t)

    fun run(ctx: Context, cmd: String, say: (String) -> Unit) = Thread {
        try {
            val p = P.get(ctx); val key = p.getString("key", "") ?: ""
            val sys = SYS + "\nUser name: ${p.getString("name", "")}. Language: ${if (p.getString("lang", "hi") == "hi") "Hindi" else "English"}."
            val msgs = JSONArray().put(m("user", cmd))
            for (i in 1..10) {
                val out = call(key, sys, msgs)
                val j = JSONObject(out.substring(out.indexOf('{'), out.lastIndexOf('}') + 1))
                j.optString("speak").takeIf { it.isNotEmpty() }?.let(say)
                val a = j.optJSONArray("actions") ?: JSONArray()
                for (k in 0 until a.length()) act(ctx, a.getJSONObject(k))
                if (j.optBoolean("done", true)) return@Thread
                Thread.sleep(1500)
                msgs.put(m("assistant", out)); msgs.put(m("user", "Screen now: " + (ControlService.inst?.screen() ?: "(accessibility off)")))
            }
        } catch (e: Exception) { say("Error: ${e.message}") }
    }.start()

    private fun go(ctx: Context, i: Intent) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(i) }
    private fun act(ctx: Context, a: JSONObject) {
        val cs = ControlService.inst
        when (a.optString("type")) {
            "open_app" -> { val n = a.optString("name").lowercase(); val pm = ctx.packageManager
                val l = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                l.firstOrNull { it.loadLabel(pm).toString().lowercase().contains(n) }?.let { r -> pm.getLaunchIntentForPackage(r.activityInfo.packageName)?.let { go(ctx, it) } } }
            "open_url" -> go(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(a.optString("url"))))
            "call" -> go(ctx, Intent(Intent.ACTION_CALL, Uri.parse("tel:" + a.optString("number"))))
            "tap" -> cs?.tap(a.optString("text")); "type" -> cs?.type(a.optString("text"))
            "press" -> cs?.press(a.optString("key")); "swipe" -> cs?.swipe(a.optString("dir"))
            "wait" -> Thread.sleep(1500)
        }
        Thread.sleep(700)
    }
}

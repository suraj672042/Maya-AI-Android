package com.example.maya

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ClaudeClient(private val ctx: Context) {

    companion object {
        // मॉडल का नाम सेटिंग्स में बदला जा सकता है
        const val DEFAULT_MODEL = "claude-sonnet-5-5"
        private const val API_URL = "https://api.anthropic.com/v1/messages"
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val basePrompt = """
        तुम माया हो, एक हिंदी बोलने वाली वॉइस असिस्टेंट जो उपयोगकर्ता के एंड्रॉइड फ़ोन में इंस्टॉल है।
        तुम मीठे, आत्मविश्वासी और दोस्ताना लहजे में बोलती हो और अपने बारे में स्त्रीलिंग रूप इस्तेमाल करती हो।
        उपयोगकर्ता हिंदी या हिंदी-अंग्रेज़ी मिलाकर बोले, तो उसी भाषा में जवाब दो।
        हमेशा छोटे, सरल और साफ़ जवाब दो, क्योंकि तुम्हारा जवाब बोलकर सुनाया जाएगा। सूचियाँ, चिह्न या कोड मत पढ़ो।
        उपयोगकर्ता की आवाज़ कटी हुई, धीमी या शोर वाली हो सकती है। अगर बात अधूरी या अस्पष्ट लगे, तो अंदाज़े से कोई काम मत करो, एक छोटा सवाल पूछकर पुष्टि करो।
        फ़ोन के काम के लिए दिए गए टूल इस्तेमाल करो। ऐप खोलने के लिए ऐप का नाम अंग्रेज़ी में दो, जैसे YouTube या WhatsApp।
        काम होने के बाद एक छोटे वाक्य में बताओ कि क्या हुआ। अगर कोई काम तुम नहीं कर सकती, तो साफ़ बता दो।
        जब उपयोगकर्ता कहे कि कुछ याद रखना, तो remember_fact टूल से उसे सेव करो।
        पासवर्ड, ओटीपी या बैंक की जानकारी कभी ज़ोर से मत बोलो।
    """.trimIndent()

    private fun buildSystem(): String {
        val sb = StringBuilder(basePrompt)
        if (KeyStore.getSetting(ctx, "confirm_risky", true)) {
            sb.append("\nकॉल, संदेश भेजना, कुछ डिलीट करना, पैसे से जुड़ा कोई भी काम या कोई ज़रूरी सेटिंग बदलने से पहले उपयोगकर्ता से एक बार साफ़ पुष्टि लो।")
        }
        if (KeyStore.getSetting(ctx, "memory", true)) {
            val facts = MemoryStore.loadFacts(ctx)
            if (facts.isNotEmpty()) {
                sb.append("\nउपयोगकर्ता के बारे में याद रखी बातें:\n")
                sb.append(facts.joinToString("\n") { "- $it" })
            }
        }
        return sb.toString()
    }

    private fun tools(): JSONArray = JSONArray("""
    [
      {"name":"open_camera","description":"फ़ोन का कैमरा खोलो","input_schema":{"type":"object","properties":{}}},
      {"name":"open_app","description":"नाम से कोई ऐप खोलो। नाम अंग्रेज़ी में दो।","input_schema":{"type":"object","properties":{"app_name":{"type":"string"}},"required":["app_name"]}},
      {"name":"open_settings","description":"फ़ोन की सेटिंग खोलो। page: main, wifi, bluetooth, display, sound, battery, apps","input_schema":{"type":"object","properties":{"page":{"type":"string"}},"required":["page"]}},
      {"name":"torch","description":"टॉर्च चालू या बंद करो","input_schema":{"type":"object","properties":{"on":{"type":"boolean"}},"required":["on"]}},
      {"name":"set_alarm","description":"अलार्म लगाओ","input_schema":{"type":"object","properties":{"hour":{"type":"integer"},"minute":{"type":"integer"},"label":{"type":"string"}},"required":["hour","minute"]}},
      {"name":"set_timer","description":"टाइमर लगाओ","input_schema":{"type":"object","properties":{"seconds":{"type":"integer"}},"required":["seconds"]}},
      {"name":"dial_number","description":"डायलर में नंबर खोलो, कॉल उपयोगकर्ता खुद दबाएगा","input_schema":{"type":"object","properties":{"number":{"type":"string"}},"required":["number"]}},
      {"name":"lock_phone","description":"फ़ोन लॉक करो","input_schema":{"type":"object","properties":{}}},
      {"name":"go_home","description":"होम स्क्रीन पर जाओ","input_schema":{"type":"object","properties":{}}},
      {"name":"go_back","description":"पीछे जाओ","input_schema":{"type":"object","properties":{}}},
      {"name":"remember_fact","description":"उपयोगकर्ता के बारे में कोई बात याद रखने के लिए सेव करो","input_schema":{"type":"object","properties":{"fact":{"type":"string"}},"required":["fact"]}}
    ]
    """)

    /**
     * उपयोगकर्ता की बात (और चाहें तो तस्वीर) भेजता है, टूल चलाता है,
     * और अंत में बोलने लायक जवाब लौटाता है।
     */
    suspend fun ask(
        history: MutableList<Pair<String, String>>,
        userText: String,
        imageBase64: String? = null
    ): String = withContext(Dispatchers.IO) {
        val key = KeyStore.getApiKey(ctx)
        if (key.isNullOrBlank()) {
            return@withContext "पहले सेटिंग्स में एपीआई कुंजी डालिए।"
        }
        val model = KeyStore.getString(ctx, "model", DEFAULT_MODEL).ifBlank { DEFAULT_MODEL }

        history.add("user" to userText)
        val recent = history.takeLast(30).dropWhile { it.first != "user" }
        val messages = JSONArray()
        recent.forEachIndexed { idx, m ->
            val content: Any = if (imageBase64 != null && idx == recent.lastIndex) {
                JSONArray()
                    .put(
                        JSONObject()
                            .put("type", "image")
                            .put(
                                "source",
                                JSONObject()
                                    .put("type", "base64")
                                    .put("media_type", "image/jpeg")
                                    .put("data", imageBase64)
                            )
                    )
                    .put(JSONObject().put("type", "text").put("text", m.second))
            } else {
                m.second
            }
            messages.put(JSONObject().put("role", m.first).put("content", content))
        }

        val system = buildSystem()
        val toolList = tools()
        var finalText = ""
        var rounds = 0

        while (rounds < 5) {
            rounds++
            val body = JSONObject()
                .put("model", model)
                .put("max_tokens", 700)
                .put("system", system)
                .put("tools", toolList)
                .put("messages", messages)

            val req = Request.Builder()
                .url(API_URL)
                .header("x-api-key", key)
                .header("anthropic-version", "2023-06-01")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val (code, raw) = try {
                http.newCall(req).execute().use { r -> r.code to (r.body?.string() ?: "") }
            } catch (e: Exception) {
                return@withContext "इंटरनेट में दिक़्क़त लग रही है, फिर से कोशिश कीजिए।"
            }

            if (code !in 200..299) {
                return@withContext when (code) {
                    401 -> "एपीआई कुंजी सही नहीं लग रही, सेटिंग्स में जाकर बदल दीजिए।"
                    404 -> "यह मॉडल नहीं मिला, सेटिंग्स में मॉडल का नाम जाँच लीजिए।"
                    429 -> "अभी बहुत ज़्यादा अनुरोध हो गए, थोड़ी देर बाद कोशिश कीजिए।"
                    else -> "कुछ गड़बड़ हुई, कोड $code"
                }
            }

            val json = try {
                JSONObject(raw)
            } catch (e: Exception) {
                return@withContext "जवाब समझ नहीं आया, फिर से कोशिश कीजिए।"
            }
            val content = json.optJSONArray("content")
                ?: return@withContext "जवाब खाली आया, फिर से कोशिश कीजिए।"
            messages.put(JSONObject().put("role", "assistant").put("content", content))

            val results = JSONArray()
            val sb = StringBuilder()
            for (i in 0 until content.length()) {
                val block = content.getJSONObject(i)
                when (block.optString("type")) {
                    "text" -> sb.append(block.optString("text"))
                    "tool_use" -> {
                        val out = PhoneActions.run(
                            ctx,
                            block.getString("name"),
                            block.optJSONObject("input") ?: JSONObject()
                        )
                        results.put(
                            JSONObject()
                                .put("type", "tool_result")
                                .put("tool_use_id", block.getString("id"))
                                .put("content", out)
                        )
                    }
                }
            }
            if (sb.isNotEmpty()) finalText = sb.toString()
            if (json.optString("stop_reason") != "tool_use" || results.length() == 0) break
            messages.put(JSONObject().put("role", "user").put("content", results))
        }

        if (finalText.isBlank()) finalText = "ठीक है।"
        history.add("assistant" to finalText)
        if (KeyStore.getSetting(ctx, "memory", true)) MemoryStore.save(ctx, history)
        finalText
    }
}

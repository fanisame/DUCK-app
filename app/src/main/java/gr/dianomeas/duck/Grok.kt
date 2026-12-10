package gr.dianomeas.duck

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AiResult(val name: String, val phone: String, val address: String, val zip: String, val notes: String)

fun normalizePhone(p: String): String {
    var d = p.filter { it.isDigit() }
    if (d.startsWith("0030")) d = d.drop(4)
    else if (d.startsWith("30") && d.length == 12) d = d.drop(2)
    return d
}

object Grok {
    private const val PROMPT = """Διάβασε το δελτίο. Η διεύθυνση μπορεί να είναι ελληνική γραμμένη με λατινικά (Greeklish). Αναγνώρισε ΟΛΕΣ τις παραλλαγές: ermou/ermoy/ermu=Ερμού, athinas/athina=Αθηνάς, kifisias/kifisia=Κηφισίας, panepistimiou=Πανεπιστημίου, stadioy/stadiou=Σταδίου. Μετέτρεψε σε σωστά ελληνικά. Γύρισε μόνο JSON: {"name":"","phone":"","street":"","number":"","tk":"","area":"","notes":""}. street=οδός ελληνικά, number=αριθμός, tk=ΤΚ, area=περιοχή ελληνικά. phone 69xxxxxxxx. Αν δεν φαίνεται, κενό."""

    suspend fun readSlip(apiKey: String, jpegBase64: String): Result<AiResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", PROMPT))
                    .put(
                        JSONObject().put("type", "image_url").put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$jpegBase64")
                        )
                    )
                val body = JSONObject()
                    .put("model", "grok-4-fast-non-reasoning")
                    .put("temperature", 0)
                    .put(
                        "messages",
                        JSONArray().put(JSONObject().put("role", "user").put("content", content))
                    )

                val conn = URL("https://api.x.ai/v1/chat/completions").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 20000
                conn.readTimeout = 60000
                conn.doOutput = true
                conn.setRequestProperty("Authorization", "Bearer $apiKey")
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) {
                    val msg = try {
                        JSONObject(text).getJSONObject("error").getString("message")
                    } catch (e: Exception) {
                        "Σφάλμα $code"
                    }
                    throw RuntimeException(msg)
                }

                val reply = JSONObject(text).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")
                val a = reply.indexOf('{')
                val b = reply.lastIndexOf('}')
                val j = if (a >= 0 && b > a) JSONObject(reply.substring(a, b + 1)) else JSONObject()

                val street = j.optString("street").trim()
                val number = j.optString("number").trim()
                val area = j.optString("area").trim()
                val address = listOf(street, number, area).filter { it.isNotEmpty() }.joinToString(" ")
                var zip = j.optString("tk").trim().filter { it.isDigit() }
                if (zip.length != 5) {
                    // Fallback: extract any 5-digit number from address or full reply
                    val all = (address + " " + reply)
                    val match = Regex("""\b\d{5}\b""").find(all)
                    zip = match?.value ?: ""
                }
                AiResult(
                    name = j.optString("name").trim(),
                    phone = normalizePhone(j.optString("phone")),
                    address = address,
                    zip = zip,
                    notes = j.optString("notes").trim()
                )
            }
        }
}

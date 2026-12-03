package br.com.conectacampus.ai

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.ItemDraft
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Urgency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Copiloto turbinado pelo Grok (xAI), via API compatível com OpenAI.
 * Qualquer falha (sem internet, cota, JSON inválido) cai no [LocalAi] — o usuário nunca fica sem resposta.
 *
 * Em produção, a chave deve ficar num backend (ex.: Cloud Function) e não no APK.
 */
class GrokAi(
    private val apiKey: String,
    private val model: String,
    private val fallback: LocalAi = LocalAi(),
) : CampusAi {
    override val displayName = "Grok · xAI"
    override val isRemote = true

    @Volatile var lastError: String? = null
        private set

    private suspend fun chat(system: String, user: String, temperature: Double = 0.3): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL("https://api.x.ai/v1/chat/completions").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        val body = JSONObject()
            .put("model", model)
            .put("temperature", temperature)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "system").put("content", system))
                    .put(JSONObject().put("role", "user").put("content", user)),
            )
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream).bufferedReader().use { it.readText() }
            if (code !in 200..299) error("xAI HTTP $code: ${text.take(160)}")
            val content = JSONObject(text).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            JSONObject(content.substringAfter("```json").substringAfter("```").substringBeforeLast("```").trim().ifBlank { content })
        } finally {
            conn.disconnect()
        }
    }

    private inline fun <T> guarded(block: () -> T, otherwise: () -> T): T = try {
        block().also { lastError = null }
    } catch (e: Exception) {
        lastError = e.message
        otherwise()
    }

    override suspend fun compose(rough: String, now: Long): ItemDraft {
        val local = LocalAi.parse(rough, now)
        return guarded({
            val nowText = SimpleDateFormat("EEEE dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(now))
            val json = chat(
                system = """
                    Você é o copiloto do Conecta Campus, app da vida universitária no Brasil.
                    Transforme o texto do estudante numa publicação clara, amigável e objetiva, em português do Brasil.
                    Agora é $nowText. Responda SOMENTE um JSON com as chaves:
                    kind (REQUEST|OFFER|RIDE|SQUAD|MARKET|EVENT|LOST_FOUND), title (até 60 caracteres, sem emoji),
                    description (2 a 4 frases, sem inventar fatos), location, tags (array até 4, minúsculas),
                    urgency (NORMAL|SOON|NOW), startsAt ("yyyy-MM-dd HH:mm" ou ""), capacity (int), price (number),
                    origin, destination.
                """.trimIndent(),
                user = rough,
            )
            val starts = json.optString("startsAt").takeIf { it.isNotBlank() }?.let {
                runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(it)?.time }.getOrNull()
            }
            ItemDraft(
                kind = ItemKind.from(json.optString("kind")),
                title = json.optString("title").ifBlank { local.title }.take(80),
                description = json.optString("description").ifBlank { local.description }.take(500),
                location = json.optString("location").ifBlank { local.location },
                tags = json.optJSONArray("tags")?.let { a -> List(a.length()) { a.optString(it) } }?.filter { it.isNotBlank() }?.take(4) ?: local.tags,
                urgency = Urgency.from(json.optString("urgency")),
                startsAt = starts ?: local.startsAt,
                capacity = json.optInt("capacity", local.capacity),
                price = json.optDouble("price", local.price).takeUnless { it.isNaN() } ?: local.price,
                origin = json.optString("origin").ifBlank { local.origin },
                destination = json.optString("destination").ifBlank { local.destination },
            )
        }, { local })
    }

    override suspend fun ask(question: String, items: List<CampusItem>, now: Long): AiAnswer = guarded({
        val context = JSONArray()
        items.filter { it.isOpen }.take(60).forEach {
            context.put(
                JSONObject().put("id", it.id).put("tipo", it.kind.label).put("titulo", it.title)
                    .put("descricao", it.description.take(140)).put("local", it.location.ifBlank { "${it.origin} → ${it.destination}" })
                    .put("quando", if (it.startsAt > 0) SimpleDateFormat("EEE dd/MM HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(it.startsAt)) else "")
                    .put("vagas", if (it.capacity > 0) it.spotsLeft else -1)
                    .put("preco", it.price),
            )
        }
        val json = chat(
            system = """
                Você é o copiloto do Conecta Campus. Responda em português do Brasil, curto (até 4 frases), animado e útil.
                Use APENAS os itens do campus fornecidos em JSON para recomendar algo. Nunca invente itens.
                Responda SOMENTE um JSON: {"text": string, "itemIds": [ids recomendados, até 3], "suggestPost": boolean}.
                suggestPost = true quando nada atende e vale a pena o estudante publicar um pedido.
            """.trimIndent(),
            user = "Itens do campus agora: $context\n\nPergunta: $question",
            temperature = 0.5,
        )
        val ids = json.optJSONArray("itemIds")?.let { a -> List(a.length()) { a.optString(it) } }.orEmpty()
            .filter { id -> items.any { it.id == id } }
        AiAnswer(json.optString("text").ifBlank { "Não consegui pensar em nada agora." }, ids, json.optBoolean("suggestPost"))
    }, { LocalAi.answer(question, items, now) })

    override suspend fun replies(thread: ChatThread, history: List<ChatMessage>, myId: String): List<String> = guarded({
        val convo = history.takeLast(8).joinToString("\n") { (if (it.senderId == myId) "Eu: " else "Outro: ") + it.text }
        val json = chat(
            system = "Sugira 3 respostas curtas (até 6 palavras) para eu enviar neste chat de app universitário, em português do Brasil. " +
                "Responda SOMENTE {\"replies\": [string, string, string]}.",
            user = "Assunto: ${thread.itemKind.label} — ${thread.itemTitle}\n$convo",
            temperature = 0.7,
        )
        json.getJSONArray("replies").let { a -> List(a.length()) { a.getString(it) } }.take(3)
    }, { LocalAi.quickReplies(thread, history, myId) })
}

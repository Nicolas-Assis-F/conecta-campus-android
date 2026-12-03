package br.com.conectacampus.ai

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.ItemDraft
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Search
import br.com.conectacampus.model.Urgency
import java.util.Calendar
import java.util.Locale

/**
 * Copiloto que roda 100% no aparelho, sem internet nem chave de API.
 * Usa regras e expressões regulares em português — é o fallback do Grok e o
 * motor do modo demonstração.
 */
class LocalAi : CampusAi {
    override val displayName = "IA local"
    override val isRemote = false

    override suspend fun compose(rough: String, now: Long): ItemDraft = parse(rough, now)

    override suspend fun ask(question: String, items: List<CampusItem>, now: Long): AiAnswer = answer(question, items, now)

    override suspend fun replies(thread: ChatThread, history: List<ChatMessage>, myId: String): List<String> =
        quickReplies(thread, history, myId)

    companion object {
        private val subjects = listOf(
            "cálculo", "álgebra", "física", "química", "biologia", "anatomia", "estatística", "programação",
            "python", "java", "kotlin", "javascript", "banco de dados", "redes", "inglês", "espanhol", "redação",
            "direito", "economia", "contabilidade", "marketing", "design", "tcc", "matemática", "história",
            "filosofia", "psicologia", "enfermagem", "farmácia", "engenharia", "arquitetura", "livro", "notebook",
            "calculadora", "jaleco", "bicicleta", "monitor", "fone", "carregador", "mochila", "chave", "carteira",
            "garrafa", "guarda-chuva", "festa", "hackathon", "palestra", "futebol", "vôlei", "música",
        )

        private val kindKeywords: Map<ItemKind, List<String>> = mapOf(
            ItemKind.RIDE to listOf("carona", "carro", "motorista", "saindo d", "indo pr", "indo para", "vaga no carro", "rumo", "gasolina", "uber"),
            ItemKind.MARKET to listOf("vendo", "vende", "venda", "r$", "reais", "preco", "troco", "barato", "seminovo", "usado"),
            ItemKind.LOST_FOUND to listOf("perdi", "perdido", "perdida", "encontrei", "achei", "achado", "esqueci", "sumiu"),
            ItemKind.SQUAD to listOf("grupo de estudo", "estudar junto", "squad", "revisar", "revisao", "monitoria", "lista de exercicio", "simulado", "estudar para", "estudar pra"),
            ItemKind.EVENT to listOf("festa", "palestra", "evento", "workshop", "hackathon", "show", "campeonato", "sarau", "encontro", "meetup", "torneio", "inscricoes"),
            ItemKind.OFFER to listOf("posso ajudar", "ofereco", "doo ", "doando", "doacao", "dou aula", "empresto", "sobrando", "de graca", "gratis", "quem quiser"),
            ItemKind.REQUEST to listOf("preciso", "alguem", "ajuda", "socorro", "procuro", "alguem tem", "me ajuda", "duvida"),
        )

        fun detectKind(text: String): ItemKind {
            val n = " " + Search.normalize(text) + " "
            val scores = kindKeywords.mapValues { (_, words) -> words.count { n.contains(it) } }
            val best = scores.maxBy { it.value }
            if (best.value == 0) return ItemKind.REQUEST
            // Doação no mercado é oferta; "preciso de carona" continua sendo carona.
            if (best.key == ItemKind.MARKET && (n.contains("doa") || n.contains("gratis") || n.contains("de graca"))) return ItemKind.OFFER
            return best.key
        }

        fun detectUrgency(text: String): Urgency {
            val n = Search.normalize(text)
            return when {
                Regex("\\b(urgente|socorro|agora|asap|emergencia)\\b").containsMatchIn(n) -> Urgency.NOW
                Regex("\\b(hoje|esta noite|essa noite|hj|ainda hoje)\\b").containsMatchIn(n) -> Urgency.SOON
                else -> Urgency.NORMAL
            }
        }

        fun detectPrice(text: String): Double? {
            val n = Search.normalize(text)
            if (Regex("\\b(gratis|de graca|doacao|doo|doando)\\b").containsMatchIn(n)) return 0.0
            Regex("r\\$\\s*(\\d+(?:[.,]\\d{1,2})?)").find(n)?.let { return it.groupValues[1].replace(',', '.').toDoubleOrNull() }
            Regex("(\\d+(?:[.,]\\d{1,2})?)\\s*(?:reais|conto|pila)").find(n)?.let { return it.groupValues[1].replace(',', '.').toDoubleOrNull() }
            return null
        }

        fun detectCapacity(text: String): Int? {
            val n = Search.normalize(text)
            val words = mapOf("uma" to 1, "um" to 1, "duas" to 2, "dois" to 2, "tres" to 3, "quatro" to 4, "cinco" to 5, "seis" to 6)
            Regex("(\\d{1,2}|uma|um|duas|dois|tres|quatro|cinco|seis)\\s+(?:vagas?|lugares?|pessoas?|assentos?)").find(n)?.let {
                val v = it.groupValues[1]
                return v.toIntOrNull() ?: words[v]
            }
            return null
        }

        /** Entende "18h", "18:30", "às 7h", "amanhã 9h", "sexta 14h". */
        fun detectTime(text: String, now: Long): Long? {
            val n = Search.normalize(text)
            val m = Regex("(?:as\\s*)?\\b(\\d{1,2})\\s*(?:h|:|hrs?)\\s*(\\d{2})?\\b").find(n) ?: return null
            val hour = m.groupValues[1].toInt()
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            if (hour > 23 || minute > 59) return null
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val weekdays = listOf("domingo", "segunda", "terca", "quarta", "quinta", "sexta", "sabado")
            val wd = weekdays.indexOfFirst { n.contains(it) }
            when {
                n.contains("amanha") -> cal.add(Calendar.DAY_OF_YEAR, 1)
                wd >= 0 -> {
                    val target = wd + 1 // Calendar.SUNDAY == 1
                    var diff = target - cal.get(Calendar.DAY_OF_WEEK)
                    if (diff < 0 || (diff == 0 && cal.timeInMillis < now)) diff += 7
                    cal.add(Calendar.DAY_OF_YEAR, diff)
                }
                cal.timeInMillis < now -> cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }

        private val placeWords = "biblioteca|bloco|sala|lab|laboratorio|laboratório|cantina|ru|restaurante universitário|restaurante|auditório|auditorio|quadra|ginásio|ginasio|prédio|predio|campus|pátio|patio|coordenação|coordenacao|portaria|estacionamento|centro acadêmico|centro academico|terminal|metrô|metro|estação|estacao|reitoria|cafeteria"

        fun detectLocation(text: String): String? {
            val r = Regex("(?i)\\b(?:na|no|em|da|do|perto d[aoe])\\s+((?:$placeWords)\\b[^,.;!?\\n]{0,28})")
            val raw = r.find(text)?.groupValues?.get(1)?.trim() ?: return null
            val cleaned = raw.split(Regex("(?i)\\s+(?:às|as|amanhã|amanha|hoje|com|que|pra|para|e|tem|alguém|alguem)\\s+")).first().trim()
            return cleaned.replaceFirstChar { it.titlecase(Locale.forLanguageTag("pt-BR")) }
        }

        fun detectRoute(text: String): Pair<String, String>? {
            val r = Regex("(?i)\\b(?:saindo\\s+|sai\\s+|partindo\\s+)?(?:do|da|de)\\s+([\\p{L}0-9 ]{2,30}?)\\s+(?:para|pro|pra|até|ate|rumo a[o]?)\\s+(?:o\\s+|a\\s+)?([\\p{L}0-9 ]{2,30}?)(?=\\s+(?:às|as|amanhã|amanha|hoje|com|tenho|\\d)|[,.;!?\\n]|$)")
            val m = r.find(text) ?: return null
            return placeCase(m.groupValues[1]) to placeCase(m.groupValues[2])
        }

        private val lowerWords = setOf("de", "da", "do", "das", "dos", "e")

        /** "terminal norte" -> "Terminal Norte"; mantém conectivos em minúsculas. */
        fun placeCase(s: String): String = s.trim().split(Regex("\\s+")).mapIndexed { i, w ->
            if (i > 0 && w.lowercase() in lowerWords) w.lowercase() else w.replaceFirstChar { it.titlecase(Locale.forLanguageTag("pt-BR")) }
        }.joinToString(" ")

        fun detectTags(text: String): List<String> {
            val n = Search.normalize(text)
            return subjects.filter { n.contains(Search.normalize(it)) }.distinct().take(4)
        }

        private fun sentenceCase(s: String) = s.trim().replaceFirstChar { it.titlecase(Locale.forLanguageTag("pt-BR")) }

        private fun stripGreeting(s: String) =
            s.replace(Regex("(?i)^\\s*(oi+|olá|ola|e a[ií]|galera|gente|pessoal|bom dia|boa tarde|boa noite)[,!.\\s]+"), "")
                .replace(Regex("(?i)^\\s*(galera|gente|pessoal)[,!.\\s]+"), "")

        fun makeTitle(kind: ItemKind, text: String, tags: List<String>, route: Pair<String, String>?): String {
            if (kind == ItemKind.RIDE && route != null) return "Carona ${route.first} → ${route.second}"
            if (kind == ItemKind.SQUAD && tags.isNotEmpty()) return "Squad de ${tags.first()}"
            val first = stripGreeting(text).split(Regex("[.!?\\n]")).firstOrNull { it.isNotBlank() }?.trim().orEmpty()
            val cut = if (first.length <= 56) first else first.take(56).substringBeforeLast(' ') + "…"
            return sentenceCase(cut.ifBlank { kind.label })
        }

        fun parse(rough: String, now: Long): ItemDraft {
            val text = rough.trim()
            val kind = detectKind(text)
            val tags = detectTags(text)
            val route = if (kind == ItemKind.RIDE) detectRoute(text) else null
            val time = detectTime(text, now)
            val description = sentenceCase(stripGreeting(text)).let { if (it.endsWith('.') || it.endsWith('!') || it.endsWith('?')) it else "$it." }
            return ItemDraft(
                kind = kind,
                title = makeTitle(kind, text, tags, route),
                description = description,
                location = detectLocation(text) ?: route?.first.orEmpty(),
                tags = tags,
                urgency = detectUrgency(text),
                startsAt = if (kind in setOf(ItemKind.RIDE, ItemKind.EVENT, ItemKind.SQUAD)) time ?: 0L else 0L,
                capacity = detectCapacity(text) ?: when (kind) {
                    ItemKind.RIDE -> 3; ItemKind.SQUAD -> 5; else -> 0
                },
                price = if (kind == ItemKind.MARKET || kind == ItemKind.RIDE) detectPrice(text) ?: 0.0 else 0.0,
                origin = route?.first.orEmpty(),
                destination = route?.second.orEmpty(),
            )
        }

        fun answer(question: String, items: List<CampusItem>, now: Long): AiAnswer {
            val open = items.filter { it.isOpen }
            val n = Search.normalize(question)
            val kindAsked = when {
                n.contains("carona") -> ItemKind.RIDE
                n.contains("evento") || n.contains("festa") || n.contains("rolando") -> ItemKind.EVENT
                n.contains("squad") || n.contains("grupo de estudo") || n.contains("estudar") -> ItemKind.SQUAD
                n.contains("vend") || n.contains("comprar") || n.contains("mercado") -> ItemKind.MARKET
                n.contains("perdi") || n.contains("achad") -> ItemKind.LOST_FOUND
                else -> null
            }
            var hits = Search.rank(open, question)
            if (kindAsked != null) {
                val ofKind = open.filter { it.kind == kindAsked }
                val focused = hits.filter { it.kind == kindAsked }
                hits = focused.ifEmpty { if (hits.isEmpty()) ofKind.sortedBy { if (it.startsAt > 0) it.startsAt else Long.MAX_VALUE } else hits }
            }
            if (n.contains("urgente") || n.contains("ajudar") || n.contains("como posso")) {
                hits = (open.filter { it.kind == ItemKind.REQUEST }.sortedByDescending { it.urgency.ordinal } + hits).distinctBy { it.id }
            }
            val top = hits.take(3)
            if (top.isEmpty()) {
                return AiAnswer(
                    "Ainda não encontrei nada sobre isso no campus. Posso transformar sua pergunta em uma publicação — " +
                        "quem puder ajudar recebe e te chama no chat. 😉",
                    suggestPost = true,
                )
            }
            val intro = when (kindAsked) {
                ItemKind.RIDE -> "Achei ${top.size} carona${if (top.size > 1) "s" else ""} que combina${if (top.size > 1) "m" else ""} com você:"
                ItemKind.EVENT -> "Olha o que está rolando no campus:"
                ItemKind.SQUAD -> "Esses squads ainda têm vaga:"
                ItemKind.MARKET -> "Encontrei isso no mercado do campus:"
                ItemKind.LOST_FOUND -> "Veja se é algum destes achados:"
                else -> "Encontrei ${top.size} ${if (top.size > 1) "opções" else "opção"} no campus:"
            }
            val hint = top.firstOrNull { it.startsAt > now }?.let { "\nA mais próxima começa às ${java.text.SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(java.util.Date(it.startsAt))}." }.orEmpty()
            return AiAnswer("$intro$hint", top.map { it.id })
        }

        fun quickReplies(thread: ChatThread, history: List<ChatMessage>, myId: String): List<String> {
            val lastOther = history.lastOrNull { it.senderId != myId }?.text.orEmpty()
            val base = when (thread.itemKind) {
                ItemKind.REQUEST -> listOf("Posso te ajudar agora!", "Qual horário fica bom?", "Te encontro onde?")
                ItemKind.OFFER -> listOf("Ainda está disponível?", "Posso buscar hoje?", "Muito obrigado! 🙏")
                ItemKind.RIDE -> listOf("Onde é o ponto de encontro?", "Posso levar mochila?", "Combinado, valeu! 🚗")
                ItemKind.SQUAD -> listOf("Qual material a gente usa?", "Topo começar mais cedo", "Bora! 📚")
                ItemKind.MARKET -> listOf("Ainda está à venda?", "Aceita fazer por menos?", "Consigo retirar amanhã")
                ItemKind.EVENT -> listOf("Precisa levar algo?", "Posso levar um amigo?", "Tô dentro! 🎉")
                ItemKind.LOST_FOUND -> listOf("Acho que é meu!", "Onde posso retirar?", "Posso descrever o objeto")
            }
            return if (lastOther.contains('?')) listOf("Sim, combinado!") + base.take(2) else base
        }
    }
}

package br.com.conectacampus.model

import java.text.Normalizer

object DraftValidator {
    fun validate(d: ItemDraft): String? = when {
        d.title.trim().length < 5 -> "O título precisa ter pelo menos 5 caracteres."
        d.description.trim().length < 15 -> "Conte um pouco mais: pelo menos 15 caracteres."
        d.kind == ItemKind.RIDE && (d.origin.isBlank() || d.destination.isBlank()) -> "Informe origem e destino da carona."
        d.kind == ItemKind.RIDE && d.capacity !in 1..8 -> "A carona precisa de 1 a 8 vagas."
        d.kind == ItemKind.RIDE && d.startsAt <= 0 -> "Escolha o horário de saída."
        d.kind == ItemKind.SQUAD && d.capacity !in 2..30 -> "O squad precisa de 2 a 30 vagas."
        d.kind == ItemKind.EVENT && d.startsAt <= 0 -> "Escolha quando o evento começa."
        d.kind == ItemKind.MARKET && d.price < 0 -> "O preço não pode ser negativo."
        d.kind != ItemKind.RIDE && d.location.isBlank() -> "Informe o local (prédio, sala, campus…)."
        else -> null
    }
}

/** Pontuação de reputação. Ajudar vale mais do que pedir. */
object Karma {
    const val PUBLISH = 5
    const val JOIN = 10
    const val RESOLVED = 20
    const val FOCUS_PER_25_MIN = 15
}

data class Badge(val emoji: String, val title: String, val description: String, val unlocked: Boolean)

object Badges {
    fun of(profile: Profile, mine: List<CampusItem>, joinedCount: Int, chats: Int): List<Badge> = listOf(
        Badge("🚀", "Primeiro passo", "Publicou algo no campus", mine.isNotEmpty()),
        Badge("🫶", "Mão amiga", "Ajudou 3 pessoas", profile.helped >= 3 || joinedCount >= 3),
        Badge("🚗", "Carona amiga", "Ofereceu uma carona", mine.any { it.kind == ItemKind.RIDE }),
        Badge("🧠", "Mente focada", "120 min em modo foco", profile.focusMinutes >= 120),
        Badge("🎁", "Desapego", "Doou algo no mercado", mine.any { it.kind == ItemKind.MARKET && it.price == 0.0 } || mine.any { it.kind == ItemKind.OFFER }),
        Badge("📚", "Líder de squad", "Criou um squad de estudo", mine.any { it.kind == ItemKind.SQUAD }),
        Badge("💬", "Conector", "Conversou com 3 pessoas", chats >= 3),
        Badge("🔥", "Em chamas", "Sequência de 5 dias", profile.streak >= 5),
        Badge("👑", "Lenda", "Chegou a 700 de karma", profile.karma >= 700),
    )
}

/** Busca tolerante a acentos e maiúsculas, com pontuação simples de relevância. */
object Search {
    fun normalize(s: String): String = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")

    private val stopWords = setOf(
        "a", "o", "e", "de", "da", "do", "das", "dos", "um", "uma", "para", "pra", "com", "no", "na", "em",
        "que", "eu", "me", "tem", "alguem", "algum", "alguma", "quero", "preciso", "procuro", "hoje", "por",
        "favor", "como", "onde", "qual", "quais", "ha", "ai", "isso", "esse", "essa", "meu", "minha", "se",
    )

    fun tokens(query: String): List<String> =
        normalize(query).split(Regex("[^a-z0-9]+")).filter { it.length > 1 && it !in stopWords }

    fun score(item: CampusItem, query: String): Int {
        val t = tokens(query)
        if (t.isEmpty()) return 0
        val title = normalize(item.title)
        val body = normalize(listOf(item.description, item.location, item.origin, item.destination, item.authorName, item.kind.label, item.kind.plural).joinToString(" "))
        val tags = item.tags.map(::normalize)
        return t.sumOf { tok ->
            val stem = tok.take(5)
            (if (title.contains(stem)) 5 else 0) +
                (if (tags.any { it.contains(stem) }) 4 else 0) +
                (if (body.contains(stem)) 2 else 0)
        }
    }

    fun rank(items: List<CampusItem>, query: String): List<CampusItem> =
        items.map { it to score(it, query) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }
}

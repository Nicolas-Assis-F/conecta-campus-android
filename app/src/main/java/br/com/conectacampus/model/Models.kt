package br.com.conectacampus.model

/**
 * Tudo o que circula no campus é um [CampusItem]: um pedido de ajuda, uma carona,
 * um squad de estudo, um anúncio, um evento ou um achado. Um único modelo com campos
 * opcionais por tipo mantém o banco simples, a busca unificada e a IA com um só contexto.
 */
data class CampusItem(
    val id: String = "",
    val kind: ItemKind = ItemKind.REQUEST,
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val status: ItemStatus = ItemStatus.OPEN,
    val urgency: Urgency = Urgency.NORMAL,
    /** Saída da carona, início do evento ou da sessão do squad. 0 = sem horário. */
    val startsAt: Long = 0L,
    /** Vagas da carona ou do squad, lotação do evento. 0 = ilimitado. */
    val capacity: Int = 0,
    /** Preço em reais no mercado. 0 = doação / gratuito. */
    val price: Double = 0.0,
    val origin: String = "",
    val destination: String = "",
    /** uid -> nome de quem entrou, reservou, confirmou presença ou se ofereceu. */
    val participants: Map<String, String> = emptyMap(),
) {
    val isOpen: Boolean get() = status == ItemStatus.OPEN
    val spotsLeft: Int get() = if (capacity <= 0) Int.MAX_VALUE else (capacity - participants.size).coerceAtLeast(0)
    val isFull: Boolean get() = capacity > 0 && participants.size >= capacity
}

enum class ItemKind(
    val label: String,
    val plural: String,
    val emoji: String,
    val action: String,
    val joinedLabel: String,
) {
    REQUEST("Pedido de ajuda", "Pedidos", "🙋", "Eu ajudo", "Você se ofereceu"),
    OFFER("Oferta", "Ofertas", "🤝", "Quero", "Você pediu"),
    RIDE("Carona", "Caronas", "🚗", "Reservar vaga", "Vaga reservada"),
    SQUAD("Squad de estudo", "Squads", "📚", "Entrar no squad", "Você está no squad"),
    MARKET("Mercado", "Mercado", "🛍️", "Tenho interesse", "Interesse enviado"),
    EVENT("Evento", "Eventos", "🎉", "Vou!", "Presença confirmada"),
    LOST_FOUND("Achados e perdidos", "Achados", "🔎", "É meu / vi isso", "Você respondeu");

    companion object {
        fun from(value: String?): ItemKind = entries.find { it.name == value } ?: REQUEST
    }
}

enum class ItemStatus { OPEN, DONE;
    companion object { fun from(v: String?) = entries.find { it.name == v } ?: OPEN }
}

enum class Urgency(val label: String) {
    NORMAL("Normal"), SOON("Hoje"), NOW("Urgente");
    companion object { fun from(v: String?) = entries.find { it.name == v } ?: NORMAL }
}

data class CampusUser(
    val uid: String,
    val name: String,
    val email: String,
    val isDemo: Boolean = false,
) {
    val firstName: String get() = name.trim().substringBefore(' ').ifBlank { "estudante" }
}

/** Perfil público: aparece no ranking, nos cards e no chat. */
data class Profile(
    val uid: String = "",
    val name: String = "",
    val course: String = "",
    val karma: Int = 0,
    val helped: Int = 0,
    val focusMinutes: Int = 0,
    val streak: Int = 0,
    /** Só preenchida no perfil da própria pessoa (fica em área privada no banco). */
    val birthDate: Long = 0L,
    val studentVerified: Boolean = false,
    val driverStatus: DriverStatus = DriverStatus.NONE,
    val cnhCategory: String = "",
    val vehicle: Vehicle = Vehicle(),
    val ratingSum: Int = 0,
    val ratingCount: Int = 0,
) {
    val level: Level get() = Level.of(karma)
    val trust: TrustLevel get() = when {
        studentVerified && driverStatus == DriverStatus.APPROVED -> TrustLevel.DRIVER
        studentVerified -> TrustLevel.STUDENT
        else -> TrustLevel.BASIC
    }
    val isDriver: Boolean get() = driverStatus == DriverStatus.APPROVED
    val rating: Double? get() = if (ratingCount > 0) ratingSum.toDouble() / ratingCount else null
}

enum class Level(val title: String, val minKarma: Int, val emoji: String) {
    FRESHMAN("Calouro", 0, "🌱"),
    VETERAN("Veterano", 100, "⚡"),
    MENTOR("Mentor", 300, "🔥"),
    LEGEND("Lenda do campus", 700, "👑");

    val next: Level? get() = entries.getOrNull(ordinal + 1)

    /** Progresso de 0 a 1 até o próximo nível. */
    fun progress(karma: Int): Float {
        val n = next ?: return 1f
        return ((karma - minKarma).toFloat() / (n.minKarma - minKarma)).coerceIn(0f, 1f)
    }

    companion object {
        fun of(karma: Int): Level = entries.last { karma >= it.minKarma }
    }
}

data class ChatThread(
    val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val itemKind: ItemKind = ItemKind.REQUEST,
    val otherId: String = "",
    val otherName: String = "",
    val lastMessage: String = "",
    val updatedAt: Long = 0L,
    val unread: Int = 0,
)

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val sentAt: Long = 0L,
)

data class Notice(
    val id: String = "",
    val icon: String = "🔔",
    val title: String = "",
    val body: String = "",
    val itemId: String = "",
    val createdAt: Long = 0L,
    val read: Boolean = false,
)

/** Rascunho editado no compositor (manual ou preenchido pela IA). */
data class ItemDraft(
    val kind: ItemKind = ItemKind.REQUEST,
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val tags: List<String> = emptyList(),
    val urgency: Urgency = Urgency.NORMAL,
    val startsAt: Long = 0L,
    val capacity: Int = 0,
    val price: Double = 0.0,
    val origin: String = "",
    val destination: String = "",
)

fun CampusItem.toDraft() = ItemDraft(kind, title, description, location, tags, urgency, startsAt, capacity, price, origin, destination)

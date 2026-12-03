package br.com.conectacampus.ui

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemKind
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Format {
    private val br = Locale.forLanguageTag("pt-BR")

    fun ago(ts: Long, now: Long = System.currentTimeMillis()): String {
        if (ts <= 0) return "agora"
        val m = (now - ts) / 60_000
        return when {
            m < 1 -> "agora"
            m < 60 -> "há $m min"
            m < 60 * 24 -> "há ${m / 60} h"
            m < 60 * 24 * 7 -> "há ${m / 1440} d"
            else -> SimpleDateFormat("dd/MM", br).format(Date(ts))
        }
    }

    /** "em 12 min", "hoje 19:00", "amanhã 14:00", "sex 09:00". */
    fun whenLabel(ts: Long, now: Long = System.currentTimeMillis()): String {
        if (ts <= 0) return ""
        val diff = ts - now
        val hm = SimpleDateFormat("HH:mm", br).format(Date(ts))
        return when {
            diff < -60 * 60_000 -> "encerrado"
            diff < 0 -> "agora"
            diff < 60 * 60_000 -> "em ${diff / 60_000 + 1} min"
            sameDay(ts, now) -> "hoje $hm"
            sameDay(ts, now + 86_400_000) -> "amanhã $hm"
            diff < 6 * 86_400_000 -> SimpleDateFormat("EEE", br).format(Date(ts)).trimEnd('.') + " $hm"
            else -> SimpleDateFormat("dd/MM HH:mm", br).format(Date(ts))
        }
    }

    fun clock(ts: Long): String = SimpleDateFormat("HH:mm", br).format(Date(ts))
    fun fullDate(ts: Long): String = SimpleDateFormat("EEEE, dd 'de' MMMM 'às' HH:mm", br).format(Date(ts)).replaceFirstChar { it.uppercase() }

    fun date(ts: Long): String = SimpleDateFormat("dd/MM/yyyy", br).format(Date(ts))

    fun sameDay(a: Long, b: Long): Boolean {
        val ca = Calendar.getInstance().apply { timeInMillis = a }
        val cb = Calendar.getInstance().apply { timeInMillis = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun money(v: Double): String = NumberFormat.getCurrencyInstance(br).format(v).replace(" ", " ")

    fun price(item: CampusItem): String? = when (item.kind) {
        ItemKind.MARKET -> if (item.price <= 0) "Doação" else money(item.price)
        ItemKind.RIDE -> if (item.price <= 0) "Grátis" else "${money(item.price)}/vaga"
        else -> null
    }

    fun spots(item: CampusItem): String? = when {
        item.capacity <= 0 -> null
        item.isFull -> "Lotado"
        item.spotsLeft == 1 -> "1 vaga"
        else -> "${item.spotsLeft} vagas"
    }

    fun initials(name: String): String =
        name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts ->
            when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts[0].take(2)
                else -> "${parts.first().first()}${parts.last().first()}"
            }
        }.uppercase()
}

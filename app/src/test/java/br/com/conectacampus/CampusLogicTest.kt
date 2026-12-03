package br.com.conectacampus

import br.com.conectacampus.ai.LocalAi
import br.com.conectacampus.data.CampusRepository
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.DraftValidator
import br.com.conectacampus.model.ItemDraft
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Level
import br.com.conectacampus.model.Search
import br.com.conectacampus.model.Urgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CampusLogicTest {
    // Segunda-feira, 10:00
    private val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 7, 10, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

    @Test fun `ia entende carona com rota horario vagas e preco`() {
        val d = LocalAi.parse("saindo do Terminal Norte para o Campus Centro amanhã 7h, tenho 3 vagas, 5 reais cada", now)
        assertEquals(ItemKind.RIDE, d.kind)
        assertEquals("Terminal Norte", d.origin)
        assertEquals("Campus Centro", d.destination)
        assertEquals(3, d.capacity)
        assertEquals(5.0, d.price, 0.01)
        val cal = Calendar.getInstance().apply { timeInMillis = d.startsAt }
        assertEquals(8, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals("Carona Terminal Norte → Campus Centro", d.title)
        assertNull(DraftValidator.validate(d))
    }

    @Test fun `ia detecta mercado com preco`() {
        val d = LocalAi.parse("Vendo calculadora HP 12C por R$ 150, retiro na biblioteca", now)
        assertEquals(ItemKind.MARKET, d.kind)
        assertEquals(150.0, d.price, 0.01)
        assertTrue(d.tags.contains("calculadora"))
        assertTrue(d.location.startsWith("Biblioteca"))
    }

    @Test fun `ia detecta doacao como oferta`() {
        assertEquals(ItemKind.OFFER, LocalAi.parse("Estou doando livros de cálculo de graça", now).kind)
    }

    @Test fun `ia detecta urgencia e achados`() {
        val d = LocalAi.parse("Socorro, perdi minha chave no RU agora", now)
        assertEquals(ItemKind.LOST_FOUND, d.kind)
        assertEquals(Urgency.NOW, d.urgency)
    }

    @Test fun `ia detecta squad e dia da semana`() {
        val d = LocalAi.parse("Bora montar grupo de estudo de anatomia sexta 14h na biblioteca, 6 pessoas", now)
        assertEquals(ItemKind.SQUAD, d.kind)
        assertEquals(6, d.capacity)
        val cal = Calendar.getInstance().apply { timeInMillis = d.startsAt }
        assertEquals(Calendar.FRIDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals("Squad de anatomia", d.title)
    }

    @Test fun `horario que ja passou vai para amanha`() {
        val ts = LocalAi.detectTime("às 8h", now)!!
        assertTrue(ts > now)
    }

    @Test fun `busca ignora acentos e maiusculas`() {
        val item = CampusItem(id = "1", title = "Revisão de Cálculo", description = "Limites e derivadas", tags = listOf("cálculo"))
        assertTrue(Search.score(item, "CALCULO") > 0)
        assertTrue(Search.score(item, "revisao") > 0)
        assertEquals(0, Search.score(item, "anatomia"))
    }

    @Test fun `copiloto recomenda caronas e sugere publicar quando nao acha`() {
        val ride = CampusItem(id = "r", kind = ItemKind.RIDE, title = "Carona Centro", origin = "Terminal", destination = "Centro", startsAt = now + 3_600_000)
        val a = LocalAi.answer("tem carona hoje?", listOf(ride), now)
        assertEquals(listOf("r"), a.itemIds)
        val none = LocalAi.answer("alguém tem violoncelo?", listOf(ride), now)
        assertTrue(none.suggestPost)
    }

    @Test fun `validacao exige dados da carona`() {
        assertNotNull(DraftValidator.validate(ItemDraft(kind = ItemKind.RIDE, title = "Carona top", description = "Descrição longa o suficiente", capacity = 3)))
        assertNotNull(DraftValidator.validate(ItemDraft(title = "Oi")))
    }

    @Test fun `niveis e progresso`() {
        assertEquals(Level.FRESHMAN, Level.of(0))
        assertEquals(Level.VETERAN, Level.of(235))
        assertEquals(Level.LEGEND, Level.of(900))
        assertEquals(0.5f, Level.VETERAN.progress(200), 0.001f)
        assertEquals(1f, Level.LEGEND.progress(5000), 0.001f)
    }

    @Test fun `thread id e o mesmo nos dois sentidos`() {
        assertEquals(CampusRepository.threadId("i1", "a", "b"), CampusRepository.threadId("i1", "b", "a"))
    }

    @Test fun `vagas e lotacao`() {
        val full = CampusItem(capacity = 2, participants = mapOf("a" to "A", "b" to "B"))
        assertTrue(full.isFull)
        assertEquals(0, full.spotsLeft)
    }
}

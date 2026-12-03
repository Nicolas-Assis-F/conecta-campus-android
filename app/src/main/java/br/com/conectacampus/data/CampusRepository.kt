package br.com.conectacampus.data

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.DriverApplication
import br.com.conectacampus.model.ItemStatus
import br.com.conectacampus.model.Notice
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.ReportReason
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Fonte única de dados do app. As telas nunca sabem se estão falando com o Firebase
 * ou com o modo demonstração — só com esta interface.
 */
interface CampusRepository {
    val me: CampusUser
    val items: StateFlow<List<CampusItem>>
    val profiles: StateFlow<Map<String, Profile>>
    val favorites: StateFlow<Set<String>>
    val threads: StateFlow<List<ChatThread>>
    val notices: StateFlow<List<Notice>>
    /** Pessoas que eu bloqueei: somem do feed e não conseguem entrar nos meus posts. */
    val blocked: StateFlow<Set<String>>
    /** Caronas que eu já avaliei. */
    val ratedRides: StateFlow<Set<String>>

    fun messages(threadId: String): Flow<List<ChatMessage>>

    /** Cria ou atualiza. Devolve o id final. */
    suspend fun save(item: CampusItem): String
    suspend fun delete(item: CampusItem)
    suspend fun setStatus(item: CampusItem, status: ItemStatus)
    /** Entra/reserva/confirma presença e abre o chat com o autor. */
    suspend fun join(item: CampusItem): ChatThread
    suspend fun leave(item: CampusItem)
    suspend fun toggleFavorite(itemId: String)
    suspend fun openThread(item: CampusItem, otherId: String, otherName: String): ChatThread
    suspend fun send(thread: ChatThread, text: String)
    suspend fun markThreadRead(threadId: String)
    suspend fun addKarma(delta: Int, helped: Int = 0, focusMinutes: Int = 0)
    suspend fun updateProfile(name: String, course: String)
    suspend fun markNoticesRead()

    // ------------------------------------------------------------ segurança
    /** Data de nascimento: definida uma vez, não pode ser alterada pelo app. */
    suspend fun setBirthDate(birthDate: Long)
    /** Revalida o e-mail institucional e marca o perfil como estudante verificado. */
    suspend fun refreshStudentVerification(): Boolean
    /** Envia o cadastro de motorista. O perfil fica "em análise" até a aprovação. */
    suspend fun submitDriver(app: DriverApplication)
    suspend fun rate(item: CampusItem, stars: Int)
    suspend fun report(targetId: String, targetName: String, itemId: String, reason: ReportReason, details: String)
    suspend fun setBlocked(uid: String, blocked: Boolean)
    fun close()

    companion object {
        /** Id determinístico: o mesmo par de pessoas falando do mesmo item reutiliza a conversa. */
        fun threadId(itemId: String, a: String, b: String): String = listOf(a, b).sorted().joinToString("_", prefix = "${itemId}_")
    }
}

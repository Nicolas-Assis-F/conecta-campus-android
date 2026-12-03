package br.com.conectacampus.ai

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.ItemDraft

/** Resposta do copiloto: texto + itens do campus que ele recomenda abrir. */
data class AiAnswer(
    val text: String,
    val itemIds: List<String> = emptyList(),
    /** Quando nada atende, o copiloto sugere transformar a pergunta em publicação. */
    val suggestPost: Boolean = false,
)

/**
 * Copiloto do campus. Três superpoderes:
 *  1. [compose] transforma um texto bagunçado em uma publicação completa;
 *  2. [ask] responde perguntas usando o que está acontecendo no campus agora (RAG simples);
 *  3. [replies] sugere respostas rápidas no chat.
 */
interface CampusAi {
    val displayName: String
    val isRemote: Boolean
    suspend fun compose(rough: String, now: Long = System.currentTimeMillis()): ItemDraft
    suspend fun ask(question: String, items: List<CampusItem>, now: Long = System.currentTimeMillis()): AiAnswer
    suspend fun replies(thread: ChatThread, history: List<ChatMessage>, myId: String): List<String>
}

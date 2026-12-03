package br.com.conectacampus.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.conectacampus.BuildConfig
import br.com.conectacampus.ai.AiAnswer
import br.com.conectacampus.ai.CampusAi
import br.com.conectacampus.ai.GrokAi
import br.com.conectacampus.ai.LocalAi
import br.com.conectacampus.data.CampusRepository
import br.com.conectacampus.data.DemoRepository
import br.com.conectacampus.data.FirebaseRepository
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.DraftValidator
import br.com.conectacampus.model.DriverApplication
import br.com.conectacampus.model.ItemDraft
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.ItemStatus
import br.com.conectacampus.model.Karma
import br.com.conectacampus.model.Notice
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.ReportReason
import br.com.conectacampus.model.Safety
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class AuthState(val loading: Boolean = false, val error: String? = null)

data class CopilotMessage(val fromUser: Boolean, val text: String, val itemIds: List<String> = emptyList(), val suggestPost: Boolean = false)

data class FocusState(val running: Boolean = false, val endsAt: Long = 0L, val minutes: Int = 25, val sessionsToday: Int = 0)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("conecta", Context.MODE_PRIVATE)

    val firebaseConfigured = BuildConfig.FIREBASE_CONFIGURED
    val ai: CampusAi = BuildConfig.XAI_API_KEY.takeIf { it.isNotBlank() }?.let { GrokAi(it, BuildConfig.XAI_MODEL) } ?: LocalAi()

    private val auth: FirebaseAuth? = if (firebaseConfigured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null

    private val _repo = MutableStateFlow<CampusRepository?>(null)
    val repo: StateFlow<CampusRepository?> = _repo.asStateFlow()

    private val _theme = MutableStateFlow(ThemeMode.valueOf(prefs.getString("theme", ThemeMode.DARK.name)!!))
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    private val _onboarded = MutableStateFlow(prefs.getBoolean("onboarded", false))
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    private val _auth = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _auth.asStateFlow()

    private val _toasts = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toasts: SharedFlow<String> = _toasts

    private val _copilot = MutableStateFlow(
        listOf(CopilotMessage(false, "Oi! Sou o Copiloto do campus ✨\nPergunte sobre caronas, squads, eventos ou o que você precisa — eu procuro no campus agora.")),
    )
    val copilot: StateFlow<List<CopilotMessage>> = _copilot.asStateFlow()
    private val _copilotBusy = MutableStateFlow(false)
    val copilotBusy: StateFlow<Boolean> = _copilotBusy.asStateFlow()

    private val _focus = MutableStateFlow(FocusState())
    val focus: StateFlow<FocusState> = _focus.asStateFlow()
    private var focusJob: Job? = null

    val blocked: StateFlow<Set<String>> = _repo.flatMapLatest { it?.blocked ?: flowOf(emptySet()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val ratedRides: StateFlow<Set<String>> = _repo.flatMapLatest { it?.ratedRides ?: flowOf(emptySet()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Publicações de quem eu bloqueei somem do feed, da busca e do Copiloto. */
    val items: StateFlow<List<CampusItem>> = _repo.flatMapLatest { it?.items ?: flowOf(emptyList()) }
        .combine(blocked) { list, b -> if (b.isEmpty()) list else list.filterNot { it.authorId in b } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val profiles: StateFlow<Map<String, Profile>> = _repo.flatMapLatest { it?.profiles ?: flowOf(emptyMap()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val favorites: StateFlow<Set<String>> = _repo.flatMapLatest { it?.favorites ?: flowOf(emptySet()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    val threads: StateFlow<List<ChatThread>> = _repo.flatMapLatest { it?.threads ?: flowOf(emptyList()) }
        .combine(blocked) { list, b -> list.filterNot { it.otherId in b } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notices: StateFlow<List<Notice>> = _repo.flatMapLatest { it?.notices ?: flowOf(emptyList()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val me: CampusUser? get() = _repo.value?.me
    private fun myProfile(): Profile = me?.let { profiles.value[it.uid] ?: Profile(it.uid, it.name) } ?: Profile()

    init {
        auth?.currentUser?.let { u ->
            startSession(CampusUser(u.uid, u.displayName ?: u.email?.substringBefore('@').orEmpty(), u.email.orEmpty()))
        }
    }

    fun messages(threadId: String): Flow<List<ChatMessage>> = _repo.value?.messages(threadId) ?: emptyFlow()

    // ------------------------------------------------------------ settings

    fun setTheme(mode: ThemeMode) {
        _theme.value = mode
        prefs.edit().putString("theme", mode.name).apply()
    }

    fun finishOnboarding() {
        _onboarded.value = true
        prefs.edit().putBoolean("onboarded", true).apply()
    }

    // ---------------------------------------------------------------- auth

    fun login(email: String, password: String) {
        val a = auth ?: return authError("Firebase não configurado. Use o modo demonstração.")
        if (email.isBlank() || password.isBlank()) return authError("Preencha e-mail e senha.")
        _auth.value = AuthState(loading = true)
        a.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { r ->
                val u = r.user ?: return@addOnSuccessListener authError("Usuário não encontrado.")
                startSession(CampusUser(u.uid, u.displayName ?: email.substringBefore('@'), u.email.orEmpty()))
            }
            .addOnFailureListener { authError(authMessage(it)) }
    }

    fun register(name: String, email: String, password: String, course: String) {
        val a = auth ?: return authError("Firebase não configurado. Use o modo demonstração.")
        when {
            name.trim().length < 3 -> return authError("Digite seu nome completo.")
            !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim()) -> return authError("Digite um e-mail válido.")
            password.length < 6 -> return authError("A senha precisa ter pelo menos 6 caracteres.")
        }
        _auth.value = AuthState(loading = true)
        a.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { r ->
                val u = r.user ?: return@addOnSuccessListener authError("Falha ao criar a conta.")
                val clean = name.trim()
                u.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(clean).build())
                u.sendEmailVerification()
                startSession(CampusUser(u.uid, clean, email.trim()))
                viewModelScope.launch {
                    runCatching { _repo.value?.updateProfile(clean, course.trim()) }
                    _toasts.emit("Bem-vindo, ${clean.substringBefore(' ')}! Confirme o link que enviamos ao seu e-mail 📩")
                }
            }
            .addOnFailureListener { authError(authMessage(it)) }
    }

    fun resetPassword(email: String) {
        val a = auth ?: return authError("Firebase não configurado.")
        if (!email.contains('@')) return authError("Digite seu e-mail para recuperar a senha.")
        a.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { toast("Enviamos um link de recuperação para $email") }
            .addOnFailureListener { authError(authMessage(it)) }
    }

    fun enterDemo() = startSession(null)

    private fun startSession(user: CampusUser?) {
        _repo.value?.close()
        _repo.value = if (user == null) DemoRepository() else FirebaseRepository(user)
        _auth.value = AuthState()
        finishOnboarding()
    }

    fun logout() {
        _repo.value?.close()
        _repo.value = null
        auth?.signOut()
        focusJob?.cancel()
        _focus.value = FocusState()
    }

    private fun authError(msg: String) { _auth.value = AuthState(error = msg) }
    fun clearAuthError() { _auth.update { it.copy(error = null) } }

    private fun authMessage(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException -> "Este e-mail já está cadastrado."
        is FirebaseAuthWeakPasswordException -> "Senha fraca. Use pelo menos 6 caracteres."
        is FirebaseAuthInvalidCredentialsException -> "E-mail ou senha inválidos."
        is FirebaseNetworkException -> "Sem conexão com a internet."
        else -> e.localizedMessage ?: "Falha na autenticação."
    }

    // --------------------------------------------------------------- items

    private fun toast(msg: String) { _toasts.tryEmit(msg) }

    private fun launchSafe(block: suspend (CampusRepository) -> Unit) {
        val r = _repo.value ?: return
        viewModelScope.launch {
            try { block(r) } catch (e: Exception) { toast("Ops: ${e.localizedMessage ?: "algo deu errado"}") }
        }
    }

    /** Valida e publica. Devolve a mensagem de erro, ou null em caso de sucesso. */
    fun publish(draft: ItemDraft, editing: CampusItem?): String? {
        DraftValidator.validate(draft)?.let { return it }
        Safety.publishBlock(draft.kind, myProfile())?.let { return it }
        val r = _repo.value ?: return "Sessão expirada."
        val item = CampusItem(
            id = editing?.id.orEmpty(),
            kind = draft.kind,
            authorId = r.me.uid,
            authorName = profiles.value[r.me.uid]?.name?.ifBlank { null } ?: r.me.name,
            title = draft.title.trim(),
            description = draft.description.trim(),
            location = draft.location.trim().ifBlank { draft.origin.trim() },
            tags = draft.tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(5),
            createdAt = editing?.createdAt ?: 0L,
            status = editing?.status ?: ItemStatus.OPEN,
            urgency = draft.urgency,
            startsAt = draft.startsAt,
            capacity = draft.capacity,
            price = draft.price,
            origin = draft.origin.trim(),
            destination = draft.destination.trim(),
            participants = editing?.participants.orEmpty(),
        )
        launchSafe {
            it.save(item)
            if (editing == null) {
                it.addKarma(Karma.PUBLISH)
                toast("Publicado! +${Karma.PUBLISH} karma ✨")
            } else toast("Publicação atualizada")
        }
        return null
    }

    fun delete(item: CampusItem) = launchSafe { it.delete(item); toast("Publicação excluída") }

    fun setDone(item: CampusItem, done: Boolean) = launchSafe {
        it.setStatus(item, if (done) ItemStatus.DONE else ItemStatus.OPEN)
        if (done) {
            it.addKarma(Karma.RESOLVED)
            toast("Resolvido! +${Karma.RESOLVED} karma 🏆")
        } else toast("Publicação reaberta")
    }

    fun join(item: CampusItem, onThread: (ChatThread) -> Unit) = launchSafe {
        if (item.isFull) { toast("Ops, não há mais vagas."); return@launchSafe }
        Safety.joinBlock(item, myProfile(), profiles.value[item.authorId], item.authorId in blocked.value)?.let { msg -> toast(msg); return@launchSafe }
        val t = it.join(item)
        it.addKarma(Karma.JOIN, helped = if (item.kind == ItemKind.REQUEST || item.kind == ItemKind.LOST_FOUND) 1 else 0)
        toast("${item.kind.joinedLabel}! +${Karma.JOIN} karma")
        onThread(t)
    }

    fun leave(item: CampusItem) = launchSafe { it.leave(item); toast("Você saiu") }

    fun toggleFavorite(id: String) = launchSafe { it.toggleFavorite(id) }

    fun openChat(item: CampusItem, otherId: String, otherName: String, onThread: (ChatThread) -> Unit) = launchSafe {
        onThread(it.openThread(item, otherId, otherName))
    }

    fun send(thread: ChatThread, text: String) = launchSafe { it.send(thread, text) }
    fun markRead(threadId: String) = launchSafe { it.markThreadRead(threadId) }
    fun markNoticesRead() = launchSafe { it.markNoticesRead() }
    fun updateProfile(name: String, course: String) = launchSafe { it.updateProfile(name.trim(), course.trim()); toast("Perfil atualizado") }

    // ------------------------------------------------------------ segurança

    fun setBirthDate(birth: Long) = launchSafe {
        if (birth >= System.currentTimeMillis()) { toast("Data de nascimento inválida."); return@launchSafe }
        it.setBirthDate(birth)
        toast("Data de nascimento salva · ${Safety.age(birth)} anos")
    }

    fun verifyStudent() = launchSafe {
        val email = it.me.email
        when {
            !Safety.isInstitutionalEmail(email) -> toast("Use um e-mail institucional (.edu.br) para se verificar.")
            it.refreshStudentVerification() -> toast("Estudante verificado! 🎓")
            else -> toast("Ainda não confirmado. Reenviamos o link para $email")
        }
    }

    /** Valida e envia o cadastro de motorista. Devolve o erro, ou null se foi enviado. */
    fun submitDriver(app: DriverApplication): String? {
        val r = _repo.value ?: return "Sessão expirada."
        Safety.validateDriver(app, myProfile().birthDate)?.let { return it }
        viewModelScope.launch {
            try { r.submitDriver(app); toast("Cadastro enviado para análise 🛡️") } catch (e: Exception) { toast("Não foi possível enviar: ${e.localizedMessage}") }
        }
        return null
    }

    fun rate(item: CampusItem, stars: Int) = launchSafe { it.rate(item, stars); toast("Obrigado pela avaliação! ${"★".repeat(stars)}") }

    fun report(targetId: String, targetName: String, itemId: String, reason: ReportReason, details: String, alsoBlock: Boolean) = launchSafe {
        it.report(targetId, targetName, itemId, reason, details)
        if (alsoBlock) it.setBlocked(targetId, true)
        toast(if (alsoBlock) "Denúncia enviada e pessoa bloqueada" else "Denúncia enviada. Obrigado por proteger o campus")
    }

    fun setBlocked(uid: String, blocked: Boolean) = launchSafe { it.setBlocked(uid, blocked); toast(if (blocked) "Pessoa bloqueada" else "Desbloqueado") }

    // ------------------------------------------------------------------ AI

    fun composeWithAi(rough: String, onDraft: (ItemDraft) -> Unit) {
        if (rough.isBlank()) return
        viewModelScope.launch { onDraft(ai.compose(rough)) }
    }

    fun askCopilot(question: String) {
        if (question.isBlank() || _copilotBusy.value) return
        _copilot.update { it + CopilotMessage(true, question.trim()) }
        _copilotBusy.value = true
        viewModelScope.launch {
            val a: AiAnswer = try { ai.ask(question, items.value) } catch (e: Exception) { AiAnswer("Não consegui responder agora: ${e.message}") }
            _copilot.update { it + CopilotMessage(false, a.text, a.itemIds, a.suggestPost) }
            _copilotBusy.value = false
        }
    }

    fun clearCopilot() { _copilot.update { it.take(1) } }

    fun suggestReplies(thread: ChatThread, history: List<ChatMessage>, onResult: (List<String>) -> Unit) {
        val myId = me?.uid ?: return
        viewModelScope.launch { onResult(runCatching { ai.replies(thread, history, myId) }.getOrDefault(emptyList())) }
    }

    // --------------------------------------------------------------- focus

    fun startFocus(minutes: Int) {
        focusJob?.cancel()
        val ends = System.currentTimeMillis() + minutes * 60_000L
        _focus.update { it.copy(running = true, endsAt = ends, minutes = minutes) }
        focusJob = viewModelScope.launch {
            delay(minutes * 60_000L)
            val earned = (minutes / 25.0 * Karma.FOCUS_PER_25_MIN).toInt().coerceAtLeast(5)
            _repo.value?.runCatching { addKarma(earned, focusMinutes = minutes) }
            _focus.update { it.copy(running = false, endsAt = 0L, sessionsToday = it.sessionsToday + 1) }
            toast("Sessão de foco concluída! +$earned karma 🧠")
        }
    }

    fun stopFocus() {
        focusJob?.cancel()
        _focus.update { it.copy(running = false, endsAt = 0L) }
        toast("Sessão interrompida — sem karma desta vez")
    }

    override fun onCleared() {
        _repo.value?.close()
    }
}

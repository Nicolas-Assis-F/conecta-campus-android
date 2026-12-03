package br.com.conectacampus.data

import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.DriverApplication
import br.com.conectacampus.model.DriverStatus
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.ItemStatus
import br.com.conectacampus.model.Notice
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.ReportReason
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.model.Vehicle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Campus simulado e vivo: dados realistas, respostas automáticas no chat e um
 * pedido urgente que "chega" durante a apresentação. Funciona sem internet.
 */
class DemoRepository(private val now: Long = System.currentTimeMillis()) : CampusRepository {
    override val me = CampusUser(ME, "Alex Rocha", "alex@campus.edu", isDemo = true)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var seq = 0
    private fun newId(prefix: String) = "$prefix-${System.currentTimeMillis()}-${seq++}"

    private val _profiles = MutableStateFlow(seedProfiles().associateBy { it.uid })
    private val _items = MutableStateFlow(seedItems())
    private val _favorites = MutableStateFlow(setOf("i-anatomia", "i-hackathon"))
    private val _messages = MutableStateFlow(seedMessages())
    private val _threads = MutableStateFlow(seedThreads())
    private val _notices = MutableStateFlow(seedNotices())
    private val _blocked = MutableStateFlow<Set<String>>(emptySet())
    private val _rated = MutableStateFlow<Set<String>>(emptySet())

    override val items: StateFlow<List<CampusItem>> = _items
    override val profiles: StateFlow<Map<String, Profile>> = _profiles
    override val favorites: StateFlow<Set<String>> = _favorites
    override val threads: StateFlow<List<ChatThread>> = _threads
    override val notices: StateFlow<List<Notice>> = _notices
    override val blocked: StateFlow<Set<String>> = _blocked
    override val ratedRides: StateFlow<Set<String>> = _rated

    init {
        // Um pedido urgente aparece ao vivo — ótimo para demonstrar o "Agora no campus".
        scope.launch {
            delay(40_000)
            val t = System.currentTimeMillis()
            val item = CampusItem(
                id = "i-live-umbrella", kind = ItemKind.REQUEST, authorId = "ana", authorName = "Ana Clara",
                title = "Alguém com guarda-chuva saindo do Bloco C?",
                description = "Começou a chover forte e preciso chegar no ponto de ônibus em 10 minutos. Divido o caminho e pago um café! ☔",
                location = "Bloco C — saída principal", tags = listOf("guarda-chuva"), createdAt = t, urgency = Urgency.NOW,
            )
            _items.update { listOf(item) + it }
            notify("🙋", "Pedido urgente perto de você", "Ana Clara: ${item.title}", item.id)
        }
    }

    override fun messages(threadId: String): Flow<List<ChatMessage>> = _messages.map { it[threadId].orEmpty() }

    override suspend fun save(item: CampusItem): String {
        val id = item.id.ifBlank { newId("i") }
        val saved = item.copy(id = id, createdAt = item.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis())
        _items.update { list -> (listOf(saved) + list.filterNot { it.id == id }).sortedByDescending { it.createdAt } }
        return id
    }

    override suspend fun delete(item: CampusItem) {
        _items.update { list -> list.filterNot { it.id == item.id } }
        _favorites.update { it - item.id }
    }

    override suspend fun setStatus(item: CampusItem, status: ItemStatus) {
        _items.update { list -> list.map { if (it.id == item.id) it.copy(status = status) else it } }
    }

    override suspend fun join(item: CampusItem): ChatThread {
        _items.update { list -> list.map { if (it.id == item.id) it.copy(participants = it.participants + (me.uid to me.name)) else it } }
        val thread = openThread(item, item.authorId, item.authorName)
        val first = item.authorName.substringBefore(' ')
        val opener = when (item.kind) {
            ItemKind.REQUEST -> "Oi, $first! Vi seu pedido “${item.title}” e posso ajudar 🙌"
            ItemKind.RIDE -> "Oi, $first! Reservei uma vaga na sua carona 🚗"
            ItemKind.SQUAD -> "Oi, $first! Entrei no squad, bora estudar 📚"
            ItemKind.MARKET -> "Oi, $first! Tenho interesse em “${item.title}”."
            ItemKind.EVENT -> "Oi, $first! Confirmei presença no evento 🎉"
            ItemKind.OFFER -> "Oi, $first! Tenho interesse na sua oferta 🙏"
            ItemKind.LOST_FOUND -> "Oi, $first! Sobre “${item.title}”: acho que posso ajudar."
        }
        send(thread, opener)
        return thread
    }

    override suspend fun leave(item: CampusItem) {
        _items.update { list -> list.map { if (it.id == item.id) it.copy(participants = it.participants - me.uid) else it } }
    }

    override suspend fun toggleFavorite(itemId: String) {
        _favorites.update { if (itemId in it) it - itemId else it + itemId }
    }

    override suspend fun openThread(item: CampusItem, otherId: String, otherName: String): ChatThread {
        val id = CampusRepository.threadId(item.id, me.uid, otherId)
        _threads.value.find { it.id == id }?.let { return it }
        val thread = ChatThread(id, item.id, item.title, item.kind, otherId, otherName, "", System.currentTimeMillis())
        _threads.update { listOf(thread) + it }
        return thread
    }

    override suspend fun send(thread: ChatThread, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        append(thread.id, ChatMessage(newId("m"), me.uid, clean, System.currentTimeMillis()))
        // A outra pessoa "digita" e responde — o chat parece vivo na demonstração.
        scope.launch {
            delay(1_800)
            val reply = autoReply(thread, clean)
            append(thread.id, ChatMessage(newId("m"), thread.otherId, reply, System.currentTimeMillis()), incoming = true)
            notify("💬", thread.otherName, reply, thread.itemId)
        }
    }

    private fun append(threadId: String, msg: ChatMessage, incoming: Boolean = false) {
        _messages.update { it + (threadId to (it[threadId].orEmpty() + msg)) }
        _threads.update { list ->
            list.map { if (it.id == threadId) it.copy(lastMessage = msg.text, updatedAt = msg.sentAt, unread = if (incoming) it.unread + 1 else it.unread) else it }
                .sortedByDescending { it.updatedAt }
        }
    }

    private fun autoReply(thread: ChatThread, text: String): String {
        val q = text.lowercase()
        return when {
            q.contains("obrigad") || q.contains("valeu") -> "Imagina! Precisando, só chamar 😄"
            q.contains("onde") || q.contains("ponto") -> "Te espero na frente da biblioteca, pode ser?"
            q.contains("horário") || q.contains("hora") || q.contains("quando") -> "Fica bom às 18h? Se precisar, ajusto."
            q.contains("menos") || q.contains("desconto") -> "Faço por um pouquinho menos se retirar hoje 😉"
            else -> when (thread.itemKind) {
                ItemKind.RIDE -> "Fechado! Saio pontualmente, te aviso quando estiver chegando 🚗"
                ItemKind.SQUAD -> "Show! Já te adicionei no material compartilhado 📚"
                ItemKind.MARKET -> "Ainda está disponível sim! Quer combinar a retirada?"
                ItemKind.EVENT -> "Que bom! Vai ser incrível, chega 10 min antes 🎉"
                ItemKind.REQUEST -> "Nossa, salvou meu dia! Quando você consegue?"
                ItemKind.OFFER -> "Claro! Te passo os detalhes já já."
                ItemKind.LOST_FOUND -> "Consegue descrever um detalhe pra confirmar?"
            }
        }
    }

    override suspend fun markThreadRead(threadId: String) {
        _threads.update { list -> list.map { if (it.id == threadId) it.copy(unread = 0) else it } }
    }

    override suspend fun addKarma(delta: Int, helped: Int, focusMinutes: Int) {
        _profiles.update { map ->
            val p = map.getValue(ME)
            map + (ME to p.copy(karma = p.karma + delta, helped = p.helped + helped, focusMinutes = p.focusMinutes + focusMinutes))
        }
    }

    override suspend fun updateProfile(name: String, course: String) {
        _profiles.update { map -> map + (ME to map.getValue(ME).copy(name = name, course = course)) }
    }

    override suspend fun markNoticesRead() {
        _notices.update { list -> list.map { it.copy(read = true) } }
    }

    // ------------------------------------------------------------ segurança

    private fun updateMe(f: (Profile) -> Profile) = _profiles.update { it + (ME to f(it.getValue(ME))) }

    override suspend fun setBirthDate(birthDate: Long) = updateMe { if (it.birthDate > 0) it else it.copy(birthDate = birthDate) }

    override suspend fun refreshStudentVerification(): Boolean {
        updateMe { it.copy(studentVerified = true) }
        return true
    }

    override suspend fun submitDriver(app: DriverApplication) {
        updateMe { it.copy(driverStatus = DriverStatus.PENDING, cnhCategory = app.cnhCategory, vehicle = app.vehicle) }
        // Na demonstração a análise é automática; em produção uma pessoa da equipe confere a CNH.
        scope.launch {
            delay(4_000)
            updateMe { it.copy(driverStatus = DriverStatus.APPROVED) }
            notify("🛡️", "Você é motorista verificado!", "CNH e veículo aprovados. Já pode oferecer caronas.", "")
        }
    }

    override suspend fun rate(item: CampusItem, stars: Int) {
        if (item.id in _rated.value) return
        _rated.update { it + item.id }
        _profiles.update { map ->
            val d = map[item.authorId] ?: return@update map
            map + (d.uid to d.copy(ratingSum = d.ratingSum + stars.coerceIn(1, 5), ratingCount = d.ratingCount + 1))
        }
    }

    override suspend fun report(targetId: String, targetName: String, itemId: String, reason: ReportReason, details: String) {
        notify("🚩", "Denúncia recebida", "Sobre $targetName: ${reason.label}. A equipe analisa em até 24 h.", itemId)
    }

    override suspend fun setBlocked(uid: String, blocked: Boolean) {
        _blocked.update { if (blocked) it + uid else it - uid }
    }

    private fun notify(icon: String, title: String, body: String, itemId: String) {
        _notices.update { listOf(Notice(newId("n"), icon, title, body, itemId, System.currentTimeMillis())) + it }
    }

    override fun close() = scope.cancel()

    // ---------------------------------------------------------------- seed

    private fun at(daysFromNow: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, daysFromNow)
        set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun birth(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { set(y, m - 1, d, 12, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

    private fun ago(minutes: Int) = now - minutes * 60_000L
    private fun inMin(minutes: Int) = now + minutes * 60_000L

    private fun seedProfiles() = listOf(
        Profile(ME, "Alex Rocha", "Ciência da Computação", karma = 235, helped = 4, focusMinutes = 95, streak = 4,
            birthDate = birth(2003, 5, 14), studentVerified = true),
        Profile("maria", "Maria Souza", "Medicina", 820, 31, 1240, 21, studentVerified = true,
            driverStatus = DriverStatus.APPROVED, cnhCategory = "B", vehicle = Vehicle("Fiat Argo", "Vermelho", "PXT3C45"), ratingSum = 146, ratingCount = 30),
        Profile("joao", "João Lima", "Engenharia Civil", 455, 18, 300, 9, studentVerified = true,
            driverStatus = DriverStatus.APPROVED, cnhCategory = "AB", vehicle = Vehicle("Chevrolet Onix", "Prata", "RIO2A18"), ratingSum = 98, ratingCount = 20),
        Profile("ana", "Ana Clara", "Direito", 310, 12, 410, 6, studentVerified = true),
        Profile("pedro", "Pedro Henrique", "Análise e Desenv. de Sistemas", 268, 10, 520, 3, studentVerified = true),
        Profile("livia", "Lívia Martins", "Design", 190, 7, 150, 2, studentVerified = true,
            driverStatus = DriverStatus.APPROVED, cnhCategory = "B", vehicle = Vehicle("Hyundai HB20", "Branco", "QWE4F56"), ratingSum = 43, ratingCount = 9),
        Profile("rafael", "Rafael Costa", "Administração", 140, 4, 60, 1, studentVerified = true),
        Profile("camila", "Camila Duarte", "Psicologia", 96, 3, 200, 5, studentVerified = true),
        Profile("lucas", "Lucas Ferreira", "Arquitetura", 58, 1, 30, 0),
    )

    private fun seedItems(): List<CampusItem> = listOf(
        CampusItem("i-limite", ItemKind.REQUEST, "pedro", "Pedro Henrique", "Alguém explica limite com L'Hôpital?",
            "Prova de Cálculo I amanhã às 8h e travei em limites indeterminados. Pago um café na cantina pra quem puder explicar 20 minutinhos!",
            "Biblioteca Central — 2º andar", listOf("cálculo", "prova"), ago(12), urgency = Urgency.NOW),
        CampusItem("i-carregador", ItemKind.REQUEST, "lucas", "Lucas Ferreira", "Empresta carregador USB-C? Bateria em 3%",
            "Estou apresentando trabalho daqui a pouco e o celular vai morrer. Devolvo em 30 min, juro!",
            "Cantina do Bloco A", listOf("carregador"), ago(4), urgency = Urgency.NOW),
        CampusItem("i-carona-norte", ItemKind.RIDE, "joao", "João Lima", "Carona Terminal Norte → Campus Centro",
            "Saio todo dia nesse horário. Ar-condicionado, playlist colaborativa e zero atraso. Divisão simbólica da gasolina.",
            "Terminal Norte", listOf("diária"), ago(90), startsAt = inMin(25), capacity = 4, price = 5.0,
            origin = "Terminal Norte", destination = "Campus Centro", participants = mapOf("ana" to "Ana Clara", "pedro" to "Pedro Henrique")),
        CampusItem("i-carona-shopping", ItemKind.RIDE, "livia", "Lívia Martins", "Carona Campus → Shopping Sul",
            "Vou ao shopping depois da aula, cabem mais três. Posso deixar no caminho da Av. Brasil.",
            "Estacionamento B", listOf(), ago(30), startsAt = inMin(190), capacity = 3, price = 0.0,
            origin = "Estacionamento B", destination = "Shopping Sul"),
        CampusItem("i-carona-ontem", ItemKind.RIDE, "maria", "Maria Souza", "Carona Campus → Centro (fim de tarde)",
            "Saio do estacionamento da Saúde direto pro centro, passando pela Av. Brasil. Pontualidade britânica.",
            "Estacionamento da Saúde", listOf(), ago(1700), status = ItemStatus.DONE, startsAt = ago(1500), capacity = 3, price = 4.0,
            origin = "Estacionamento da Saúde", destination = "Centro", participants = mapOf(ME to "Alex Rocha", "camila" to "Camila Duarte")),
        CampusItem("i-anatomia", ItemKind.SQUAD, "maria", "Maria Souza", "Revisão de Anatomia — sistema nervoso",
            "Vamos revisar com o atlas e flashcards no Anki. Trago modelos 3D do laboratório. Nível: 2º período.",
            "Biblioteca — sala de estudos 4", listOf("anatomia", "medicina"), ago(200), startsAt = inMin(140), capacity = 8,
            participants = mapOf("camila" to "Camila Duarte", "ana" to "Ana Clara", "pedro" to "Pedro Henrique", "joao" to "João Lima", "rafael" to "Rafael Costa", "livia" to "Lívia Martins")),
        CampusItem("i-kotlin", ItemKind.SQUAD, ME, "Alex Rocha", "Squad de Kotlin para o projeto mobile",
            "Montando squad pra destravar Jetpack Compose, Firebase e arquitetura MVVM. Cada um traz uma dúvida e a gente resolve junto.",
            "Bloco B — Laboratório 3", listOf("kotlin", "programação"), ago(600), startsAt = at(1, 14), capacity = 6,
            participants = mapOf("pedro" to "Pedro Henrique", "camila" to "Camila Duarte")),
        CampusItem("i-hp12c", ItemKind.MARKET, "rafael", "Rafael Costa", "Calculadora HP 12C seminova",
            "Usei só um semestre, com capa e manual. Funciona perfeitamente. Entrego no campus.",
            "Bloco D — Administração", listOf("calculadora"), ago(320), price = 180.0),
        CampusItem("i-stewart", ItemKind.MARKET, "camila", "Camila Duarte", "Livros de Cálculo (Stewart vol. 1 e 2)",
            "Mudei de curso e quero que os livros ajudem alguém. Doação! Alguns grifos a lápis.",
            "Centro Acadêmico", listOf("livro", "cálculo"), ago(1500), price = 0.0),
        CampusItem("i-jaleco", ItemKind.MARKET, "maria", "Maria Souza", "Jaleco tamanho M, usado 1 semestre",
            "Bordado removível, lavado e passado. Ótimo para quem está começando os laboratórios.",
            "Bloco da Saúde", listOf("jaleco"), ago(2800), price = 45.0),
        CampusItem("i-hackathon", ItemKind.EVENT, "pedro", "Pedro Henrique", "Hackathon Campus 48h — inscrições abertas",
            "Times de até 4 pessoas, mentoria de empresas parceiras e prêmios em dinheiro. Tema: soluções para a vida universitária.",
            "Auditório principal", listOf("hackathon", "programação"), ago(4000), startsAt = at(3, 9), capacity = 120,
            participants = mapOf("joao" to "João Lima", "livia" to "Lívia Martins", "ana" to "Ana Clara")),
        CampusItem("i-sarau", ItemKind.EVENT, "livia", "Lívia Martins", "Sarau no pátio — microfone aberto",
            "Poesia, violão e o que mais você quiser apresentar. Traga sua canga e seu lanche!",
            "Pátio central", listOf("música"), ago(240), startsAt = inMin(300)),
        CampusItem("i-estojo", ItemKind.LOST_FOUND, "ana", "Ana Clara", "Encontrei um estojo azul no Lab 3",
            "Tem canetas coloridas e um pen drive. Deixei com a coordenação — descreva o pen drive para retirar.",
            "Bloco B — Laboratório 3", listOf(), ago(1300)),
        CampusItem("i-chave", ItemKind.LOST_FOUND, "lucas", "Lucas Ferreira", "Perdi chave com chaveiro de pinguim",
            "Acho que caiu entre o RU e a biblioteca na hora do almoço. É a chave de casa, estou desesperado.",
            "Restaurante universitário", listOf("chave"), ago(70), urgency = Urgency.SOON),
        CampusItem("i-python", ItemKind.OFFER, "joao", "João Lima", "Dou monitoria de Python às quartas",
            "Sou monitor voluntário: lógica, listas, funções e preparação para provas. Gratuito, traga seu notebook.",
            "Bloco B — Laboratório 1", listOf("python", "programação"), ago(3000)),
        CampusItem("i-tcc", ItemKind.REQUEST, "camila", "Camila Duarte", "Preciso de alguém pra revisar meu TCC (ABNT)",
            "São 40 páginas, só formatação e referências. Entrego na sexta — topo trocar por revisão de inglês.",
            "Online / Biblioteca", listOf("tcc", "redação"), ago(180), urgency = Urgency.SOON),
        CampusItem("i-livros-alex", ItemKind.OFFER, ME, "Alex Rocha", "Doação de livros do 1º semestre",
            "Algoritmos, Lógica e Introdução à Computação em ótimo estado para quem está começando.",
            "Cantina do campus", listOf("livro"), ago(5000), status = ItemStatus.DONE),
    )

    private fun seedThreads() = listOf(
        ChatThread(rideThread, "i-carona-norte", "Carona Terminal Norte → Campus Centro", ItemKind.RIDE, "joao", "João Lima",
            "Saio em ponto, me avisa se for vir 🚗", ago(6), unread = 1),
        ChatThread(squadThread, "i-kotlin", "Squad de Kotlin para o projeto mobile", ItemKind.SQUAD, "pedro", "Pedro Henrique",
            "Levo o exemplo de Navigation amanhã!", ago(140)),
    )

    private fun seedMessages() = mapOf(
        rideThread to listOf(
            ChatMessage("m1", ME, "Fala João! Amanhã também tem vaga?", ago(60)),
            ChatMessage("m2", "joao", "Tem sim! Hoje ainda restam 2 lugares.", ago(55)),
            ChatMessage("m3", "joao", "Saio em ponto, me avisa se for vir 🚗", ago(6)),
        ),
        squadThread to listOf(
            ChatMessage("m4", "pedro", "Entrei no squad! Tô apanhando de recomposição no Compose 😅", ago(200)),
            ChatMessage("m5", ME, "Relaxa, amanhã a gente vê com calma.", ago(180)),
            ChatMessage("m6", "pedro", "Levo o exemplo de Navigation amanhã!", ago(140)),
        ),
    )

    private fun seedNotices() = listOf(
        Notice("n1", "🚗", "Sua carona sai em 25 min", "João Lima • Terminal Norte → Campus Centro", "i-carona-norte", ago(3)),
        Notice("n4", "⭐", "Como foi a carona com Maria?", "Avalie o motorista: isso ajuda todo mundo a escolher com segurança.", "i-carona-ontem", ago(20)),
        Notice("n2", "⚡", "Você subiu para Veterano!", "Passou de 100 de karma. Continue ajudando para virar Mentor.", "", ago(300), read = true),
        Notice("n3", "📚", "Camila entrou no seu squad", "Squad de Kotlin para o projeto mobile", "i-kotlin", ago(400), read = true),
    )

    companion object {
        const val ME = "demo-user"
        private val rideThread = CampusRepository.threadId("i-carona-norte", ME, "joao")
        private val squadThread = CampusRepository.threadId("i-kotlin", ME, "pedro")
    }
}

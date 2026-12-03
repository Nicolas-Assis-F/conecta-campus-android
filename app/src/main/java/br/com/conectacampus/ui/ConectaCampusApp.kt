package br.com.conectacampus.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.conectacampus.data.CampusRepository
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Profile
import br.com.conectacampus.ui.components.LocalProfiles
import br.com.conectacampus.ui.components.aiGlow
import br.com.conectacampus.model.Safety
import androidx.compose.runtime.CompositionLocalProvider
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.screens.AuthScreen
import br.com.conectacampus.ui.screens.ChatListScreen
import br.com.conectacampus.ui.screens.ChatScreen
import br.com.conectacampus.ui.screens.ComposerScreen
import br.com.conectacampus.ui.screens.DriverScreen
import br.com.conectacampus.ui.screens.SafetyScreen
import br.com.conectacampus.ui.screens.CopilotScreen
import br.com.conectacampus.ui.screens.ExploreScreen
import br.com.conectacampus.ui.screens.FocusScreen
import br.com.conectacampus.ui.screens.HomeScreen
import br.com.conectacampus.ui.screens.ItemDetailScreen
import br.com.conectacampus.ui.screens.Module
import br.com.conectacampus.ui.screens.NoticesScreen
import br.com.conectacampus.ui.screens.OnboardingScreen
import br.com.conectacampus.ui.screens.ProfileScreen
import br.com.conectacampus.ui.screens.RankingScreen
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Início", Icons.Outlined.Home),
    Tab("explore", "Explorar", Icons.Outlined.Explore),
    Tab("chats", "Conversas", Icons.AutoMirrored.Outlined.Chat),
    Tab("profile", "Você", Icons.Outlined.Person),
)

/** Pedido para abrir o compositor (vindo do +, da IA, de um módulo ou de "editar"). */
private data class ComposeRequest(val kind: ItemKind? = null, val editId: String? = null, val prefill: String = "")

@Composable
fun ConectaCampusApp(vm: AppViewModel) {
    val repo by vm.repo.collectAsStateWithLifecycle()
    val onboarded by vm.onboarded.collectAsStateWithLifecycle()
    val auth by vm.authState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { vm.toasts.collect { snackbar.showSnackbar(it) } }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val r = repo
        when {
            r != null -> MainShell(vm, r)
            !onboarded -> OnboardingScreen(vm::finishOnboarding)
            else -> AuthScreen(auth, vm.firebaseConfigured, vm::login, vm::register, vm::resetPassword, vm::enterDemo, vm::clearAuthError)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).padding(top = 48.dp, start = 16.dp, end = 16.dp)) { data ->
            Text(
                data.visuals.message,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.shadow(12.dp, CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.inverseSurface).padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(vm: AppViewModel, repo: CampusRepository) {
    val nav = rememberNavController()
    val me = repo.me
    val items by vm.items.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val threads by vm.threads.collectAsStateWithLifecycle()
    val notices by vm.notices.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val copilot by vm.copilot.collectAsStateWithLifecycle()
    val copilotBusy by vm.copilotBusy.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val blocked by vm.blocked.collectAsStateWithLifecycle()
    val ratedRides by vm.ratedRides.collectAsStateWithLifecycle()

    val myProfile = profiles[me.uid] ?: Profile(me.uid, me.name)
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    var exploreKind by remember { mutableStateOf<ItemKind?>(null) }
    var exploreKey by remember { mutableIntStateOf(0) }
    var composeRequest by remember { mutableStateOf(ComposeRequest()) }
    var showCreate by remember { mutableStateOf(false) }
    val knownThreads = remember { mutableStateMapOf<String, ChatThread>() }

    fun openItem(item: CampusItem) = nav.navigate("item/${item.id}")
    fun openThread(t: ChatThread) { knownThreads[t.id] = t; nav.navigate("chat/${t.id}") }
    fun compose(req: ComposeRequest) {
        showCreate = false
        // Carona só para motorista verificado: quem não é vai direto para o cadastro.
        if (req.kind == ItemKind.RIDE && req.editId == null && !myProfile.isDriver) { nav.navigate("driver"); return }
        composeRequest = req; nav.navigate("compose")
    }
    fun goTab(r: String) = nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true }
    fun explore(kind: ItemKind?) { exploreKind = kind; exploreKey++; goTab("explore") }

    CompositionLocalProvider(LocalProfiles provides profiles) {
    Box(Modifier.fillMaxSize()) {
        NavHost(
            nav, startDestination = "home", Modifier.fillMaxSize(),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 } },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { it / 12 } },
        ) {
            composable("home") {
                HomeScreen(
                    myId = me.uid, profile = myProfile, items = items, profiles = profiles, favorites = favorites,
                    unreadNotices = notices.count { !it.read }, aiName = vm.ai.displayName,
                    onOpenItem = ::openItem, onFavorite = vm::toggleFavorite,
                    onModule = { m ->
                        when (m) {
                            Module.FOCUS -> nav.navigate("focus")
                            Module.RANKING -> nav.navigate("ranking")
                            else -> explore(m.kind)
                        }
                    },
                    onCopilot = { nav.navigate("copilot") }, onNotices = { nav.navigate("notices") },
                    onProfile = { goTab("profile") }, onSeeAll = ::explore,
                )
            }
            composable("explore") {
                androidx.compose.runtime.key(exploreKey) {
                    ExploreScreen(exploreKind, me.uid, items, favorites, ::openItem, vm::toggleFavorite) { compose(ComposeRequest(kind = it)) }
                }
            }
            composable("chats") { ChatListScreen(threads, ::openThread) { explore(null) } }
            composable("profile") {
                ProfileScreen(
                    me, myProfile, items, threads.size, theme, vm.ai.displayName, vm.ai.isRemote, vm.firebaseConfigured,
                    vm::setTheme, vm::updateProfile, ::openItem, { nav.navigate("ranking") }, vm::logout,
                    onSafety = { nav.navigate("safety") },
                )
            }
            composable("item/{id}") { entry ->
                val id = entry.arguments?.getString("id")
                val item = items.find { it.id == id }
                ItemDetailScreen(
                    item = item, myId = me.uid, author = item?.let { profiles[it.authorId] }, isFavorite = id in favorites,
                    onBack = { nav.popBackStack() },
                    onFavorite = { id?.let(vm::toggleFavorite) },
                    onJoin = { item?.let { vm.join(it, ::openThread) } },
                    onLeave = { item?.let(vm::leave) },
                    onChat = { uid, name -> item?.let { vm.openChat(it, uid, name, ::openThread) } },
                    onEdit = { item?.let { compose(ComposeRequest(kind = it.kind, editId = it.id)) } },
                    onDone = { done -> item?.let { vm.setDone(it, done) } },
                    onDelete = { item?.let { vm.delete(it); nav.popBackStack() } },
                    joinBlock = item?.let { Safety.joinBlock(it, myProfile, profiles[it.authorId], it.authorId in blocked) },
                    canRate = item?.let { Safety.canRate(it, me.uid, it.id in ratedRides) } == true,
                    onRate = { stars -> item?.let { vm.rate(it, stars) } },
                    onReport = { reason, details, block ->
                        item?.let { vm.report(it.authorId, it.authorName, it.id, reason, details, block); if (block) nav.popBackStack() }
                    },
                    onVerify = { nav.navigate("safety") },
                )
            }
            composable("compose") {
                val req = composeRequest
                ComposerScreen(
                    editing = req.editId?.let { id -> items.find { it.id == id } },
                    initialKind = req.kind, prefill = req.prefill, myId = me.uid, myName = myProfile.name.ifBlank { me.name },
                    aiName = vm.ai.displayName, onBack = { nav.popBackStack() },
                    onCompose = vm::composeWithAi,
                    onPublish = { d -> vm.publish(d, req.editId?.let { id -> items.find { it.id == id } }) },
                    canDrive = myProfile.isDriver,
                    onVerifyDriver = { nav.navigate("driver") },
                )
            }
            composable("chat/{id}") { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val thread = threads.find { it.id == id } ?: knownThreads[id]
                val messages by remember(id) { vm.messages(id) }.collectAsState(initial = emptyList())
                ChatScreen(
                    thread, items.find { it.id == thread?.itemId }, messages, me.uid,
                    onSend = { text -> thread?.let { vm.send(it, text) } },
                    onSuggest = { cb -> thread?.let { vm.suggestReplies(it, messages, cb) } },
                    onMarkRead = { vm.markRead(id) },
                    onOpenItem = { thread?.let { nav.navigate("item/${it.itemId}") } },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("copilot") {
                CopilotScreen(
                    copilot, copilotBusy, items, vm.ai.displayName, vm.ai.isRemote,
                    onAsk = vm::askCopilot, onClear = vm::clearCopilot, onOpenItem = ::openItem,
                    onCreateFrom = { q -> compose(ComposeRequest(prefill = q)) }, onBack = { nav.popBackStack() },
                )
            }
            composable("focus") {
                FocusScreen(focus, items.filter { it.kind == ItemKind.SQUAD && it.isOpen }, vm::startFocus, vm::stopFocus, ::openItem) { nav.popBackStack() }
            }
            composable("safety") {
                SafetyScreen(
                    me, myProfile, blocked, profiles, onBack = { nav.popBackStack() },
                    onBirthDate = vm::setBirthDate, onVerifyStudent = vm::verifyStudent,
                    onDriver = { nav.navigate("driver") }, onUnblock = { vm.setBlocked(it, false) },
                )
            }
            composable("driver") {
                DriverScreen(
                    me, myProfile, onBack = { nav.popBackStack() }, onBirthDate = vm::setBirthDate, onSubmit = vm::submitDriver,
                    onOfferRide = { nav.popBackStack(); compose(ComposeRequest(kind = ItemKind.RIDE)) },
                )
            }
            composable("ranking") { RankingScreen(profiles, me.uid) { nav.popBackStack() } }
            composable("notices") {
                NoticesScreen(notices, { n -> if (n.itemId.isNotBlank()) nav.navigate("item/${n.itemId}") }, vm::markNoticesRead) { nav.popBackStack() }
            }
        }

        // Scrim sob a status bar: o conteúdo rolado não briga com o relógio.
        if (route in tabs.map { it.route }) {
            Box(
                Modifier.fillMaxWidth().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background.copy(alpha = 0f))),
                ).windowInsetsTopHeight(WindowInsets.statusBars.add(WindowInsets(top = 12.dp))),
            )
        }

        AnimatedVisibility(
            route in tabs.map { it.route },
            Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            BottomBar(route, threads.sumOf { it.unread }, onTab = ::goTab, onCreate = { showCreate = true })
        }
    }
    }

    if (showCreate) {
        ModalBottomSheet(
            onDismissRequest = { showCreate = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            CreateSheet(vm.ai.displayName, onPick = { compose(ComposeRequest(kind = it)) }, onAi = { compose(ComposeRequest()) })
        }
    }
}

@Composable
private fun BottomBar(route: String?, unread: Int, onTab: (String) -> Unit, onCreate: () -> Unit) {
    val dark = CampusTheme.colors.isDark
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 10.dp).fillMaxWidth().height(70.dp)
            .shadow(24.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .background(if (dark) Palette.Night2.copy(alpha = .96f) else Color.White.copy(alpha = .97f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .7f), CircleShape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { i, t ->
            if (i == 2) {
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(CampusTheme.colors.brand).pressable(onCreate),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Add, "Publicar", tint = if (dark) Palette.Night else Color.White, modifier = Modifier.size(28.dp)) }
            }
            val selected = route == t.route
            Column(
                Modifier.weight(1f).clip(CircleShape).pressable({ onTab(t.route) }).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Icon(t.icon, t.label, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (t.route == "chats" && unread > 0) {
                        Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(Palette.Coral))
                    }
                }
                Spacer(Modifier.height(3.dp))
                if (selected) Box(Modifier.size(width = 16.dp, height = 3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                else Text(t.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun CreateSheet(aiName: String, onPick: (ItemKind) -> Unit, onAi: () -> Unit) {
    Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("O que rola hoje?", style = MaterialTheme.typography.headlineMedium)
        Box(Modifier.fillMaxWidth().aiGlow(RoundedCornerShape(24.dp)).pressable(onAi)) {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(CampusTheme.colors.brand), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = if (CampusTheme.colors.isDark) Palette.Night else Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Escrever com IA", style = MaterialTheme.typography.titleMedium)
                    Text("Fale do seu jeito, o $aiName monta o post", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        ItemKind.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { k ->
                    val c = kindColor(k)
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(c.copy(alpha = .12f)).pressable({ onPick(k) }).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(k.emoji, fontSize = 22.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(k.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Pequeno atalho usado pela Activity para decidir o tema. */
@Composable
fun isDarkFor(mode: ThemeMode, system: Boolean): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> system
}

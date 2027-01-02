package studio.lunabee.nouveaurecit.ui.root

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.duplicates.MergeRefusedException
import studio.lunabee.nouveaurecit.data.sorting.SortApplyFailure
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.ui.common.LocalAppContainer
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.RecitSnackbar
import studio.lunabee.nouveaurecit.ui.common.RecitSnackbarVisuals
import studio.lunabee.nouveaurecit.ui.common.SnackMessage
import studio.lunabee.nouveaurecit.ui.flow.LocalSortFlow
import studio.lunabee.nouveaurecit.ui.flow.SortFlowHost
import studio.lunabee.nouveaurecit.ui.flow.SortFlowPresentation
import studio.lunabee.nouveaurecit.ui.flow.SortFlowStart
import studio.lunabee.nouveaurecit.ui.navigation.AppTab
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.LinkLanding
import studio.lunabee.nouveaurecit.ui.navigation.LinkTarget
import studio.lunabee.nouveaurecit.ui.navigation.LocalTabRouter
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.navigation.TabRouter
import studio.lunabee.nouveaurecit.ui.navigation.appEntries
import studio.lunabee.nouveaurecit.ui.profile.ProfileSheet

/**
 * `MainTabView`: a `NavigationBar` over the tabs, each owning its back stack — iOS's one
 * `NavigationStack(path:)` per tab. Switching tab keeps every stack where it was; re-selecting the
 * current tab pops it to its root, as tapping a selected tab does on iOS. The [TabRouter] says which
 * tab shows and whether the profile sheet is up over them (feature 0038).
 *
 * The tab bar slides down and fades out as a screen is pushed in Inventaire, Listes or Réseau, and comes
 * back as their root returns (iOS features 0088 and 0089, [AppTab.hidesTabBarOnPush]). The rule is
 * read from the selected stack here, and nowhere else: no screen sets the bar's visibility.
 *
 * Failures reported by background writes, and every sentence a screen wants said, surface here once
 * as a snackbar — in the profile sheet while it is up, since it covers the shell's.
 *
 * The scan-and-sort flow (ADR 0007) is drawn here too, above the `Scaffold` — its navigation bar
 * included — and the snackbar moves above it while it is open.
 */
@Composable
fun MainScaffold() {
    val container: AppContainer = LocalAppContainer.current
    val messenger: Messenger = LocalMessenger.current
    val context: Context = LocalContext.current
    val uriHandler: UriHandler = LocalUriHandler.current
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val router: TabRouter = rememberSaveable(saver = TabRouter.Saver) { TabRouter() }
    val sortFlow: SortFlowPresentation = rememberSaveable(saver = sortFlowSaver) { SortFlowPresentation() }
    val flowStart: SortFlowStart? = sortFlow.start
    val stacks: Map<AppTab, NavBackStack<NavKey>> = AppTab.entries.associateWith { tab -> rememberNavBackStack(tab.root) }
    // Friend invitations, group invitations, and requests to join the groups I administer.
    val badgeCount: Flow<Int> = remember(container) {
        combine(container.users.receivedRequestCount, container.groups.pendingCount, Int::plus)
    }
    val badge: Int by badgeCount.collectAsState(initial = 0)
    val genericError: String = stringResource(R.string.error_generic)
    var linkDialogTarget: LinkTarget? by rememberSaveable(stateSaver = linkTargetSaver) { mutableStateOf(null) }

    LaunchedEffect(Unit) {
        launch {
            container.errorReporter.failures.collect { error ->
                messenger.showError(genericError, failureMessage(context, error))
            }
        }
        messenger.messages.collect { message: SnackMessage ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result: SnackbarResult = snackbarHostState.showSnackbar(RecitSnackbarVisuals(message))
            if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
        }
    }

    // An Ex-libris link: the screen it names, alone above the root of its tab — Recherche for a book or an author,
    // Réseau for a reader or a group, Listes for a list, Inventaire for a copy or an étagère — or the Profil sheet for
    // my own name; inventaire.io's page in the browser when the app cannot open it — unknown entity, reader, group,
    // list, copy or étagère, one I may not see, a stranger's étagère, network down — as when the app is not installed.
    // Over an overlay, the screen goes in the link dialog instead (issue 143). A link waits in `incomingLinks` until
    // my user id is known; a session that ends meanwhile leaves it waiting for the next.
    LaunchedEffect(Unit) {
        container.incomingLinks.toOpen(container.users.myUserId).collect { url ->
            val link: DeepLink = DeepLink.parse(url) ?: return@collect
            val target: LinkTarget? = try {
                DeepLink.target(
                    link,
                    container.entities,
                    container.users,
                    container.groups,
                    container.lists,
                    container.inventory,
                    container.shelves,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                null
            }
            if (target == null) {
                runCatching { uriHandler.openUri(link.webUrl) }
                return@collect
            }
            when (val landing: LinkLanding? = router.openLink(target, isInvitation = link is DeepLink.Invite)) {
                is LinkLanding.OnTab -> Navigator(stacks.getValue(landing.tab)).run {
                    popToRoot()
                    push(landing.destination)
                }
                is LinkLanding.InDialog -> linkDialogTarget = landing.target
                null -> Unit
            }
        }
    }

    LaunchedEffect(router.searchRootRequest) {
        if (router.searchRootRequest > 0) Navigator(stacks.getValue(AppTab.Search)).popToRoot()
    }

    CompositionLocalProvider(LocalTabRouter provides router, LocalSortFlow provides sortFlow) {
        Box(Modifier.fillMaxSize()) {
            // Under an open flow the tabs are still composed, as on iOS, but out of reach of TalkBack.
            Box(if (flowStart == null) Modifier else Modifier.clearAndSetSemantics {}) {
                Shell(router, stacks, badge, snackbarHostState, showsSnackbar = flowStart == null)
            }
            if (flowStart != null) {
                SortFlowHost(start = flowStart, onClose = sortFlow::dismiss, snackbarHostState = snackbarHostState)
            }
            AnimatedVisibility(
                visible = router.isProfilePresented,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                ProfileSheet(onClose = router::closeProfile, snackbarHostState = snackbarHostState)
            }
            linkDialogTarget?.let { target: LinkTarget ->
                // A newer link over the dialog replaces it, with a stack of its own.
                key(target) {
                    LinkDialog(target = target, onClose = { linkDialogTarget = null }, snackbarHostState = snackbarHostState)
                }
            }
        }
    }
}

@Composable
private fun Shell(
    router: TabRouter,
    stacks: Map<AppTab, NavBackStack<NavKey>>,
    badge: Int,
    snackbarHostState: SnackbarHostState,
    showsSnackbar: Boolean,
) {
    val selected: AppTab = router.selected
    val showsTabBar: Boolean = selected.showsTabBar(isAtRoot = stacks.getValue(selected).size == 1)
    Scaffold(
        // Without the tab bar, the snackbar stays above the system navigation bar.
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        snackbarHost = { if (showsSnackbar && !router.isProfilePresented) SnackbarHost(snackbarHostState) { RecitSnackbar(it) } },
        bottomBar = {
            AnimatedVisibility(
                visible = showsTabBar,
                enter = slideInVertically(tabBarSlide) { it } + fadeIn(tabBarFade),
                exit = slideOutVertically(tabBarSlide) { it } + fadeOut(tabBarFade),
            ) {
                TabBar(router, stacks, badge)
            }
        },
    ) { padding: PaddingValues ->
        TabContent(selected, stacks.getValue(selected), tabBarPadding = padding)
    }
}

@Composable
private fun TabBar(router: TabRouter, stacks: Map<AppTab, NavBackStack<NavKey>>, badge: Int) {
    NavigationBar(containerColor = RecitTheme.colors.backgroundSecondary) {
        AppTab.entries.forEach { tab ->
            val isSelected: Boolean = tab == router.selected
            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (router.select(tab)) Navigator(stacks.getValue(tab)).popToRoot()
                },
                icon = {
                    BadgedBox(badge = { if (tab == AppTab.Network && badge > 0) Badge { Text("$badge") } }) {
                        Icon(if (isSelected) tab.selectedIcon else tab.icon, contentDescription = null)
                    }
                },
                label = { Text(stringResource(tab.title), style = RecitTheme.typography.action200) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = RecitTheme.colors.foregroundTinted,
                    selectedTextColor = RecitTheme.colors.foregroundTinted,
                    indicatorColor = RecitTheme.colors.backgroundTinted,
                    unselectedIconColor = RecitTheme.colors.foregroundSecondary,
                    unselectedTextColor = RecitTheme.colors.foregroundSecondary,
                ),
            )
        }
    }
}

@Composable
private fun TabContent(tab: AppTab, backStack: NavBackStack<NavKey>, tabBarPadding: PaddingValues) {
    val navigator: Navigator = remember(backStack) { Navigator(backStack) }
    val entries: (NavKey) -> NavEntry<NavKey> = remember(navigator) { entryProvider { appEntries(navigator) } }
    val rootContentKey: Any = remember(entries, tab) { entries(tab.root).contentKey }
    NavDisplay(
        backStack = backStack,
        onBack = { navigator.pop() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            tabBarRoomDecorator(tab, rootContentKey, tabBarPadding),
        ),
        entryProvider = entries,
    )
}

/**
 * Keeps the tab bar's room under each screen the bar shows over, and none under the others: a screen
 * pushed in a tab that hides the bar has the whole height from its first frame, the bar sliding away
 * over it, so nothing jumps when the bar is gone. Such a screen keeps clear of the system navigation
 * bar by its own insets, which nothing above it consumes.
 */
private fun tabBarRoomDecorator(tab: AppTab, rootContentKey: Any, tabBarPadding: PaddingValues): NavEntryDecorator<NavKey> =
    NavEntryDecorator { entry ->
        val room: PaddingValues = if (tab.showsTabBar(isAtRoot = entry.contentKey == rootContentKey)) tabBarPadding else NoRoom
        Box(Modifier.padding(room).consumeWindowInsets(room)) {
            entry.Content()
        }
    }

private val NoRoom: PaddingValues = PaddingValues()

/** `NavDisplay`'s default transition is a 700 ms crossfade: the bar leaves and returns in step with it. */
private const val TabBarTransitionMillis: Int = 700
private val tabBarSlide: FiniteAnimationSpec<IntOffset> = tween(TabBarTransitionMillis)
private val tabBarFade: FiniteAnimationSpec<Float> = tween(TabBarTransitionMillis)

/** What the snackbar says under « Une erreur s'est produite »: the sorting run names its étagère, a refused merge its reason. */
private fun failureMessage(context: Context, error: Throwable): String? = when (error) {
    is SortApplyFailure.ShelfNoLongerExists -> context.getString(R.string.sort_error_shelf_missing, error.shelfName)
    is SortApplyFailure.BooksNoLongerInInventory -> context.getString(R.string.sort_error_books_missing, error.shelfName)
    is MergeRefusedException -> context.getString(error.failure.message)
    else -> error.localizedMessage
}

/** The link dialog survives a configuration change, as the tabs do: the activity declares no `configChanges`. */
private val linkTargetSaver: Saver<LinkTarget?, String> = Saver(
    save = { target -> target?.let { Json.encodeToString(LinkTarget.serializer(), it) } },
    restore = { saved -> Json.decodeFromString(LinkTarget.serializer(), saved) },
)

/** The flow survives a configuration change at its start route; its own stack does not. */
private val sortFlowSaver: Saver<SortFlowPresentation, String> = Saver(
    save = { it.start?.name.orEmpty() },
    restore = { saved -> SortFlowPresentation(SortFlowStart.entries.firstOrNull { it.name == saved }) },
)

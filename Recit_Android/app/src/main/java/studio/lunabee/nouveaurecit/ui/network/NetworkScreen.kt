package studio.lunabee.nouveaurecit.ui.network

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SectionHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.SyncingInlineRow
import studio.lunabee.nouveaurecit.ui.common.LargeTitleRefreshBox
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.RecitLargeTopBar
import studio.lunabee.nouveaurecit.ui.common.emptystate.EmptyStatePainting
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyState
import studio.lunabee.nouveaurecit.ui.common.emptystate.PaintedEmptyStateAction
import studio.lunabee.nouveaurecit.ui.common.inviteLinkSharing
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.lists.ListRowFeed
import studio.lunabee.nouveaurecit.ui.lists.NetworkListEntry
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.network.activity.ActivityBackdrop
import studio.lunabee.nouveaurecit.ui.network.activity.ActivitySections
import studio.lunabee.nouveaurecit.ui.network.activity.NetworkAbsence
import studio.lunabee.nouveaurecit.ui.network.activity.NetworkActivity
import studio.lunabee.nouveaurecit.ui.network.activity.NetworkActivityFeed
import studio.lunabee.nouveaurecit.ui.network.activity.activityBackdropUrl
import studio.lunabee.nouveaurecit.ui.network.activity.networkAbsence
import studio.lunabee.nouveaurecit.ui.network.groups.CreateGroupSheet
import studio.lunabee.nouveaurecit.ui.network.groups.GroupsSegment
import studio.lunabee.nouveaurecit.ui.network.groups.RowDivider
import studio.lunabee.nouveaurecit.ui.network.groups.groupsSegmentState
import studio.lunabee.nouveaurecit.ui.profile.ProfileAvatarButton
import studio.lunabee.nouveaurecit.ui.profile.ProfileViewModel

class NetworkViewModel(private val container: AppContainer) : ViewModel() {
    val invitations: StateFlow<List<UserEntity>> = container.users.observeByRelation(UserRelation.RequestReceived)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val friends: StateFlow<List<UserEntity>> = container.users.observeByRelation(UserRelation.Friend)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** What Amis shows, read with Room's own answer: [friends]' empty start is not « no friend ». */
    val friendsState: StateFlow<FriendsSectionState> = combine(
        container.users.observeByRelation(UserRelation.Friend),
        container.syncStatus.hasSettled(SyncStatus.Domain.Community),
    ) { friends, hasSettled -> friendsSectionState(hasSettled, friends.size) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendsSectionState.Syncing)

    /** What Activité says while [activity] is `null`. */
    val absence: StateFlow<NetworkAbsence> = combine(
        container.syncStatus.hasSettled(SyncStatus.Domain.Community),
        combine(
            container.groups.myGroups,
            container.groups.hasLoaded,
            container.syncStatus.domains.map { it[SyncStatus.Domain.Groups] },
            ::groupsSegmentState,
        ),
        ::networkAbsence,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NetworkAbsence.Syncing)

    /** Each friend's first-sync state, keyed by id — the bar under their name. */
    val syncStates: StateFlow<Map<String, FirstSyncState>> =
        combine(friends, invitations, container.syncStatus.firstSyncProgress) { friends, invitations, progress ->
            (friends + invitations).associate { it.id to FirstSyncState.of(it.lastInventorySync, progress[it.id]) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val actions: RelationActions = RelationActions(container, viewModelScope)

    suspend fun refresh() = container.session.refresh()

    private val _segment: MutableStateFlow<NetworkSegment> = MutableStateFlow(NetworkSegment.Activity)

    /** The segment the tab shows: Activité each time the tab is built, as on iOS. */
    val segment: StateFlow<NetworkSegment> = _segment.asStateFlow()

    fun select(segment: NetworkSegment) {
        _segment.value = segment
    }

    /** Whose Lien d'invitation « Inviter un·e ami·e » shares; `null` until my user is known. */
    val myUsername: StateFlow<String?> = container.users.myUsername
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Every list the store holds, read once for the count and the feed. */
    private val lists: SharedFlow<List<ListWithElements>> = container.lists.observeAllLists()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** `OwnedItemCountText`'s rule: the local store once my inventory has synced, my snapshot before. */
    private val myBooks: Flow<Int> = container.users.myUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(0)
        } else {
            container.inventory.observeCountOf(user.id).map { ProfileViewModel.displayedItemCount(user, it) }
        }
    }

    /** `NetworkCountReader`: what stands under the title; `null` while my network holds neither a book nor a list. */
    val count: StateFlow<NetworkCount?> = combine(
        myBooks,
        container.users.observeAll(),
        container.groups.myGroups.map { it.mine },
        lists,
        container.users.myUserId,
    ) { myBooks, users, groups, lists, myUserId ->
        NetworkCount.of(myBooks, users, groups, lists, myUserId).takeUnless { it.isEmpty }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * `NetworkList.activityFeed`: the feed, built once per store change, off the main thread — Activité's sections
     * and the featured cover tinting every segment come from it. `null` while I have neither friends nor groups.
     */
    private val feed: SharedFlow<NetworkActivityFeed?> = combine(
        // Room's own answer, not [friends]: its empty start would draw the empty state for a frame.
        combine(
            container.users.observeByRelation(UserRelation.Friend),
            container.groups.myGroups.map { it.mine },
            container.users.myUserId,
            ::Triple,
        ),
        container.inventory.observeAll(),
        lists,
        container.entities.entities.observeAllWorksWithAuthors(),
    ) { (friends, groups, myUserId), items, lists, works ->
        if (friends.isEmpty() && groups.isEmpty()) null else NetworkActivityFeed(friends, groups, items, lists, works, myUserId)
    }
        .flowOn(Dispatchers.Default)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    /** The covers piled on Listes récentes, fetched once when the store lacks them. */
    private val listCovers: Flow<Map<String, String?>> = ListRowFeed(container.entities, viewModelScope)
        .images(feed.map { it?.recentLists?.take(NetworkActivityFeed.RECENT_LISTS_LIMIT)?.map(NetworkListEntry::list).orEmpty() })

    /**
     * What Activité draws: `null` without friends and groups — the empty state —, and nothing in any section until the
     * store has answered, so the empty state never flashes in before my network does.
     */
    val activity: StateFlow<NetworkActivity?> = combine(feed, listCovers) { feed, covers ->
        feed?.activity(now = System.currentTimeMillis().toDouble(), listCovers = covers)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NetworkActivity())
}

/**
 * `NetworkView`: the Réseau tab, split by a segmented control fixed under the title — Activité, what moves in my
 * network, Amis, the readers I am close to, and Groupes, inventaire.io's other way of sharing books (feature 0046).
 * The tab opens on Activité. Under the title, how many books and lists my network holds, on all three. On Android 12
 * and later, the blurred cover of « Le livre du mois » tints the top of all three, up under the bar, held still while
 * the list scrolls (`NetworkList`'s backdrop).
 */
@Composable
fun NetworkScreen(navigator: Navigator) {
    val viewModel: NetworkViewModel = recitViewModel { NetworkViewModel(it) }
    val segment: NetworkSegment by viewModel.segment.collectAsStateWithLifecycle()
    val activity: NetworkActivity? by viewModel.activity.collectAsStateWithLifecycle()
    val count: NetworkCount? by viewModel.count.collectAsStateWithLifecycle()
    val myUsername: String? by viewModel.myUsername.collectAsStateWithLifecycle()
    val onInviteFriend: (() -> Unit)? = inviteLinkSharing(myUsername)
    val scope: CoroutineScope = rememberCoroutineScope()
    var isRefreshing: Boolean by remember { mutableStateOf(false) }
    var isCreatingGroup: Boolean by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior: TopAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val backdropUrl: String? = activityBackdropUrl(activity?.featured)
    // Clear rather than `Color.Transparent`: the bar still takes the secondary tone once the title folds.
    val barColor: Color = if (backdropUrl != null) RecitTheme.colors.backgroundDefault.copy(alpha = 0f) else RecitTheme.colors.backgroundDefault

    Box(Modifier.fillMaxSize().background(RecitTheme.colors.backgroundDefault)) {
        ActivityBackdrop(imageUrl = backdropUrl)
        Scaffold(
            topBar = {
                Column {
                    RecitLargeTopBar(
                        title = stringResource(R.string.network_nav_network),
                        scrollBehavior = scrollBehavior,
                        subtitle = count?.label(),
                        navigationIcon = { ProfileAvatarButton() },
                        containerColor = barColor,
                    ) {
                        NetworkAddMenu(
                            segment = segment,
                            onFindFriend = { navigator.push(Destination.AddFriends) },
                            onInviteFriend = onInviteFriend,
                            onJoinGroup = { navigator.push(Destination.FindGroups) },
                            onCreateGroup = { isCreatingGroup = true },
                        )
                    }
                    NetworkSegmentBand(
                        selected = segment,
                        onSelect = viewModel::select,
                        collapsedFraction = scrollBehavior.state.collapsedFraction,
                        containerColor = barColor,
                    )
                }
            },
            containerColor = Color.Transparent,
        ) { padding ->
            LargeTitleRefreshBox(
                isRefreshing = isRefreshing,
                scrollBehavior = scrollBehavior,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        try {
                            viewModel.refresh()
                        } finally {
                            isRefreshing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                when (segment) {
                    NetworkSegment.Activity -> ActivitySegment(viewModel, activity, navigator)
                    NetworkSegment.Friends -> FriendsSegment(viewModel, navigator, onInviteFriend)
                    NetworkSegment.Groups -> GroupsSegment(navigator, onCreate = { isCreatingGroup = true })
                }
            }
        }
    }

    if (isCreatingGroup) {
        CreateGroupSheet(
            onDismiss = { isCreatingGroup = false },
            onCreated = { groupId -> navigator.push(Destination.Group(groupId)) },
        )
    }
}

/**
 * `NetworkActivityView` — Réseau › Activité: the syncing row while my network is first read, a sentence when my
 * groups could not be, the painting when I have neither friends nor groups, else the sections.
 */
@Composable
private fun ActivitySegment(viewModel: NetworkViewModel, activity: NetworkActivity?, navigator: Navigator) {
    val absence: NetworkAbsence by viewModel.absence.collectAsStateWithLifecycle()
    ActivitySections(activity = activity, absence = absence, navigator = navigator)
}

/**
 * `FriendsSegmentView` — Réseau › Amis. The invitations waiting on me come first (inventaire.io
 * notifies nobody, so the app is where they are found), then my friends, then finding or inviting one more, under a
 * painting while I have none (feature 0106) —
 * [onInviteFriend] is `null` while no link can carry my name.
 */
@Composable
private fun FriendsSegment(viewModel: NetworkViewModel, navigator: Navigator, onInviteFriend: (() -> Unit)?) {
    val invitations: List<UserEntity> by viewModel.invitations.collectAsStateWithLifecycle()
    val friends: List<UserEntity> by viewModel.friends.collectAsStateWithLifecycle()
    val syncStates: Map<String, FirstSyncState> by viewModel.syncStates.collectAsStateWithLifecycle()
    val messenger: Messenger = LocalMessenger.current
    val context: Context = LocalContext.current
    val sectionState: FriendsSectionState by viewModel.friendsState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Spacing.large),
    ) {
        if (invitations.isNotEmpty()) {
            item(key = "invitations-header") {
                SectionHeader(stringResource(R.string.network_profile_invitations))
            }
            item(key = "invitations") {
                SectionCard {
                    invitations.forEach { user ->
                        InvitationRow(
                            user = user,
                            syncState = syncStates[user.id] ?: FirstSyncState.Synced,
                            onOpen = { navigator.push(Destination.User(user.id)) },
                            onAccept = {
                                viewModel.actions.accept(user.id)
                                messenger.show(context.getString(R.string.network_invitation_accepted, user.username))
                            },
                            onRefuse = {
                                viewModel.actions.refuse(user.id)
                                messenger.show(context.getString(R.string.network_invitation_refused, user.username))
                            },
                        )
                        HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
                    }
                    LinkRow(stringResource(R.string.network_invitations_all)) { navigator.push(Destination.Invitations) }
                }
            }
        }

        if (sectionState == FriendsSectionState.Empty) {
            item(key = "friends-empty") {
                NoFriend(onInviteFriend = onInviteFriend, onAddFriends = { navigator.push(Destination.AddFriends) })
            }
            return@LazyColumn
        }
        item(key = "friends-header") {
            if (sectionState == FriendsSectionState.Friends) {
                CountedSectionHeader(
                    title = R.string.network_friends_count,
                    description = R.string.network_friends_count_description,
                    count = friends.size,
                )
            } else {
                SectionHeader(stringResource(R.string.network_friends))
            }
        }
        item(key = "friends") {
            SectionCard {
                when (sectionState) {
                    FriendsSectionState.Syncing -> SyncingInlineRow(
                        message = stringResource(R.string.sync_loading),
                        modifier = Modifier.padding(horizontal = Spacing.medium),
                    )
                    FriendsSectionState.Empty -> Unit
                    FriendsSectionState.Friends -> friends.forEachIndexed { index, friend ->
                        if (index > 0) RowDivider()
                        ReaderCell(
                            user = friend,
                            syncState = syncStates[friend.id] ?: FirstSyncState.Synced,
                            onClick = { navigator.push(Destination.User(friend.id)) },
                        )
                    }
                }
            }
        }
        if (sectionState == FriendsSectionState.Friends) {
            item(key = "friend-actions") {
                SectionCard(Modifier.padding(top = Spacing.medium)) {
                    LinkRow(stringResource(R.string.network_find_friend), Modifier.testTag("e2e.profile.addFriends")) {
                        navigator.push(Destination.AddFriends)
                    }
                    if (onInviteFriend != null) {
                        RowDivider()
                        LinkRow(
                            text = stringResource(R.string.invite_friend),
                            modifier = Modifier.testTag("e2e.friends.inviteFriend"),
                            onClick = onInviteFriend,
                        )
                    }
                }
            }
        }
    }
}

/** Inviting comes first, and is left out while no link can carry my name. */
@Composable
private fun NoFriend(onInviteFriend: (() -> Unit)?, onAddFriends: () -> Unit) {
    PaintedEmptyState(
        painting = EmptyStatePainting.Letter,
        title = stringResource(R.string.empty_state_friends_title),
        message = stringResource(R.string.empty_state_friends_message),
        primary = onInviteFriend?.let {
            PaintedEmptyStateAction(stringResource(R.string.empty_state_action_invite_friends), "e2e.friends.empty.share", it)
        },
        secondary = PaintedEmptyStateAction(stringResource(R.string.network_add_friends), "e2e.profile.addFriends", onAddFriends),
    )
}

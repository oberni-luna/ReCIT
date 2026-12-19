package studio.lunabee.nouveaurecit.ui.network

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.SyncStatus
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
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.lists.ListRowFeed
import studio.lunabee.nouveaurecit.ui.lists.NetworkListEntry
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator
import studio.lunabee.nouveaurecit.ui.network.activity.ActivityBackdrop
import studio.lunabee.nouveaurecit.ui.network.activity.ActivitySections
import studio.lunabee.nouveaurecit.ui.network.activity.NetworkActivity
import studio.lunabee.nouveaurecit.ui.network.activity.NetworkActivityFeed
import studio.lunabee.nouveaurecit.ui.network.activity.activityBackdropUrl
import studio.lunabee.nouveaurecit.ui.network.groups.CreateGroupSheet
import studio.lunabee.nouveaurecit.ui.network.groups.GroupsSegment
import studio.lunabee.nouveaurecit.ui.profile.ProfileAvatarButton

class NetworkViewModel(private val container: AppContainer) : ViewModel() {
    val invitations: StateFlow<List<UserEntity>> = container.users.observeByRelation(UserRelation.RequestReceived)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val friends: StateFlow<List<UserEntity>> = container.users.observeByRelation(UserRelation.Friend)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val communityState: StateFlow<SyncStatus.State?> = container.syncStatus.domains
        .map { it[SyncStatus.Domain.Community] }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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

    /**
     * `NetworkList.activityFeed`: the feed, built once per store change, off the main thread — Activité's sections
     * and the featured cover tinting every segment come from it. `null` while I have neither friends nor groups.
     */
    private val feed: SharedFlow<NetworkActivityFeed?> = combine(
        // Room's own answer, not [friends]: its empty start would draw the invitation for a frame.
        combine(
            container.users.observeByRelation(UserRelation.Friend),
            container.groups.myGroups.map { it.mine },
            container.users.myUserId,
            ::Triple,
        ),
        container.inventory.observeAll(),
        container.lists.observeAllLists(),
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
     * What Activité draws: `null` without friends and groups — the invitation —, and nothing in any section until the
     * store has answered, so the invitation never flashes in before my network does.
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
 * The tab opens on Activité. On Android 12 and later, the blurred cover of « Le livre de la semaine » tints the top
 * of all three, up under the bar, held still while the list scrolls (`NetworkList`'s backdrop).
 */
@Composable
fun NetworkScreen(navigator: Navigator) {
    val viewModel: NetworkViewModel = recitViewModel { NetworkViewModel(it) }
    val segment: NetworkSegment by viewModel.segment.collectAsStateWithLifecycle()
    val activity: NetworkActivity? by viewModel.activity.collectAsStateWithLifecycle()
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
                        navigationIcon = { ProfileAvatarButton() },
                        containerColor = barColor,
                    ) {
                        NetworkAddButton(
                            segment = segment,
                            onAddFriends = { navigator.push(Destination.AddFriends) },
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
                    NetworkSegment.Friends -> FriendsSegment(viewModel, navigator)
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
 * The « + » follows the segment: a friend to find on Amis, a group to start on Groupes, and on Activité a menu
 * offering both.
 */
@Composable
private fun NetworkAddButton(segment: NetworkSegment, onAddFriends: () -> Unit, onCreateGroup: () -> Unit) {
    when (segment) {
        NetworkSegment.Activity -> {
            var expanded: Boolean by rememberSaveable { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("e2e.network.addMenu")) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add))
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = RecitTheme.colors.backgroundDefault,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.network_add_friend)) },
                        leadingIcon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                        onClick = {
                            expanded = false
                            onAddFriends()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.groups_create)) },
                        leadingIcon = { Icon(Icons.Outlined.Groups, contentDescription = null) },
                        onClick = {
                            expanded = false
                            onCreateGroup()
                        },
                    )
                }
            }
        }
        NetworkSegment.Friends -> IconButton(onClick = onAddFriends) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.network_add_friends))
        }
        NetworkSegment.Groups -> IconButton(onClick = onCreateGroup) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.groups_create))
        }
    }
}

/**
 * `NetworkActivityView` — Réseau › Activité: the syncing row while my network is first read, the invitation tag
 * when I have neither friends nor groups, else the sections.
 */
@Composable
private fun ActivitySegment(viewModel: NetworkViewModel, activity: NetworkActivity?, navigator: Navigator) {
    val community: SyncStatus.State? by viewModel.communityState.collectAsStateWithLifecycle()
    ActivitySections(
        activity = activity,
        isSyncing = activity == null && friendsSectionState(community, friendCount = 0) == FriendsSectionState.Syncing,
        navigator = navigator,
    )
}

/**
 * `FriendsSegmentView` — Réseau › Amis. The invitations waiting on me come first (inventaire.io
 * notifies nobody, so the app is where they are found), then my friends and the way to add more.
 */
@Composable
private fun FriendsSegment(viewModel: NetworkViewModel, navigator: Navigator) {
    val invitations: List<UserEntity> by viewModel.invitations.collectAsStateWithLifecycle()
    val friends: List<UserEntity> by viewModel.friends.collectAsStateWithLifecycle()
    val community: SyncStatus.State? by viewModel.communityState.collectAsStateWithLifecycle()
    val syncStates: Map<String, FirstSyncState> by viewModel.syncStates.collectAsStateWithLifecycle()
    val messenger: Messenger = LocalMessenger.current
    val context: Context = LocalContext.current
    val sectionState: FriendsSectionState = friendsSectionState(community, friends.size)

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

        item(key = "friends-header") {
            SectionHeader(stringResource(R.string.network_friends))
        }
        item(key = "friends") {
            SectionCard {
                when (sectionState) {
                    FriendsSectionState.Syncing -> SyncingInlineRow(
                        message = stringResource(R.string.sync_loading),
                        modifier = Modifier.padding(horizontal = Spacing.medium),
                    )
                    FriendsSectionState.Empty -> PlainRow(stringResource(R.string.network_profile_network_empty))
                    FriendsSectionState.Friends -> friends.forEach { friend ->
                        ReaderCell(
                            user = friend,
                            syncState = syncStates[friend.id] ?: FirstSyncState.Synced,
                            onClick = { navigator.push(Destination.User(friend.id)) },
                        )
                        HorizontalDivider(Modifier.padding(start = Spacing.medium), color = RecitTheme.colors.borderDefault)
                    }
                }
                // Present even with no friend at all: an empty network is when one needs it.
                if (sectionState != FriendsSectionState.Syncing) {
                    LinkRow(stringResource(R.string.network_add_friends)) { navigator.push(Destination.AddFriends) }
                }
            }
        }
    }
}

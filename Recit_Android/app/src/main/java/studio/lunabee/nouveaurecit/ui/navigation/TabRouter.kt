package studio.lunabee.nouveaurecit.ui.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import studio.lunabee.nouveaurecit.data.model.UserRelation

/**
 * `Features/MainNavigation/TabRouter.swift`: what the shell shows, held in one place because
 * several screens ask for it — the selected tab, whether the profile sheet is up (feature 0038), what
 * the Recherche tab has been asked for (feature 0037), and the Lists tab's « Dans mon réseau » (#185).
 *
 * Plain Compose state, so it is driven by values in a JVM test. `MainScaffold` owns it and hands it
 * down through [LocalTabRouter].
 *
 * An Ex-libris link opened while something covers the tabs — the Profil, « Ranger mes livres », a bottom sheet
 * or a full-screen dialog — goes in a dialog of its own over it rather than on a tab hidden underneath (issue
 * 143). The Profil is known here; « Ranger mes livres » and every other overlay say so with [CoversTabs].
 */
@Stable
class TabRouter(
    selected: AppTab = AppTab.Inventory,
    isProfilePresented: Boolean = false,
    invitingUserId: String? = null,
) {
    var selected: AppTab by mutableStateOf(selected)
        private set

    /** The profile sheet. Settable from outside: its « Fermer » and the system back lower it. */
    var isProfilePresented: Boolean by mutableStateOf(isProfilePresented)

    /**
     * The Recherche tab is to raise its field. A flag rather than an event: the tab may not be
     * composed yet when the empty shelf asks, and the flag waits for it. See [consumeSearchField].
     */
    var wantsSearchField: Boolean by mutableStateOf(false)
        private set

    /** Bumped each time the Recherche tab is to go back to its root; the shell owns its stack. */
    var searchRootRequest: Int by mutableIntStateOf(0)
        private set

    /**
     * The Lists tab is to bring « Dans mon réseau » into view — what « Tout voir » of Activité's Listes récentes asks
     * for. A flag, like the field request: the tab may not be composed yet. See [consumeNetworkLists].
     */
    var wantsNetworkLists: Boolean by mutableStateOf(false)
        private set

    /** The overlays up over the tabs but the Profil — sort flow, bottom sheets, dialogs —, counted by [CoversTabs]. */
    var overlayCount: Int by mutableIntStateOf(0)
        private set

    /** Whether the Profil or another overlay hides the tabs. */
    val isCovered: Boolean get() = isProfilePresented || overlayCount > 0

    /**
     * The reader whose Lien d'invitation opened their profile, until that profile has shown the Feuille d'invitation,
     * or found it has nothing to offer. A flag, like the field request. See [consumeInvitation].
     */
    var invitingUserId: String? by mutableStateOf(invitingUserId)
        private set

    /**
     * A tap on [tab] in the bar. Returns whether it was the tab already showing, which sends that
     * tab back to its root — the caller owns the back stacks. Tapping Recherche while it shows also
     * raises its field.
     */
    fun select(tab: AppTab): Boolean {
        val isReselection: Boolean = tab == selected
        selected = tab
        if (isReselection && tab == AppTab.Search) wantsSearchField = true
        return isReselection
    }

    /** The empty shelf's « Rechercher »: Recherche, at its root, its field raised. */
    fun openSearch() {
        selected = AppTab.Search
        searchRootRequest += 1
        wantsSearchField = true
        isProfilePresented = false
    }

    /** « Trouver des lecteurs », in Recherche for a reader with no friend: finding one lives in Réseau. */
    fun openNetwork() {
        selected = AppTab.Network
        isProfilePresented = false
    }

    /** « Tout voir » of Activité's Listes récentes: the Lists tab, on « Dans mon réseau ». */
    fun openNetworkLists() {
        selected = AppTab.Lists
        wantsNetworkLists = true
        isProfilePresented = false
    }

    /**
     * An Ex-libris link's [target]: on its tab when nothing covers the tabs, else in the link dialog over what does.
     * My own name opens the Profil — in the dialog over another overlay, and nothing more when the Profil is up.
     * Returns `null` when the router has done all there was to do. A link to a reader sets who invites me, or that
     * nobody does; [isInvitation] says it was their Lien d'invitation. My own is only my Profil.
     */
    fun openLink(target: LinkTarget, isInvitation: Boolean = false): LinkLanding? {
        when (target) {
            LinkTarget.Profile -> invitingUserId = null
            is LinkTarget.Screen -> (target.destination as? Destination.User)?.let { reader ->
                invitingUserId = reader.id.takeIf { isInvitation }
            }
        }
        return when {
            target == LinkTarget.Profile && isProfilePresented -> null
            isCovered -> LinkLanding.InDialog(target)
            target is LinkTarget.Screen -> {
                selected = target.tab
                LinkLanding.OnTab(target.tab, target.destination)
            }
            else -> {
                openProfile()
                null
            }
        }
    }

    /** An overlay has come up over the tabs. */
    fun overlayShown() {
        overlayCount += 1
    }

    /** One has gone. */
    fun overlayHidden() {
        overlayCount -= 1
    }

    /** Takes the field request, once: `true` when the Recherche tab is to focus its field now. */
    fun consumeSearchField(): Boolean {
        if (!wantsSearchField) return false
        wantsSearchField = false
        return true
    }

    /** Takes the « Dans mon réseau » request, once: `true` when the Lists tab is to scroll to it now. */
    fun consumeNetworkLists(): Boolean {
        if (!wantsNetworkLists) return false
        wantsNetworkLists = false
        return true
    }

    /**
     * Whether the profile of [userId] shows the Feuille d'invitation: their invitation opened it, and it still has
     * something to offer. Forgets the invitation, shown or not, so that it is acted on once — but only once
     * [relationsAreSynced]: a link opened signed out reaches the profile before my relations do, when every reader
     * still reads as a stranger.
     */
    fun consumeInvitation(userId: String, relation: UserRelation, relationsAreSynced: Boolean): Boolean {
        if (invitingUserId != userId || !relationsAreSynced) return false
        invitingUserId = null
        return relation.isOpenToInvitation
    }

    /** The avatar at the top left of Inventaire, Listes and Réseau. The tab behind does not change. */
    fun openProfile() {
        isProfilePresented = true
    }

    fun closeProfile() {
        isProfilePresented = false
    }

    companion object {
        /** Keeps the tab, the sheet and a pending invitation across process death, as the back stacks are kept. */
        val Saver: Saver<TabRouter, Any> = listSaver(
            save = { listOf(it.selected.name, it.isProfilePresented, it.invitingUserId) },
            restore = { TabRouter(AppTab.valueOf(it[0] as String), it[1] as Boolean, it[2] as String?) },
        )
    }
}

val LocalTabRouter = staticCompositionLocalOf<TabRouter> { error("No TabRouter provided") }

package studio.lunabee.nouveaurecit.data.donation

import kotlinx.coroutines.flow.Flow
import studio.lunabee.nouveaurecit.data.UserPreferences

/**
 * Whether the card asking for a donation has been put away, by its cross or by a donation. Kept on the device,
 * not on the account: it speaks of the app, so signing out and in again does not bring it back.
 */
interface SupportCardLedger {
    val isPutAway: Flow<Boolean>

    suspend fun putAway()
}

/** The ledger in the user's preferences, under iOS's key. */
class PreferencesSupportCardLedger(private val preferences: UserPreferences) : SupportCardLedger {
    override val isPutAway: Flow<Boolean> = preferences.observeBoolean(KEY)

    override suspend fun putAway() = preferences.setBoolean(KEY, true)

    private companion object {
        const val KEY: String = "profile.supportCard.dismissed"
    }
}

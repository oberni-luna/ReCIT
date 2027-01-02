package studio.lunabee.nouveaurecit.ui.support

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.data.donation.DonationOutcome
import studio.lunabee.nouveaurecit.data.donation.DonationPrice
import studio.lunabee.nouveaurecit.data.donation.DonationRepository
import studio.lunabee.nouveaurecit.data.donation.DonationTier

/** The Profil's donation card and the sheet it opens. Google Play is asked for the prices as the Profil opens. */
class SupportViewModel(private val donations: DonationRepository) : ViewModel() {
    val showsCard: StateFlow<Boolean> = donations.showsCard
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)
    val prices: StateFlow<Map<DonationTier, DonationPrice>> = donations.prices

    private val _sheet: MutableStateFlow<SupportSheetState?> = MutableStateFlow(null)

    /** The sheet, null while it is closed. It opens on a fresh form each time. */
    val sheet: StateFlow<SupportSheetState?> = _sheet.asStateFlow()

    private val _activityRequest: MutableStateFlow<CompletableDeferred<Activity>?> = MutableStateFlow(null)

    /** Asks the sheet for the Activity it is shown in, when Google Play's own is ready to open over it. */
    val activityRequest: StateFlow<CompletableDeferred<Activity>?> = _activityRequest.asStateFlow()

    private var donation: Job? = null

    init {
        viewModelScope.launch { donations.loadPrices() }
    }

    fun dismissCard() = donations.putCardAway()

    /** Reopened over a donation Google Play has not answered yet, the sheet waits for its end rather than offering another. */
    fun openSheet() {
        _sheet.value = SupportSheetState(isDonating = donation?.isActive == true)
    }

    /** Calls the donation off unless Google Play's sheet is open: it must not pop up over the Profil. */
    fun closeSheet() {
        _sheet.value = null
        if (!donations.isGooglePlayOpen) donation?.cancel()
    }

    fun select(tier: DonationTier) {
        _sheet.update { it?.copy(selection = tier) }
    }

    fun donate() {
        val form: SupportSheetState = _sheet.value?.takeIf { !it.isDonating } ?: return
        _sheet.value = form.copy(isDonating = true, outcome = null)
        donation = viewModelScope.launch {
            val outcome: DonationOutcome? = donations.donate(form.selection, ::currentActivity)
            _sheet.update { it?.copy(isDonating = false, outcome = outcome) }
        }
    }

    /** The Activity on screen now: the one « Donner » was pressed in may be gone, after a rotation. */
    private suspend fun currentActivity(): Activity {
        val request: CompletableDeferred<Activity> = CompletableDeferred()
        _activityRequest.value = request
        return try {
            request.await()
        } finally {
            _activityRequest.value = null
        }
    }

    private companion object {
        const val STOP_TIMEOUT: Long = 5_000
    }
}

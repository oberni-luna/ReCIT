package studio.lunabee.nouveaurecit.ui.support

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    init {
        viewModelScope.launch { donations.loadPrices() }
    }

    fun dismissCard() = donations.putCardAway()

    fun openSheet() {
        _sheet.value = SupportSheetState()
    }

    fun closeSheet() {
        _sheet.value = null
    }

    fun select(tier: DonationTier) {
        _sheet.update { it?.copy(selection = tier) }
    }

    fun donate(activity: Activity) {
        val form: SupportSheetState = _sheet.value?.takeIf { !it.isDonating } ?: return
        _sheet.value = form.copy(isDonating = true, outcome = null)
        viewModelScope.launch {
            val outcome: DonationOutcome = donations.donate(activity, form.selection)
            _sheet.update { it?.copy(isDonating = false, outcome = outcome) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT: Long = 5_000
    }
}

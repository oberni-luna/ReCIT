package studio.lunabee.nouveaurecit.data.donation

import kotlinx.coroutines.flow.MutableStateFlow

class FakeSupportCardLedger : SupportCardLedger {
    override val isPutAway: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override suspend fun putAway() {
        isPutAway.value = true
    }
}

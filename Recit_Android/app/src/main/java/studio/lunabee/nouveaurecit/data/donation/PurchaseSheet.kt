package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import androidx.annotation.MainThread

/** The shop's purchase sheet for one product, ready to open. */
fun interface PurchaseSheet {
    /** Opens it over [activity]; how it ends comes through [DonationStore.updates]. False if the shop refused to open it. */
    @MainThread
    fun open(activity: Activity): Boolean
}

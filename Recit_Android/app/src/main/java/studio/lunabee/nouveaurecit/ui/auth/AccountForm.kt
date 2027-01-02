package studio.lunabee.nouveaurecit.ui.auth

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.auth.model.AccountTab
import studio.lunabee.nouveaurecit.auth.model.AuthFailure
import studio.lunabee.nouveaurecit.auth.model.FieldAvailability

/**
 * `AccountFormModel`'s state: what is typed in the account form, and what is wrong with it. One form for
 * both tabs: a name and a password already typed stay there when the other tab is picked.
 */
data class AccountForm(
    /** `false` on the welcome, its two doors over the wall. */
    val isShown: Boolean = false,
    val tab: AccountTab = AccountTab.SignIn,
    val username: FieldAvailability = FieldAvailability(FieldAvailability.Field.Username),
    val email: FieldAvailability = FieldAvailability(FieldAvailability.Field.Email),
    val password: String = "",
    val isSending: Boolean = false,
    val failure: AuthFailure? = null,
    /** Moves each time the failure is cleared: an answer to what was sent before is dropped. */
    private val attempt: Int = 0,
) {
    /** Only what is known to be wrong holds the button back, never a check that did not come back. */
    val canSubmit: Boolean
        get() = when (tab) {
            AccountTab.SignIn -> username.isFilled
            AccountTab.CreateAccount ->
                username.isFilled && !username.isRefused && email.isFilled && !email.isRefused && password.isNotEmpty()
        }

    /** The name inventaire.io has to be asked about. Only when creating an account. */
    val usernameQuery: String? get() = username.pendingQuery.takeIf { checksFields }
    val emailQuery: String? get() = email.pendingQuery.takeIf { checksFields }

    /** The field the failure is said under, or `null` when it is said under all of them. */
    val failedField: AuthFailure.SignupField?
        get() = failure?.signupField.takeIf { tab == AccountTab.CreateAccount }

    /** The failure that belongs to no field: inventaire.io does not say which one a refused sign-in is about. */
    @get:StringRes
    val formMessage: Int?
        get() = failure?.takeIf { failedField == null }?.message

    private val checksFields: Boolean get() = isShown && tab == AccountTab.CreateAccount

    /** What goes under a field: the submission's verdict when it names this one, else the live check's. */
    @StringRes
    fun message(field: AuthFailure.SignupField): Int? = when {
        tab == AccountTab.SignIn -> null
        failedField == field -> failure?.message
        else -> availability(field)?.failure?.message
    }

    fun isChecking(field: AuthFailure.SignupField): Boolean =
        tab == AccountTab.CreateAccount && availability(field)?.state == FieldAvailability.State.Checking

    fun opened(tab: AccountTab): AccountForm = copy(isShown = true, tab = tab).withoutFailure()

    fun closed(): AccountForm = copy(isShown = false).withoutFailure()

    fun picked(tab: AccountTab): AccountForm = if (tab == this.tab) this else copy(tab = tab).withoutFailure()

    fun typedUsername(text: String): AccountForm =
        if (text == username.text) this else copy(username = username.edited(text)).withoutFailure()

    fun typedEmail(text: String): AccountForm =
        if (text == email.text) this else copy(email = email.edited(text)).withoutFailure()

    fun typedPassword(text: String): AccountForm =
        if (text == password) this else copy(password = text).withoutFailure()

    /** The form on its way to inventaire.io, or `null` when it cannot leave or already has. */
    fun sent(): AccountForm? = if (isSending || !canSubmit) null else copy(isSending = true).withoutFailure()

    /** [failure] is kept only if nothing was typed, and no tab picked, since [sent] left. */
    fun refused(failure: AuthFailure, sent: AccountForm): AccountForm =
        copy(isSending = false, failure = if (sent.attempt == attempt) failure else this.failure)

    private fun withoutFailure(): AccountForm = copy(failure = null, attempt = attempt + 1)

    private fun availability(field: AuthFailure.SignupField): FieldAvailability? = when (field) {
        AuthFailure.SignupField.Username -> username
        AuthFailure.SignupField.Email -> email
        AuthFailure.SignupField.Password -> null
    }
}

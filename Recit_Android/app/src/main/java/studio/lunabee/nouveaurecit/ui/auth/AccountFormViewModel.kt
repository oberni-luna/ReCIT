package studio.lunabee.nouveaurecit.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.auth.AuthRepository
import studio.lunabee.nouveaurecit.auth.model.AccountTab
import studio.lunabee.nouveaurecit.auth.model.AuthException
import studio.lunabee.nouveaurecit.auth.model.FieldAvailability

/** `AccountFormModel`: the live checks of the [AccountForm] once typing pauses, and its submission. */
class AccountFormViewModel(private val auth: AuthRepository) : ViewModel() {
    private val _form: MutableStateFlow<AccountForm> = MutableStateFlow(AccountForm())
    val form: StateFlow<AccountForm> = _form.asStateFlow()
    private var usernameCheck: Job? = null
    private var emailCheck: Job? = null

    fun open(tab: AccountTab) {
        _form.update { it.opened(tab) }
        checkFields()
    }

    fun close() {
        _form.update { it.closed() }
        checkFields()
    }

    fun pick(tab: AccountTab) {
        _form.update { it.picked(tab) }
        checkFields()
    }

    fun onUsername(text: String) {
        _form.update { it.typedUsername(text) }
        checkUsername()
    }

    fun onEmail(text: String) {
        _form.update { it.typedEmail(text) }
        checkEmail()
    }

    fun onPassword(text: String) {
        _form.update { it.typedPassword(text) }
    }

    fun submit() {
        val sent: AccountForm = _form.value.sent() ?: return
        _form.value = sent
        viewModelScope.launch {
            try {
                when (sent.tab) {
                    AccountTab.SignIn -> auth.login(sent.username.text.trim(), sent.password)
                    AccountTab.CreateAccount -> auth.signUp(sent.username.text.trim(), sent.email.text.trim(), sent.password)
                }
                // This view model outlives the session: the next sign-out opens on the welcome, nothing typed.
                _form.value = AccountForm()
                checkFields()
            } catch (exception: AuthException) {
                _form.update { it.refused(exception.failure, sent) }
            }
        }
    }

    /** A check cut short by a tab change has no answer: it is asked again on the way back. */
    private fun checkFields() {
        checkUsername()
        checkEmail()
    }

    private fun checkUsername() {
        usernameCheck?.cancel()
        val query: String = _form.value.usernameQuery ?: return
        usernameCheck = viewModelScope.launch {
            delay(CHECK_DELAY_MS)
            val outcome: FieldAvailability.Outcome = auth.usernameAvailability(query)
            _form.update { it.copy(username = it.username.apply(outcome, query)) }
        }
    }

    private fun checkEmail() {
        emailCheck?.cancel()
        val query: String = _form.value.emailQuery ?: return
        emailCheck = viewModelScope.launch {
            delay(CHECK_DELAY_MS)
            val outcome: FieldAvailability.Outcome = auth.emailAvailability(query)
            _form.update { it.copy(email = it.email.apply(outcome, query)) }
        }
    }

    private companion object {
        /** The availability endpoints allow one request a second. */
        const val CHECK_DELAY_MS: Long = 600
    }
}

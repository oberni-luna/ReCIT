package studio.lunabee.nouveaurecit.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.auth.model.AccountTab
import studio.lunabee.nouveaurecit.auth.model.AuthFailure
import studio.lunabee.nouveaurecit.auth.model.AuthFailure.SignupField
import studio.lunabee.nouveaurecit.auth.model.FieldAvailability.Outcome

class AccountFormTest {
    private val signIn: AccountForm = AccountForm().opened(AccountTab.SignIn).typedUsername("alix").typedPassword("secret")
    private val newAccount: AccountForm = AccountForm()
        .opened(AccountTab.CreateAccount)
        .typedUsername("alix")
        .typedEmail("alix@example.org")
        .typedPassword("secret")

    private fun AccountForm.checkedUsername(outcome: Outcome): AccountForm = copy(username = username.apply(outcome, username.text))

    private fun AccountForm.failing(failure: AuthFailure): AccountForm {
        val sent: AccountForm = checkNotNull(sent())
        return sent.refused(failure, sent)
    }

    @Test
    fun each_door_opens_its_tab_and_back_returns_to_the_wall() {
        assertFalse(AccountForm().isShown)
        assertEquals(AccountTab.CreateAccount, AccountForm().opened(AccountTab.CreateAccount).tab)
        assertEquals(AccountTab.SignIn, AccountForm().opened(AccountTab.SignIn).tab)
        assertFalse(signIn.closed().isShown)
    }

    @Test
    fun what_is_typed_stays_when_the_other_tab_is_picked() {
        val back: AccountForm = signIn.picked(AccountTab.CreateAccount).picked(AccountTab.SignIn)
        assertEquals("alix", back.username.text)
        assertEquals("secret", back.password)
    }

    @Test
    fun creating_an_account_waits_for_the_three_fields() {
        assertFalse(newAccount.typedEmail("").canSubmit)
        assertFalse(newAccount.typedPassword("").canSubmit)
        assertFalse(newAccount.typedUsername(" ").canSubmit)
        assertTrue(newAccount.canSubmit)
    }

    @Test
    fun signing_in_waits_for_the_name_alone() {
        assertFalse(AccountForm().canSubmit)
        assertTrue(signIn.typedPassword("").canSubmit)
    }

    @Test
    fun a_name_already_taken_holds_the_button_back_and_says_so_under_the_name() {
        val taken: AccountForm = newAccount.checkedUsername(Outcome.Taken)
        assertEquals(R.string.signup_error_username_taken, taken.message(SignupField.Username))
        assertNull(taken.message(SignupField.Email))
        assertFalse(taken.canSubmit)
        assertNull(taken.picked(AccountTab.SignIn).message(SignupField.Username))
    }

    @Test
    fun a_check_without_an_answer_holds_nothing_back() {
        assertTrue(newAccount.checkedUsername(Outcome.Undetermined).canSubmit)
    }

    @Test
    fun fields_are_checked_only_when_creating_an_account() {
        assertNull(signIn.usernameQuery)
        assertFalse(signIn.isChecking(SignupField.Username))
        assertEquals("alix", newAccount.usernameQuery)
        assertEquals("alix@example.org", newAccount.emailQuery)
        assertTrue(newAccount.isChecking(SignupField.Email))
        assertFalse(newAccount.isChecking(SignupField.Password))
        assertNull(newAccount.closed().usernameQuery)
    }

    @Test
    fun a_check_cut_short_by_a_tab_change_is_asked_again_an_answered_one_is_not() {
        val away: AccountForm = newAccount.checkedUsername(Outcome.Available).picked(AccountTab.SignIn)
        assertNull(away.emailQuery)
        val back: AccountForm = away.picked(AccountTab.CreateAccount)
        assertEquals("alix@example.org", back.emailQuery)
        assertNull(back.usernameQuery)
    }

    @Test
    fun a_refused_sign_in_is_said_under_the_form_until_something_is_typed() {
        val refused: AccountForm = signIn.failing(AuthFailure.InvalidCredentials)
        assertEquals(R.string.auth_error_invalid_credentials, refused.formMessage)
        assertNull(refused.message(SignupField.Password))
        assertFalse(refused.isSending)
        assertEquals(refused, refused.typedPassword("secret"))
        assertNull(refused.typedPassword("secrets").failure)
        assertNull(refused.typedUsername("alixe").failure)
    }

    @Test
    fun picking_a_tab_or_going_back_clears_the_failure() {
        val refused: AccountForm = signIn.failing(AuthFailure.Network)
        assertNull(refused.picked(AccountTab.CreateAccount).failure)
        assertNull(refused.closed().failure)
        assertEquals(refused, refused.picked(AccountTab.SignIn))
    }

    @Test
    fun a_failure_that_names_a_field_is_said_under_it_alone() {
        mapOf(
            AuthFailure.UsernameTaken to SignupField.Username,
            AuthFailure.EmailTaken to SignupField.Email,
            AuthFailure.PasswordRejected to SignupField.Password,
        ).forEach { (failure, field) ->
            val refused: AccountForm = newAccount.failing(failure)
            assertEquals(field, refused.failedField)
            assertEquals(failure.message, refused.message(field))
            (SignupField.entries - field).forEach { assertNull(refused.message(it)) }
            assertNull(refused.formMessage)
        }
    }

    @Test
    fun too_many_attempts_say_to_wait_under_both_tabs() {
        listOf(signIn, newAccount).forEach { form ->
            val refused: AccountForm = form.failing(AuthFailure.RateLimited)
            assertNull(refused.failedField)
            assertEquals(R.string.auth_error_rate_limited, refused.formMessage)
        }
    }

    @Test
    fun a_second_tap_sends_nothing() {
        val sent: AccountForm? = signIn.sent()
        assertNotNull(sent)
        assertNull(sent?.sent())
        assertNull(AccountForm().sent())
    }

    @Test
    fun a_failure_that_arrives_after_a_change_is_dropped_and_frees_the_button() {
        val sent: AccountForm = checkNotNull(signIn.sent())
        listOf(sent.typedPassword("other"), sent.picked(AccountTab.CreateAccount), sent.closed()).forEach { changed ->
            val answered: AccountForm = changed.refused(AuthFailure.InvalidCredentials, sent)
            assertNull(answered.failure)
            assertFalse(answered.isSending)
        }
    }
}

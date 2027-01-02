package studio.lunabee.nouveaurecit.data.report

import studio.lunabee.nouveaurecit.BuildConfig
import studio.lunabee.nouveaurecit.R
import java.net.URLEncoder

/**
 * `Model/Report/ReportMailDraft.swift`: the mail a « Signalement » opens — who is reported, in which Échange when
 * [transactionId] is given, and by whom. Mail, because inventaire.io has no report endpoint.
 */
data class ReportMailDraft(
    val reportedUsername: String,
    val reportedUserId: String,
    val transactionId: String? = null,
    val reporterUsername: String? = null,
    val appVersion: String = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
) {
    fun subject(text: ReportText): String =
        if (transactionId == null) {
            text.get(R.string.report_subject_user, reportedUsername)
        } else {
            text.get(R.string.report_subject_transaction, reportedUsername, transactionId)
        }

    /** The invitation to describe the problem first, so the writing happens above the facts nobody would copy by hand. */
    fun body(text: ReportText): String = listOfNotNull(
        text.get(R.string.report_body_intro),
        "",
        "",
        "—",
        text.get(R.string.report_body_user, reportedUsername, reportedUserId),
        transactionId?.let { text.get(R.string.report_body_transaction, it) },
        reporterUsername?.let { text.get(R.string.report_body_reporter, it) },
        text.get(R.string.report_body_version, appVersion),
    ).joinToString("\n")

    fun mailtoUrl(text: ReportText): String =
        "mailto:$RECIPIENT?subject=${escape(subject(text))}&body=${escape(body(text))}"

    companion object {
        const val RECIPIENT: String = "ex-libris@lunabee.com"

        /** `URLEncoder` writes a space as `+`, which a mail app shows as a plus. */
        private fun escape(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}

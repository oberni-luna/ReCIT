package studio.lunabee.nouveaurecit.data.report

import androidx.annotation.StringRes

/** Resolves a string resource and its arguments, `Resources.getString` on a phone. */
fun interface ReportText {
    fun get(@StringRes id: Int, vararg args: String): String
}

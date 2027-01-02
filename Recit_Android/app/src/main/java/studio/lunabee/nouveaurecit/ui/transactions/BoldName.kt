package studio.lunabee.nouveaurecit.ui.transactions

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import studio.lunabee.nouveaurecit.data.transactions.TransactionDescription

/** The sentence with the reader's name in bold, as iOS's `**%@**`. */
internal fun boldName(sentence: String, name: String): AnnotatedString = buildAnnotatedString {
    val start: Int = sentence.lastIndexOf(name)
    if (name.isEmpty() || start < 0) {
        append(sentence)
        return@buildAnnotatedString
    }
    append(sentence.substring(0, start))
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(name) }
    append(sentence.substring(start + name.length))
}

@Composable
internal fun descriptionText(description: TransactionDescription): AnnotatedString = description.name.let { name ->
    if (name == null) AnnotatedString(stringResource(description.text)) else boldName(stringResource(description.text, name), name)
}

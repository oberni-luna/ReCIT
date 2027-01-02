package studio.lunabee.nouveaurecit.ui.editedition

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.user.AccountSettings
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.common.LocalAppContainer

/**
 * `WikidataEditNotice` (iOS feature 0070): the line at the head of « Modifier l'œuvre » and « Modifier
 * l'auteur·ice » for a work or a person of Wikidata's — « Enregistrer » publishes on Wikidata, and under
 * whose name: the reader's Wikidata account when it is linked, inventaire.io's bot otherwise.
 */
@Composable
fun WikidataEditNotice(modifier: Modifier = Modifier) {
    val account: AccountSettings? by LocalAppContainer.current.account.settings.collectAsStateWithLifecycle()
    val text: Int = if (account?.linksWikidata == true) R.string.edit_entity_wikidata_linked else R.string.edit_entity_wikidata_bot
    FormFootnote(text = stringResource(text), modifier = modifier.padding(horizontal = Spacing.large, vertical = Spacing.small))
}

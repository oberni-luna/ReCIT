package studio.lunabee.nouveaurecit.ui.book.duplicates

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.duplicates.DuplicatesReviewSummary
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SecondaryButton
import studio.lunabee.nouveaurecit.designsystem.TintedTextButton
import studio.lunabee.nouveaurecit.ui.common.LocalMessenger
import studio.lunabee.nouveaurecit.ui.common.Messenger
import studio.lunabee.nouveaurecit.ui.common.RecitTopBar
import studio.lunabee.nouveaurecit.ui.common.recitViewModel
import studio.lunabee.nouveaurecit.ui.editedition.FormActionBar
import studio.lunabee.nouveaurecit.ui.navigation.Destination
import studio.lunabee.nouveaurecit.ui.navigation.Navigator

/**
 * `EditionDuplicatesReview`: « Doublon 1 sur 2 » — which edition to keep, what differs, and the two answers at the foot.
 * After the last pair the screen goes back to « Éditions », where one snackbar says what was merged and reported.
 */
@Composable
fun EditionDuplicatesScreen(destination: Destination.EditionDuplicates, navigator: Navigator) {
    val viewModel: EditionDuplicatesViewModel = recitViewModel(key = "duplicates:${destination.workUri}:${destination.language}") {
        EditionDuplicatesViewModel(it, destination.workUri, destination.language)
    }
    val state: EditionDuplicatesUiState by viewModel.state.collectAsStateWithLifecycle()
    val messenger: Messenger = LocalMessenger.current
    val resources: Resources = LocalResources.current
    var hasLeft: Boolean by remember { mutableStateOf(false) }

    fun leave() {
        if (state.isMerging || hasLeft) return
        hasLeft = true
        summaryMessage(resources, state.summary)?.let { messenger.show(it) }
        navigator.pop()
    }

    BackHandler(onBack = ::leave)
    LaunchedEffect(state.isFinished, state.isMerging) { if (state.isFinished) leave() }

    val review: EditionDuplicateReview? = state.review
    Scaffold(
        topBar = {
            RecitTopBar(
                title = review?.let { stringResource(R.string.duplicates_review_title, it.position, it.total) }.orEmpty(),
                onBack = if (state.isMerging) null else ::leave,
                actions = {
                    if (review != null && !state.isMerging) {
                        TintedTextButton(
                            text = stringResource(R.string.duplicates_review_next),
                            onClick = { viewModel.skip(review.pair) },
                            modifier = Modifier.testTag("e2e.duplicates.next"),
                        )
                    }
                },
                containerColor = RecitTheme.colors.backgroundForm,
            )
        },
        bottomBar = { if (review != null) Answers(review, state.isMerging, viewModel) },
        containerColor = RecitTheme.colors.backgroundForm,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (review != null) {
                // One list per pair: the next one opens from its top.
                key(review.pair.id) {
                    EditionDuplicatePairForm(review, isEnabled = !state.isMerging, onKeep = { viewModel.keep(review.pair, it) })
                }
            } else {
                CircularProgressIndicator(color = RecitTheme.colors.foregroundSecondary, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun Answers(review: EditionDuplicateReview, isMerging: Boolean, viewModel: EditionDuplicatesViewModel) {
    FormActionBar(
        text = stringResource(R.string.duplicates_review_merge),
        onClick = { viewModel.merge(review.pair, review.choices.first { it.isKept }.facts) },
        enabled = true,
        isLoading = isMerging,
        buttonTag = "e2e.duplicates.merge",
    ) {
        SecondaryButton(
            text = stringResource(R.string.duplicates_review_not_the_same),
            onClick = { viewModel.markNotTheSame(review.pair) },
            enabled = !isMerging,
            modifier = Modifier.fillMaxWidth().testTag("e2e.duplicates.notTheSame"),
        )
    }
}

/** `DuplicatesReviewSummary.message`: `null` when nothing was sent. */
private fun summaryMessage(resources: Resources, summary: DuplicatesReviewSummary): String? = listOf(
    R.plurals.duplicates_summary_merged to summary.merged,
    R.plurals.duplicates_summary_reported to summary.reported,
)
    .filter { (_, count) -> count > 0 }
    .joinToString(" ") { (sentence, count) -> resources.getQuantityString(sentence, count, count) }
    .ifEmpty { null }

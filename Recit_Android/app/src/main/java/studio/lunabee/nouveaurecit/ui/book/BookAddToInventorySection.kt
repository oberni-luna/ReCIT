package studio.lunabee.nouveaurecit.ui.book

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.inventory.BookAdditionButton
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * `BookAddToInventorySection`: the primary button under the summary and the authors, on the screen's own
 * ground. It spins while the book is being added, from here or from the « … » menu.
 */
internal fun LazyListScope.addToInventory(button: BookAdditionButton, onAdd: () -> Unit) {
    if (button == BookAdditionButton.Absent) return
    item(key = "add-to-inventory") {
        PrimaryButton(
            text = stringResource(R.string.action_add_to_inventory),
            onClick = onAdd,
            modifier = Modifier
                .padding(start = Spacing.medium, end = Spacing.medium, top = Spacing.large)
                .testTag("e2e.book.addToInventory.cta"),
            isLoading = button == BookAdditionButton.Running,
        )
    }
}

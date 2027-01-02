package studio.lunabee.nouveaurecit.data.transactions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** `TransactionStateMachineTests`. */
class TransactionStateMachineTest {
    private fun moves(
        state: TransactionState,
        role: TransactionRole,
        type: TransactionType = TransactionType.Lending,
    ): Map<TransactionEvent, TransactionState> = TransactionStateMachine.available(type, state, role).associate { it.event to it.to }

    @Test
    fun a_request_is_accepted_or_declined_by_the_owner_and_cancelled_by_the_requester() {
        assertEquals(
            mapOf(TransactionEvent.Accept to TransactionState.Accepted, TransactionEvent.Reject to TransactionState.Declined),
            moves(TransactionState.Requested, TransactionRole.Owner),
        )
        assertEquals(
            mapOf(TransactionEvent.Cancel to TransactionState.Cancelled),
            moves(TransactionState.Requested, TransactionRole.Requester),
        )
    }

    @Test
    fun an_accepted_one_is_confirmed_by_the_requester_and_cancelled_by_either() {
        assertEquals(
            mapOf(TransactionEvent.Confirm to TransactionState.Confirmed, TransactionEvent.Cancel to TransactionState.Cancelled),
            moves(TransactionState.Accepted, TransactionRole.Requester),
        )
        assertEquals(
            mapOf(TransactionEvent.Cancel to TransactionState.Cancelled),
            moves(TransactionState.Accepted, TransactionRole.Owner),
        )
    }

    @Test
    fun a_confirmed_loan_is_closed_by_the_owner_alone() {
        assertEquals(mapOf(TransactionEvent.Close to TransactionState.Returned), moves(TransactionState.Confirmed, TransactionRole.Owner))
        assertTrue(moves(TransactionState.Confirmed, TransactionRole.Requester).isEmpty())
    }

    @Test
    fun a_finished_one_offers_nothing_to_anyone() {
        val ended: Set<TransactionState> = setOf(TransactionState.Returned, TransactionState.Declined, TransactionState.Cancelled)
        val finishedByType: Map<TransactionType, Set<TransactionState>> = mapOf(
            TransactionType.Lending to ended,
            TransactionType.Giving to ended + TransactionState.Confirmed,
            TransactionType.Selling to ended + TransactionState.Confirmed,
        )
        for ((type, finished) in finishedByType) {
            assertEquals("$type", finished, TransactionState.entries.filter { it.isFinished(type) }.toSet())
            for (state in finished) for (role in TransactionRole.entries) {
                assertTrue("$type/$state/$role", moves(state, role, type).isEmpty())
            }
        }
    }

    @Test
    fun a_gift_and_a_sale_move_like_a_loan_until_received() {
        for (type in listOf(TransactionType.Giving, TransactionType.Selling)) for (role in TransactionRole.entries) {
            for (state in listOf(TransactionState.Requested, TransactionState.Accepted)) {
                assertEquals("$type/$state/$role", moves(state, role), moves(state, role, type))
            }
        }
    }

    @Test
    fun each_side_has_one_step_forward_and_one_way_out_at_most() {
        for (state in TransactionState.entries) for (role in TransactionRole.entries) {
            val (forward, wayOut) = moves(state, role).keys.partition { it.isDefault }
            assertTrue("$state/$role", forward.size <= 1 && wayOut.size <= 1)
        }
    }

    @Test
    fun someone_outside_the_transaction_can_do_nothing() {
        val transaction = transactionEntity(state = TransactionState.Requested)
        assertTrue(transaction.availableTransitions("sacha").isEmpty())
        assertTrue(transaction.availableTransitions(null).isEmpty())
        assertEquals(listOf(TransactionEvent.Cancel), transaction.availableTransitions("me").map { it.event })
    }
}

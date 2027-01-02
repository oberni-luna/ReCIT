package studio.lunabee.nouveaurecit.data.transactions

/** What I have been writing to each Échange, for a sync to leave alone those written to since it began. */
class TransactionWrites {
    /** The writes begun on each Échange since launch, and the Échanges that had one unanswered. */
    data class Moment(private val begun: Map<String, Int>, private val unanswered: Set<String>) {
        fun isUntouched(transactionId: String, now: Moment): Boolean =
            transactionId !in unanswered && begun[transactionId] == now.begun[transactionId]
    }

    private val begun: MutableMap<String, Int> = mutableMapOf()
    private val answered: MutableMap<String, Int> = mutableMapOf()

    @Synchronized
    fun begin(transactionId: String) {
        begun[transactionId] = (begun[transactionId] ?: 0) + 1
    }

    @Synchronized
    fun end(transactionId: String) {
        answered[transactionId] = (answered[transactionId] ?: 0) + 1
    }

    @Synchronized
    fun now(): Moment = Moment(begun = begun.toMap(), unanswered = begun.filter { (id, count) -> answered[id] != count }.keys)
}

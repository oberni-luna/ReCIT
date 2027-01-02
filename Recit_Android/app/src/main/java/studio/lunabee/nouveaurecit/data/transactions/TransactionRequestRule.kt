package studio.lunabee.nouveaurecit.data.transactions

import studio.lunabee.nouveaurecit.data.db.ItemRow

/**
 * `Model/Transaction/TransactionRequestRule.swift`: whether a friend's copy may be asked for — not when I
 * own a copy of the same edition. Built from every copy of the work, mine included; while who I am is
 * unknown, no copy is mine and each may be asked for.
 */
class TransactionRequestRule(copies: List<ItemRow>, myUserId: String?) {
    private val myEditionUris: Set<String> = copies.filter { it.item.ownerId == myUserId }.map { it.item.editionUri }.toSet()

    /** Whether the long press offers to ask for a copy of [editionUri]. */
    fun isRequestOffered(editionUri: String): Boolean = editionUri !in myEditionUris
}

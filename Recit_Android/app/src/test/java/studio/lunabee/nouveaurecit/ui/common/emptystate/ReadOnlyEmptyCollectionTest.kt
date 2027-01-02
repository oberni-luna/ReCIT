package studio.lunabee.nouveaurecit.ui.common.emptystate

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadOnlyEmptyCollectionTest {
    @Test
    fun aFriendsEmptyShelfNamesThem() {
        val message: Int = ReadOnlyEmptyCollection.Shelf.message(ownerName = "lea")
        assertEquals("lea n’a pas encore rangé de livre sur cette étagère.", EmptyStateStrings.French.get(message, "lea"))
        assertEquals("lea hasn’t shelved any book here yet.", EmptyStateStrings.English.get(message, "lea"))
    }

    @Test
    fun aFriendsEmptyListNamesThem() {
        val message: Int = ReadOnlyEmptyCollection.List.message(ownerName = "lea")
        assertEquals("lea n’a pas encore ajouté de livre à cette liste.", EmptyStateStrings.French.get(message, "lea"))
        assertEquals("lea hasn’t added any book to this list yet.", EmptyStateStrings.English.get(message, "lea"))
    }

    @Test
    fun aShelfWhoseOwnerIsUnknownNamesNobody() {
        val message: Int = ReadOnlyEmptyCollection.Shelf.message(ownerName = null)
        assertEquals("Personne n’a encore rangé de livre sur cette étagère.", EmptyStateStrings.French.get(message))
        assertEquals("Nobody has shelved any book here yet.", EmptyStateStrings.English.get(message))
    }

    @Test
    fun aListWhoseCreatorIsUnknownNamesNobody() {
        val message: Int = ReadOnlyEmptyCollection.List.message(ownerName = null)
        assertEquals("Aucun livre n’a encore été ajouté à cette liste.", EmptyStateStrings.French.get(message))
        assertEquals("No book has been added to this list yet.", EmptyStateStrings.English.get(message))
    }
}

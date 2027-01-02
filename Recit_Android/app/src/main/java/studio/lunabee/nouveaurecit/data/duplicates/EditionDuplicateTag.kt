package studio.lunabee.nouveaurecit.data.duplicates

/** What an edition's row says in « Éditions ». */
enum class EditionDuplicateTag {
    SameIsbn,
    Probable,

    /** inventaire.io's team has an open merge task about it. */
    Reported,
    ;

    companion object {
        fun of(reason: EditionDuplicateReason): EditionDuplicateTag = when (reason) {
            EditionDuplicateReason.SameIsbn -> SameIsbn
            EditionDuplicateReason.Probable -> Probable
        }
    }
}

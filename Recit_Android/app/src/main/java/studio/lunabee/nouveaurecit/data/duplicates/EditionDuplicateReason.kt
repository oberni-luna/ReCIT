package studio.lunabee.nouveaurecit.data.duplicates

/** Why two editions of one work look like the same book. */
enum class EditionDuplicateReason {
    /** Both carry the same ISBN, once ISBN-10 and ISBN-13 are read in one form. */
    SameIsbn,

    /** One at least has no ISBN, and both name the same publisher and the same year. */
    Probable,
}

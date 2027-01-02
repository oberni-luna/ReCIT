package studio.lunabee.nouveaurecit.data.creation

import studio.lunabee.nouveaurecit.data.ContentLanguage
import studio.lunabee.nouveaurecit.data.model.EntityLabel
import java.util.UUID

/**
 * `EntityEdit` (iOS feature 0057): a work or a person as « Modifier l'œuvre » and « Modifier
 * l'auteur·ice » change it — its labels, a title or a name per language, and every property of its
 * catalogue — against what inventaire.io holds. No opinion about the network, like [EditionEdit]: the form
 * fills it, `EntityCreationRepository.saveEntity` runs the steps it lists and tells it which ones landed.
 *
 * Each screen saves its own entity: the people a claim names that inventaire.io does not have are created
 * first, then the claims go one at a time, then the labels. What landed moves into [original] and
 * [originalLabels], so a retry sends only what is left.
 *
 * A Wikidata work or person opens like one of inventaire.io's own ([canEdit]): inventaire.io sends the change on
 * to Wikidata, and its properties name Wikidata entities only ([linksWikidataOnly]).
 *
 * Immutable. Open one with [open]; change [properties] with [copy], the labels through the functions below.
 */
data class EntityEdit(
    val uri: String,
    /** The labels as inventaire.io holds them, after every one that landed, keyed by language. */
    val originalLabels: Map<String, String>,
    /**
     * The labels the form shows: the one that names the entity, its original language's, then those the reader
     * adds. The others stay in [originalLabels]: a Wikidata entity has up to a hundred.
     */
    val labels: List<Label>,
    /** The properties as inventaire.io holds them, after every claim that landed. */
    val original: EditionProperties,
    val properties: EditionProperties,
    /** The language a person created from the form is labelled in: the entity's own. */
    val labelLanguage: String,
    /**
     * The request of the last save on a Wikidata entity that got no clear answer: it may have landed, and sent
     * again it would state the same thing twice. `null` once the entity was read again ([settled]).
     */
    val unconfirmed: EditionEditStep? = null,
) {
    /** One label: the title or the name in one language. */
    data class Label(val language: String, val value: String) {
        val trimmedValue: String get() = value.trim()
    }

    val catalogue: EditionPropertyCatalogue get() = properties.catalogue

    val isEditable: Boolean get() = canEdit(uri)

    /** The name the screen and the rows beneath it show: the first label that says something. */
    val displayName: String get() = labels.map { it.trimmedValue }.firstOrNull { it.isNotEmpty() }.orEmpty()

    /** The name as inventaire.io holds it: the first label that landed, in the screen's order. */
    val savedName: String
        get() = labels.firstNotNullOfOrNull { label -> originalLabels[label.language]?.trim()?.takeIf { it.isNotEmpty() } }.orEmpty()

    // Labels

    /** The languages a label can be written in, less those shown. The entity may have one in them: [addingLabel] shows it. */
    val addableLanguages: List<String>
        get() = LABEL_LANGUAGES.filter { language -> labels.none { it.language == language } }

    /** Shows the label in [language]: the one the entity has, or an empty one for the reader to fill. */
    fun addingLabel(language: String): EntityEdit =
        if (labels.any { it.language == language }) this else copy(labels = labels + Label(language, originalLabels[language].orEmpty()))

    fun withLabel(language: String, value: String): EntityEdit =
        copy(labels = labels.map { if (it.language == language) it.copy(value = value) else it })

    // What there is to send

    /** The labels changed or added. One emptied is not sent: `update-label` cannot take a label away. */
    val labelUpdates: List<EntityLabelUpdate>
        get() = labels.mapNotNull { label ->
            val value: String = label.trimmedValue
            if (value.isEmpty() || value == originalLabels[label.language]?.trim()) return@mapNotNull null
            EntityLabelUpdate(uri = uri, lang = label.language, value = value)
        }

    val claimUpdates: List<EditionClaimUpdate> get() = properties.updates(original, uri)

    /** An unanswered request counts, even undone since: it may have landed, and only a save finds out. */
    val hasChanges: Boolean get() = unconfirmed != null || labelUpdates.isNotEmpty() || properties.differs(original)

    /** Whether there is something to send, and it can be sent: no label it had emptied, and a name left to show. */
    val isSaveable: Boolean
        get() = isEditable &&
            hasChanges &&
            displayName.isNotEmpty() &&
            labels.all { originalLabels[it.language] == null || it.trimmedValue.isNotEmpty() }

    /** The next request of the save, or `null` once everything has landed. */
    val nextStep: EditionEditStep?
        get() {
            for (pending in properties.pendingEntities) {
                val kind: EntityCreationKind = EntityCreationKind.of(pending.property, publisherUri = null) ?: continue
                return EditionEditStep.CreateEntity(pending.entity.id, pending.entity.trimmedLabel, labelLanguage, kind)
            }
            claimUpdates.firstOrNull()?.let { return EditionEditStep.Claim(it) }
            return labelUpdates.firstOrNull()?.let { EditionEditStep.Label(it) }
        }

    // What landed

    fun entityCreated(id: UUID, uri: String): EntityEdit = copy(properties = properties.entityCreated(id, uri))

    /**
     * On Wikidata the rank is a detail of the series' statement and goes with it: once a series is taken away,
     * the rank is no longer held. It is sent again after the new series, and dropped when none is left to carry it.
     */
    fun landed(update: EditionClaimUpdate): EntityEdit {
        val landed: EntityEdit = copy(original = original.apply(update, properties))
        val tookSeriesAway: Boolean = update.property == WorkProperties.Series.uri && update.oldValue != null
        if (!tookSeriesAway || !linksWikidataOnly(uri)) return landed
        return landed.copy(
            original = landed.original.setLiteral(null, WorkProperties.SeriesOrdinal),
            properties = if (properties.values(WorkProperties.Series).isEmpty()) properties.setLiteral(null, WorkProperties.SeriesOrdinal) else properties,
        )
    }

    fun landed(update: EntityLabelUpdate): EntityEdit = copy(originalLabels = originalLabels + (update.lang to update.value))

    /**
     * Clears the doubt [unconfirmed] left, against the entity read again: the request that got no answer, and
     * any other change, moves into [original] or [originalLabels] when [held] or [heldLabels] already show it.
     */
    fun settled(heldLabels: Map<String, String>, held: EditionProperties): EntityEdit {
        val unansweredClaim: EditionClaimUpdate? = (unconfirmed as? EditionEditStep.Claim)?.update
        val unansweredLabel: EntityLabelUpdate? = (unconfirmed as? EditionEditStep.Label)?.update
        val claimed: EntityEdit = (listOfNotNull(unansweredClaim) + claimUpdates)
            .distinct()
            .filter(held::shows)
            .fold(copy(unconfirmed = null)) { edit, update -> edit.landed(update) }
        return (listOfNotNull(unansweredLabel) + claimed.labelUpdates)
            .distinct()
            .filter { it.value == heldLabels[it.lang]?.trim() }
            .fold(claimed) { edit, update -> edit.landed(update) }
    }

    /** Shows a person this entity names under a new name: one just renamed in « Modifier l'auteur·ice ». */
    fun rename(uri: String, label: String): EntityEdit =
        copy(original = original.rename(uri, label), properties = properties.rename(uri, label))

    // Showing

    /** A work as « Édition de » lists it, as far as inventaire.io holds it: its title, and the authors it names. */
    val editionWork: EditionWork
        get() = EditionWork(
            uri = uri,
            title = savedName,
            authors = original.entities(WorkProperties.Author).mapNotNull { author ->
                author.uri?.let { NewBookAuthor(name = author.trimmedLabel, uri = it) }
            },
            titleLanguage = labels.firstOrNull()?.language,
        )

    companion object {
        /**
         * The languages offered by « Ajouter dans une autre langue »: those the app's readers most often
         * write in. Any other is added on the website.
         */
        val LABEL_LANGUAGES: List<String> = listOf(
            "fr", "en", "de", "es", "it", "pt", "nl", "ca", "eu", "br", "oc", "sv", "da", "nb", "fi",
            "pl", "cs", "ru", "uk", "bg", "el", "tr", "ar", "he", "ja", "zh", "ko",
        )

        /**
         * The entity as it opens: the label that names it, then its original language's; and its properties, as
         * read and as the form will change them. [labels] has to hold every label the entity has: one left out
         * would be offered as missing, and written over unseen.
         */
        fun open(
            uri: String,
            labels: Map<String, String>,
            properties: EditionProperties,
            originalLanguage: String? = null,
            preferredLanguage: String = ContentLanguage.preferred,
        ): EntityEdit {
            val shown: String? = EntityLabel.language(labels, originalLanguage, preferredLanguage)
            val original: String? = originalLanguage?.takeIf { !labels[it].isNullOrBlank() }
            return EntityEdit(
                uri = uri,
                originalLabels = labels,
                labels = listOfNotNull(shown, original).distinct().map { Label(it, labels[it].orEmpty()) },
                original = properties,
                properties = properties,
                labelLanguage = shown ?: originalLanguage ?: ResolveRequestBuilder.defaultLabelLanguage,
            )
        }

        /**
         * Whether the work or person behind this uri opens in « Modifier l'œuvre » or « Modifier
         * l'auteur·ice »: inventaire.io's own, and Wikidata's — which inventaire.io changes on Wikidata, under
         * the reader's Wikidata account when it is linked, with its bot otherwise.
         */
        fun canEdit(uri: String?): Boolean = uri != null && (uri.startsWith("inv:") || linksWikidataOnly(uri))

        /**
         * Whether its properties may name only Wikidata entities: inventaire.io refuses to link a Wikidata
         * entity to one of its own (« wikidata entities can't link to inventaire entities »), which rules out
         * creating one from its form too.
         */
        fun linksWikidataOnly(uri: String): Boolean = uri.startsWith("wd:")
    }
}

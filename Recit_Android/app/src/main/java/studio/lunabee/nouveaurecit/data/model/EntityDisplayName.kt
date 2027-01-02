package studio.lunabee.nouveaurecit.data.model

import studio.lunabee.nouveaurecit.network.dto.EntityResultDto
import studio.lunabee.nouveaurecit.network.dto.WikidataProperty

/** The name shown for an entity an edition names: its label, or — for a collection, which has none — its title. */
val EntityResultDto.displayName: String?
    get() = EntityLabel.resolve(labels, originalLang) ?: claimString(WikidataProperty.TITLE)

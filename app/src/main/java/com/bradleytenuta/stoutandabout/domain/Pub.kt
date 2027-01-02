package com.bradleytenuta.stoutandabout.domain

import com.mapbox.geojson.Feature

/**
 * Represents a Pub entity, wrapping a Mapbox GeoJSON Feature.
 */
data class Pub(
    val feature: Feature
) {
    val id: String? = feature.id()
    val canonicalId: String
        get() = id?.trim()?.takeIf { it.isNotEmpty() }
            ?: "unnamed_${displayName}_${postcode.orEmpty()}".hashCode().toString()
    val name: String? = feature.getStringPropertyOrNull("name")
    val displayName: String
        get() = name?.trim()?.takeIf { it.isNotEmpty() } ?: UNNAMED_PUB_DISPLAY_NAME
    val amenity: String? = feature.getStringPropertyOrNull("amenity")
    val country: String? = feature.getStringPropertyOrNull("addr:country")
    val city: String? = feature.getStringPropertyOrNull("addr:city")
    val street: String? = feature.getStringPropertyOrNull("addr:street")
    val houseNumber: String? = feature.getStringPropertyOrNull("addr:housenumber")
    val postcode: String? = feature.getStringPropertyOrNull("addr:postcode")
        ?: feature.getStringPropertyOrNull("postal_code")
    val brand: String? = feature.getStringPropertyOrNull("brand")
    val brandWikidata: String? = feature.getStringPropertyOrNull("brand:wikidata")
    val brandWikipedia: String? = feature.getStringPropertyOrNull("brand:wikipedia")
    val brewery: String? = feature.getStringPropertyOrNull("brewery")
    val building: String? = feature.getStringPropertyOrNull("building")
    val checkDate: String? = feature.getStringPropertyOrNull("check_date")
    val type: String? = feature.getStringPropertyOrNull("type")
    val note: String? = feature.getStringPropertyOrNull("note")
    val realAle: String? = feature.getStringPropertyOrNull("real_ale")
    val toilets: String? = feature.getStringPropertyOrNull("toilets")
    val toiletsAccess: String? = feature.getStringPropertyOrNull("toilets:access")
    val wikidata: String? = feature.getStringPropertyOrNull("wikidata")

    override fun toString(): String {
        return "Pub(name=$displayName, id=$id, postcode=$postcode)"
    }

    companion object {
        const val UNNAMED_PUB_DISPLAY_NAME = "Unnamed Local Pub"

        private fun Feature.getStringPropertyOrNull(key: String): String? {
            val element = getProperty(key) ?: return null
            return if (element.isJsonPrimitive) element.asString else null
        }
    }
}

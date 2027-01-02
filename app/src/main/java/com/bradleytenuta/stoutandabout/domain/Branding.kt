package com.bradleytenuta.stoutandabout.domain

/**
 * Defines branding options for pubs.
 */
enum class Branding(
    val brandName: String,
    val iconPath: String
) {
    GREENE_KING(
        brandName = "Greene King",
        iconPath = "branding/greene-king.png"
    ),
    WETHERSPOON(
        brandName = "Wetherspoon",
        iconPath = "branding/wetherspoon.png"
    ),
    DEFAULT(
        brandName = "",
        iconPath = "branding/default.png"
    );

    companion object {
        fun fromBrandName(brand: String?): Branding {
            val normalized = brand?.trim()?.takeIf { it.isNotEmpty() } ?: return DEFAULT
            entries.firstOrNull {
                it != DEFAULT && it.brandName.equals(normalized, ignoreCase = true)
            }?.let { return it }
            return entries.firstOrNull {
                it != DEFAULT && normalized.contains(it.brandName, ignoreCase = true)
            } ?: DEFAULT
        }
    }
}

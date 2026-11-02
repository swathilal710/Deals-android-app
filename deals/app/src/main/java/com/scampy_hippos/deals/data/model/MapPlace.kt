package com.scampy_hippos.deals.data.model

/** Kinds of important places the Safety Net map can show alongside contacts. */
enum class MapPlaceKind(val label: String) {
    SHELTER("Shelter")
    // TODO(map): police, hospitals, safe spaces... as places are added
}

/** A fixed place on the Safety Net map, e.g. a shelter. Not a person. */
data class MapPlace(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val kind: MapPlaceKind,
    val address: String = "",
    val phone: String = "",
    val serves: String = "" // who it's for and when, e.g. "Women 18+ · 24/7"
) {
    /** Shown when the pin is tapped. */
    val details: String get() = listOf(serves, phone).filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * A shelter you reach by phone only. Domestic-violence shelters keep their addresses private so
 * abusers can't find them - they're never put on the map; the line tells callers where to go.
 */
data class ShelterLine(
    val name: String,
    val phone: String,
    val serves: String
)

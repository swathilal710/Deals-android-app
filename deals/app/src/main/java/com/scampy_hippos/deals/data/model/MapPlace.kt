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
    val details: String = "" // address, phone, hours - shown when the pin is tapped
)

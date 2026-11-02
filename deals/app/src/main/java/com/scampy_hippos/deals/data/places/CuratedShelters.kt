package com.scampy_hippos.deals.data.places

import com.scampy_hippos.deals.data.model.MapPlace
import com.scampy_hippos.deals.data.model.MapPlaceKind
import com.scampy_hippos.deals.data.model.ShelterLine

// ============================================================================
// CURATED SHELTERS (Edmonton)
// Hand-checked list for the Safety Net map. Only shelters that publish their street address are
// pinned; domestic-violence shelters keep theirs confidential and are listed by phone only.
//
// Last checked: 2026-11-02. Sources: Hope Mission (hopemission.com/locations/edmonton), City of
// Edmonton Winter Shelter Resource Card, Alberta SCSS Edmonton shelter card, Edmonton Police HELP
// resource list, CMHA Edmonton 211 lists, Alberta Council of Women's Shelters (acws.ca).
// Coordinates geocoded from the street addresses with OpenStreetMap.
// Re-check numbers and addresses every few months - shelters move and phone lines change.
// ============================================================================

const val SHELTERS_LAST_CHECKED = "November 2026"

/** Emergency shelters with public addresses - shown as pins. */
val curatedShelters = listOf(
    MapPlace(
        id = "e4c-weac",
        name = "Women's Emergency Accommodation Centre (e4c)",
        latitude = 53.5435452,
        longitude = -113.4824499,
        kind = MapPlaceKind.SHELTER,
        address = "9611 101A Ave NW",
        phone = "780-423-5302",
        serves = "Women 18+ (no children) · 24/7"
    ),
    MapPlace(
        id = "hope-karis",
        name = "Karis Centre (Hope Mission)",
        latitude = 53.5447911,
        longitude = -113.5052686,
        kind = MapPlaceKind.SHELTER,
        address = "10302 107 St NW",
        phone = "780-229-3475",
        serves = "Women · 24/7"
    ),
    MapPlace(
        id = "hope-bruce-reith",
        name = "Bruce Reith Centre (Hope Mission)",
        latitude = 53.5500059,
        longitude = -113.4912895,
        kind = MapPlaceKind.SHELTER,
        address = "9908 106 Ave NW",
        phone = "780-422-2018",
        serves = "Men, women and couples"
    ),
    MapPlace(
        id = "hope-herb-jamieson",
        name = "Herb Jamieson Centre (Hope Mission)",
        latitude = 53.5487891,
        longitude = -113.4924495,
        kind = MapPlaceKind.SHELTER,
        address = "10014 105A Ave NW",
        phone = "780-422-2018",
        serves = "Men · 24/7"
    )
)

/** Domestic-violence shelters and crisis lines with confidential locations - phone only, never pinned. */
val confidentialShelterLines = listOf(
    ShelterLine(
        name = "Alberta shelter line (ACWS)",
        phone = "1-866-331-3933",
        serves = "Toll-free · connects you to the nearest women's shelter"
    ),
    ShelterLine(
        name = "WIN House",
        phone = "780-479-0058",
        serves = "Women, children and gender-diverse people leaving violence · 24/7 crisis line"
    ),
    ShelterLine(
        name = "Lurana Shelter",
        phone = "780-424-5875",
        serves = "Women and children leaving violence · 24/7 crisis line"
    ),
    ShelterLine(
        name = "A Safe Place (Sherwood Park)",
        phone = "780-464-7233",
        serves = "Women and children leaving violence · 24/7 crisis line"
    ),
    ShelterLine(
        name = "SAGE Seniors Safe House",
        phone = "780-702-1520",
        serves = "Older adults leaving abuse"
    )
)

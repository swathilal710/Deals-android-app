package com.scampy_hippos.deals.ui.browser

/** A site the private browser can open straight to. */
data class BrowserLink(val name: String, val url: String)

/** Domestic violence shelters and crisis lines in Edmonton (DomesticShelters.org directory). */
val edmontonShelterDirectoryLink = BrowserLink("Shelters in Edmonton", "https://www.domesticshelters.org/help/ab/edmonton")

/**
 * Major Canadian banks' personal banking home pages (each has a Sign In button).
 * Home pages rather than deep sign-in links, since banks move those around.
 */
val canadianBankLinks = listOf(
    BrowserLink("RBC Royal Bank", "https://www.rbcroyalbank.com/"),
    BrowserLink("TD Canada Trust", "https://www.td.com/ca/en/personal-banking"),
    BrowserLink("Scotiabank", "https://www.scotiabank.com/ca/en/personal.html"),
    BrowserLink("BMO", "https://www.bmo.com/main/personal/"),
    BrowserLink("CIBC", "https://www.cibc.com/en/personal-banking.html"),
    BrowserLink("National Bank", "https://www.nbc.ca/"),
    BrowserLink("Desjardins", "https://www.desjardins.com/"),
    BrowserLink("Tangerine", "https://www.tangerine.ca/"),
    BrowserLink("Simplii Financial", "https://www.simplii.com/")
)

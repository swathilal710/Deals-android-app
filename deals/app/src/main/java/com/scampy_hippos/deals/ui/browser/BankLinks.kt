package com.scampy_hippos.deals.ui.browser

/** A site the private browser can open straight to. */
data class BankLink(val name: String, val url: String)

/**
 * Major Canadian banks' personal banking home pages (each has a Sign In button).
 * Home pages rather than deep sign-in links, since banks move those around.
 */
val canadianBankLinks = listOf(
    BankLink("RBC Royal Bank", "https://www.rbcroyalbank.com/"),
    BankLink("TD Canada Trust", "https://www.td.com/ca/en/personal-banking"),
    BankLink("Scotiabank", "https://www.scotiabank.com/ca/en/personal.html"),
    BankLink("BMO", "https://www.bmo.com/main/personal/"),
    BankLink("CIBC", "https://www.cibc.com/en/personal-banking.html"),
    BankLink("National Bank", "https://www.nbc.ca/"),
    BankLink("Desjardins", "https://www.desjardins.com/"),
    BankLink("Tangerine", "https://www.tangerine.ca/"),
    BankLink("Simplii Financial", "https://www.simplii.com/")
)

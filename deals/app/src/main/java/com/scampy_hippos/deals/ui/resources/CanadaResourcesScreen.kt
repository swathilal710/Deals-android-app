package com.scampy_hippos.deals.ui.resources

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple

private val LavenderHeader = Color(0xFFE2D5F8)
private val DarkPurple = Color(0xFF343063)
private val AccentPurple = Color(0xFFC9A8EE)
private val SoftPurple = Color(0xFFE5CEF7)

data class ResourceContact(
    val organizationName: String,
    val phoneNumber: String,
    val description: String,
    val isTextAvailable: Boolean = false,
    val is24_7: Boolean = true,
    val websiteUrl: String? = null,
    val articleTitle: String? = null,
    val articleUrl: String? = null,
    val socialMediaHandle: String? = null,
    val socialMediaUrl: String? = null
)

data class ProvinceResources(
    val provinceName: String,
    val code: String,
    val emblem: String,
    val contacts: List<ResourceContact>
)

val CanadianEmergencyResources = listOf(
    // 1. Alberta (First)
    ProvinceResources(
        provinceName = "Alberta",
        code = "AB",
        emblem = "🏔️ Alberta",
        contacts = listOf(
            ResourceContact(
                organizationName = "24/7 Family Violence Info Line",
                phoneNumber = "310-1818",
                description = "Free, confidential 24/7 support in 170+ languages across Alberta.",
                isTextAvailable = true,
                websiteUrl = "https://www.alberta.ca/family-violence-find-supports",
                articleTitle = "Alberta Safety Planning & Emergency Shelter Guide",
                articleUrl = "https://www.alberta.ca/family-violence-prevention-resources",
                socialMediaHandle = "@AlbertaGov",
                socialMediaUrl = "https://x.com/AlbertaGov"
            ),
            ResourceContact(
                organizationName = "Alberta Community Helpline",
                phoneNumber = "211",
                description = "24/7 shelter locator, family violence outreach, and emergency community support.",
                isTextAvailable = true,
                websiteUrl = "https://ab.211.ca",
                articleTitle = "Finding Emergency Housing & Crisis Care in Alberta",
                articleUrl = "https://ab.211.ca/how-we-can-help/",
                socialMediaHandle = "@211Alberta",
                socialMediaUrl = "https://facebook.com/211Alberta"
            ),
            ResourceContact(
                organizationName = "Child Abuse Helpline (Alberta)",
                phoneNumber = "1-800-387-5437",
                description = "24/7 provincial crisis line for reporting child safety & intervention concerns.",
                websiteUrl = "https://www.alberta.ca/child-abuse-prevention"
            ),
            ResourceContact(
                organizationName = "Mental Health Help Line (AHS)",
                phoneNumber = "1-877-303-2642",
                description = "24/7 Alberta Health Services crisis counseling and mental health support.",
                websiteUrl = "https://www.albertahealthservices.ca"
            )
        )
    ),

    // 2. British Columbia
    ProvinceResources(
        provinceName = "British Columbia",
        code = "BC",
        emblem = "🌲 British Columbia",
        contacts = listOf(
            ResourceContact(
                organizationName = "VictimLinkBC",
                phoneNumber = "1-800-563-0808",
                description = "24/7 confidential victim support service for domestic and sexual violence.",
                isTextAvailable = true,
                websiteUrl = "https://www2.gov.bc.ca/gov/content/justice/criminal-justice/victimlinkbc",
                articleTitle = "VictimLinkBC Safety & Victims Rights Guide",
                articleUrl = "https://www2.gov.bc.ca/gov/content/safety",
                socialMediaHandle = "@BCGovNews",
                socialMediaUrl = "https://x.com/BCGovNews"
            ),
            ResourceContact(
                organizationName = "BC Crisis & Shelter Line",
                phoneNumber = "211",
                description = "24/7 provincial community helpline and emergency shelter referral.",
                websiteUrl = "https://bc.211.ca"
            ),
            ResourceContact(
                organizationName = "KUU-US Crisis Line (Indigenous BC)",
                phoneNumber = "1-800-588-8717",
                description = "24/7 culturally safe First Nations and Indigenous crisis response in BC.",
                websiteUrl = "https://www.kuu-uscrisisline.com"
            )
        )
    ),

    // 3. Saskatchewan
    ProvinceResources(
        provinceName = "Saskatchewan",
        code = "SK",
        emblem = "🌾 Saskatchewan",
        contacts = listOf(
            ResourceContact(
                organizationName = "Saskatchewan Domestic Violence Helpline",
                phoneNumber = "211",
                description = "24/7 PATHS crisis line connecting to women's shelters and safety outreach.",
                websiteUrl = "https://sk.211.ca",
                articleTitle = "PATHS Abuse Prevention Resources",
                articleUrl = "https://pathssk.org",
                socialMediaHandle = "@PATHS_SK",
                socialMediaUrl = "https://x.com/PATHS_SK"
            ),
            ResourceContact(
                organizationName = "Mobile Crisis Services",
                phoneNumber = "306-757-0127",
                description = "24/7 crisis intervention for emergency shelter, domestic abuse & mental health.",
                websiteUrl = "http://www.mobilecrisis.ca"
            )
        )
    ),

    // 4. Manitoba
    ProvinceResources(
        provinceName = "Manitoba",
        code = "MB",
        emblem = "🌾 Manitoba",
        contacts = listOf(
            ResourceContact(
                organizationName = "Manitoba Domestic Violence Crisis Line",
                phoneNumber = "1-877-977-0007",
                description = "24/7 toll-free crisis line connecting to local shelters and crisis responders.",
                websiteUrl = "https://www.gov.mb.ca/stoptheviolence/",
                articleTitle = "Manitoba Domestic Violence Protection Orders",
                articleUrl = "https://www.gov.mb.ca/justice/",
                socialMediaHandle = "@MBGov",
                socialMediaUrl = "https://x.com/MBGov"
            ),
            ResourceContact(
                organizationName = "Manitoba Community Services",
                phoneNumber = "211",
                description = "24/7 family violence and emergency shelter information line.",
                websiteUrl = "https://mb.211.ca"
            )
        )
    ),

    // 5. Ontario
    ProvinceResources(
        provinceName = "Ontario",
        code = "ON",
        emblem = "🍁 Ontario",
        contacts = listOf(
            ResourceContact(
                organizationName = "Assaulted Women's Helpline",
                phoneNumber = "1-866-863-0511",
                description = "24/7 crisis line for women experiencing abuse in Ontario. TTY: 1-866-863-7868.",
                websiteUrl = "https://www.awhl.org",
                articleTitle = "AWHL Crisis Counseling & Safety Planning",
                articleUrl = "https://www.awhl.org/get-help",
                socialMediaHandle = "@AWHL_Ontario",
                socialMediaUrl = "https://x.com/AWHL_Ontario"
            ),
            ResourceContact(
                organizationName = "Talk4Healing (Indigenous Women)",
                phoneNumber = "1-855-554-4325",
                description = "24/7 culturally grounded helpline for Indigenous women across Ontario.",
                isTextAvailable = true,
                websiteUrl = "https://www.talk4healing.com",
                socialMediaHandle = "@Talk4Healing",
                socialMediaUrl = "https://facebook.com/Talk4Healing"
            ),
            ResourceContact(
                organizationName = "Ontario Emergency Services",
                phoneNumber = "211",
                description = "24/7 Community and social services helpline.",
                websiteUrl = "https://211ontario.ca"
            )
        )
    ),

    // 6. Quebec
    ProvinceResources(
        provinceName = "Quebec",
        code = "QC",
        emblem = "⚜️ Quebec",
        contacts = listOf(
            ResourceContact(
                organizationName = "SOS Violence Conjugale",
                phoneNumber = "1-800-363-9010",
                description = "24/7 free & confidential domestic violence helpline across Quebec.",
                isTextAvailable = true,
                websiteUrl = "https://sosviolenceconjugale.ca",
                articleTitle = "SOS Conjugal Violence Safety & Legal Guide",
                articleUrl = "https://sosviolenceconjugale.ca/fr/outils",
                socialMediaHandle = "@SOSViolenceConjugale",
                socialMediaUrl = "https://facebook.com/SOSViolenceConjugale"
            ),
            ResourceContact(
                organizationName = "Ligne 1-866-APPELLE (Quebec Suicide Prevention)",
                phoneNumber = "1-866-277-3553",
                description = "24/7 province-wide suicide prevention & mental health crisis line.",
                websiteUrl = "https://suicide.ca"
            )
        )
    ),

    // 7. New Brunswick
    ProvinceResources(
        provinceName = "New Brunswick",
        code = "NB",
        emblem = "🦞 New Brunswick",
        contacts = listOf(
            ResourceContact(
                organizationName = "Chimo Helpline",
                phoneNumber = "1-800-667-5005",
                description = "24/7 provincial crisis line providing compassionate support and shelter referral.",
                websiteUrl = "https://www.chimohelpline.ca"
            ),
            ResourceContact(
                organizationName = "Domestic Violence Outreach NB",
                phoneNumber = "211",
                description = "Community outreach and transition house access.",
                websiteUrl = "https://nb.211.ca"
            )
        )
    ),

    // 8. Nova Scotia
    ProvinceResources(
        provinceName = "Nova Scotia",
        code = "NS",
        emblem = "🌊 Nova Scotia",
        contacts = listOf(
            ResourceContact(
                organizationName = "Transition House Association Crisis Line",
                phoneNumber = "1-855-225-0220",
                description = "24/7 domestic violence crisis line for women and children in Nova Scotia.",
                websiteUrl = "https://thans.ca",
                articleTitle = "THANS Transition Houses & Safety Services",
                articleUrl = "https://thans.ca/get-help/"
            ),
            ResourceContact(
                organizationName = "Mental Health Crisis Line NS",
                phoneNumber = "1-888-429-8167",
                description = "24/7 mental health and emergency crisis response.",
                websiteUrl = "https://mha.nshealth.ca"
            )
        )
    ),

    // 9. Prince Edward Island
    ProvinceResources(
        provinceName = "Prince Edward Island",
        code = "PE",
        emblem = "🥔 Prince Edward Island",
        contacts = listOf(
            ResourceContact(
                organizationName = "Island Helpline",
                phoneNumber = "1-800-218-2018",
                description = "24/7 bilingual crisis line for mental health and domestic violence support.",
                websiteUrl = "https://www.princeedwardisland.ca/en/information/health-pei/island-helpline"
            ),
            ResourceContact(
                organizationName = "PEI Family Violence Prevention Services",
                phoneNumber = "1-800-240-9894",
                description = "24/7 shelter and family violence outreach services.",
                websiteUrl = "https://www.fvps.ca"
            )
        )
    ),

    // 10. Newfoundland & Labrador
    ProvinceResources(
        provinceName = "Newfoundland & Labrador",
        code = "NL",
        emblem = "⚓ Newfoundland & Labrador",
        contacts = listOf(
            ResourceContact(
                organizationName = "NL Domestic Violence Helpline",
                phoneNumber = "1-888-709-7090",
                description = "24/7 province-wide domestic violence support line.",
                isTextAvailable = true,
                websiteUrl = "https://www.gov.nl.ca/vpi/"
            ),
            ResourceContact(
                organizationName = "HealthLine NL",
                phoneNumber = "811",
                description = "24/7 mental health and health consultation.",
                websiteUrl = "https://811nl.ca"
            )
        )
    ),

    // 11. Yukon
    ProvinceResources(
        provinceName = "Yukon",
        code = "YT",
        emblem = "🌌 Yukon",
        contacts = listOf(
            ResourceContact(
                organizationName = "Yukon Shelter & Domestic Violence Line",
                phoneNumber = "1-800-661-0842",
                description = "24/7 women's transition home and crisis support in Yukon.",
                websiteUrl = "https://yukonshelter.com"
            )
        )
    ),

    // 12. Northwest Territories
    ProvinceResources(
        provinceName = "Northwest Territories",
        code = "NT",
        emblem = "❄️ Northwest Territories",
        contacts = listOf(
            ResourceContact(
                organizationName = "NWT Crisis Helpline",
                phoneNumber = "1-800-661-0844",
                description = "24/7 confidential crisis line across Northwest Territories.",
                websiteUrl = "https://www.hss.gov.nt.ca"
            )
        )
    ),

    // 13. Nunavut
    ProvinceResources(
        provinceName = "Nunavut",
        code = "NU",
        emblem = "❄️ Nunavut",
        contacts = listOf(
            ResourceContact(
                organizationName = "Kamatsiaqtut Help Line",
                phoneNumber = "1-800-265-3333",
                description = "24/7 Northern crisis & healing line serving Nunavut.",
                websiteUrl = "http://www.nunavuthelpline.ca"
            )
        )
    ),

    // 14. National (Canada-Wide)
    ProvinceResources(
        provinceName = "Canada-Wide National Lines",
        code = "CA",
        emblem = "🇨🇦 National (All Canada)",
        contacts = listOf(
            ResourceContact(
                organizationName = "ShelterSafe Canada",
                phoneNumber = "211",
                description = "24/7 map & shelter locator for women escaping domestic violence across Canada.",
                websiteUrl = "https://www.sheltersafe.ca",
                articleTitle = "ShelterSafe National Shelter Directory",
                articleUrl = "https://www.sheltersafe.ca/get-help/",
                socialMediaHandle = "@ShelterSafeCa",
                socialMediaUrl = "https://x.com/ShelterSafeCa"
            ),
            ResourceContact(
                organizationName = "988 Suicide Crisis Helpline",
                phoneNumber = "988",
                description = "24/7 Canada-wide suicide prevention and mental health crisis line.",
                isTextAvailable = true,
                websiteUrl = "https://988.ca",
                articleTitle = "988 Crisis Response & Support Info",
                articleUrl = "https://988.ca/about",
                socialMediaHandle = "@988Canada",
                socialMediaUrl = "https://x.com/988Canada"
            ),
            ResourceContact(
                organizationName = "Kids Help Phone",
                phoneNumber = "1-800-668-6868",
                description = "24/7 youth and young adult crisis counseling across Canada. Text 686868.",
                isTextAvailable = true,
                websiteUrl = "https://kidshelpphone.ca",
                socialMediaHandle = "@KidsHelpPhone",
                socialMediaUrl = "https://facebook.com/KidsHelpPhone"
            ),
            ResourceContact(
                organizationName = "Hope for Wellness Helpline (Indigenous)",
                phoneNumber = "1-855-242-3310",
                description = "24/7 culturally grounded counseling for all Indigenous people in Canada.",
                websiteUrl = "https://www.hopeforwellness.ca"
            )
        )
    )
)

@Composable
fun CanadaResourcesScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedProvinceFilter by remember { mutableStateOf<String?>(null) }

    val filteredResources = remember(searchQuery, selectedProvinceFilter) {
        CanadianEmergencyResources.filter { prov ->
            val matchesFilter = selectedProvinceFilter == null || prov.code == selectedProvinceFilter || prov.provinceName == selectedProvinceFilter
            val matchesSearch = searchQuery.isBlank() ||
                    prov.provinceName.contains(searchQuery, ignoreCase = true) ||
                    prov.contacts.any { contact ->
                        contact.organizationName.contains(searchQuery, ignoreCase = true) ||
                                contact.phoneNumber.contains(searchQuery, ignoreCase = true) ||
                                contact.description.contains(searchQuery, ignoreCase = true) ||
                                (contact.articleTitle?.contains(searchQuery, ignoreCase = true) ?: false) ||
                                (contact.socialMediaHandle?.contains(searchQuery, ignoreCase = true) ?: false)
                    }
            matchesFilter && matchesSearch
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Header Bar (matching DocumentUploadScreen style)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(bottomEnd = 120.dp)),
                color = LavenderHeader,
                shape = RoundedCornerShape(bottomEnd = 120.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(12.dp, RoundedCornerShape(14.dp))
                            .background(Purple, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Secure Home",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    Text(
                        text = "24/7 Resources",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search province, line, or keyword...", color = Navy.copy(alpha = 0.5f)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Navy
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    maxLines = 1,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Navy,
                        unfocusedBorderColor = Navy.copy(alpha = 0.3f),
                        focusedContainerColor = Color(0xFFF8F8F8),
                        unfocusedContainerColor = Color(0xFFF8F8F8)
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Province Selector Filter Chips (Starting with Alberta)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isSelected = selectedProvinceFilter == null
                        Surface(
                            modifier = Modifier.clickable { selectedProvinceFilter = null },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) AccentPurple else SoftPurple.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "All Canada",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White else Navy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    items(CanadianEmergencyResources) { prov ->
                        val isSelected = selectedProvinceFilter == prov.code
                        Surface(
                            modifier = Modifier.clickable {
                                selectedProvinceFilter = if (selectedProvinceFilter == prov.code) null else prov.code
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) AccentPurple else SoftPurple.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = prov.emblem,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color.White else Navy,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Province Accordion Cards (Sorted starting with Alberta)
                filteredResources.forEach { province ->
                    ProvinceResourceCard(province = province)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        // Floating Close Button
        FloatingActionButton(
            onClick = onBack,
            containerColor = Purple,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Back"
            )
        }
    }
}

@Composable
fun ProvinceResourceCard(province: ProvinceResources) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F7FD))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Province Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = province.emblem,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Navy
                    )
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${province.contacts.size} helpline(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Navy.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle",
                        tint = Navy
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    province.contacts.forEach { contact ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Navy.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = contact.organizationName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Navy
                                        ),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (contact.is24_7) {
                                        Surface(
                                            color = Color(0xFFE8F5E9),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "24/7",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF2E7D32),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = contact.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Navy.copy(alpha = 0.8f)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Contact Phone & Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📞 ${contact.phoneNumber}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Navy
                                        )
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (contact.isTextAvailable) {
                                            OutlinedButton(
                                                onClick = {
                                                    try {
                                                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.phoneNumber}"))
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {
                                                        Toast.makeText(context, "SMS to ${contact.phoneNumber}", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(20.dp),
                                                border = BorderStroke(1.dp, Navy),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Sms,
                                                    contentDescription = "Text",
                                                    tint = Navy,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Text", color = Navy, fontSize = 11.sp)
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                try {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phoneNumber}"))
                                                    context.startActivity(intent)
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "Dialing ${contact.phoneNumber}", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Navy),
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = "Call",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Call", color = Color.White, fontSize = 11.sp)
                                        }
                                    }
                                }

                                // Additional Web, Article, & Social Media Links
                                if (contact.websiteUrl != null || contact.articleTitle != null || contact.socialMediaHandle != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Website Link
                                        contact.websiteUrl?.let { url ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        try {
                                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                            context.startActivity(intent)
                                                        } catch (_: Exception) {
                                                            Toast.makeText(context, "Opening website...", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Language,
                                                    contentDescription = "Website",
                                                    tint = Navy,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "🌐 Official Website: $url",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Navy
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                    contentDescription = "Open",
                                                    tint = Navy,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }

                                        // Article / Guide Link
                                        contact.articleTitle?.let { title ->
                                            val targetUrl = contact.articleUrl ?: contact.websiteUrl ?: ""
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (targetUrl.isNotEmpty()) {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                                Toast.makeText(context, "Opening article...", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Article,
                                                    contentDescription = "Article",
                                                    tint = Navy,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "📖 $title",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        color = Navy
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        // Social Media Handle Link
                                        contact.socialMediaHandle?.let { handle ->
                                            val socialUrl = contact.socialMediaUrl ?: contact.websiteUrl ?: ""
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (socialUrl.isNotEmpty()) {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(socialUrl))
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                                Toast.makeText(context, "Opening social media...", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Public,
                                                    contentDescription = "Social Media",
                                                    tint = Navy,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "📱 Social: $handle",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        color = Navy
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

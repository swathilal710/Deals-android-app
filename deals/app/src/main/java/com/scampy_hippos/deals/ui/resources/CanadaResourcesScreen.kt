@file:Suppress("SpellCheckingInspection")

package com.scampy_hippos.deals.ui.resources

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Snowboarding
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Water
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.SoftGreenHeader

private val HeaderColor = Color(0xFFD8BCE3)
private val ProvinceCardBg = Color(0xFFE2D5F8)
private val ChipBackground = Color(0xFFE3EDE5)
private val AccentPurple = Color(0xFFC9A8EE)

data class ResourceContact(
    val organizationName: String,
    val phoneNumber: String,
    val description: String,
    val isTextAvailable: Boolean = false,
    val is24Seven: Boolean = true,
    val websiteUrl: String? = null,
    val articleTitle: String? = null,
    val articleUrl: String? = null,
    val socialMediaHandle: String? = null,
    val socialMediaUrl: String? = null
)

data class ProvinceResources(
    val provinceName: String,
    val code: String,
    val icon: ImageVector,
    val contacts: List<ResourceContact>
)

val CanadianEmergencyResources = listOf(
    ProvinceResources(
        provinceName = "Alberta",
        code = "AB",
        icon = Icons.Default.Terrain,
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
            )
        )
    ),
    ProvinceResources(
        provinceName = "British Columbia",
        code = "BC",
        icon = Icons.Default.Forest,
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
            )
        )
    ),
    ProvinceResources(
        provinceName = "Saskatchewan",
        code = "SK",
        icon = Icons.Default.Landscape,
        contacts = listOf(
            ResourceContact(
                organizationName = "Saskatchewan Domestic Violence Helpline",
                phoneNumber = "211",
                description = "24/7 PATHS crisis line connecting to women's shelters and safety outreach.",
                websiteUrl = "https://sk.211.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Manitoba",
        code = "MB",
        icon = Icons.Default.NearMe,
        contacts = listOf(
            ResourceContact(
                organizationName = "Manitoba Domestic Violence Crisis Line",
                phoneNumber = "1-877-977-0007",
                description = "24/7 toll-free crisis line connecting to local shelters and crisis responders.",
                websiteUrl = "https://www.gov.mb.ca/stoptheviolence/"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Ontario",
        code = "ON",
        icon = Icons.Default.LocationCity,
        contacts = listOf(
            ResourceContact(
                organizationName = "Assaulted Women's Helpline",
                phoneNumber = "1-866-863-0511",
                description = "24/7 crisis line for women experiencing abuse in Ontario.",
                websiteUrl = "https://www.awhl.org"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Quebec",
        code = "QC",
        icon = Icons.Default.Map,
        contacts = listOf(
            ResourceContact(
                organizationName = "SOS Violence Conjugale",
                phoneNumber = "1-800-363-9010",
                description = "24/7 free & confidential domestic violence helpline across Quebec.",
                isTextAvailable = true,
                websiteUrl = "https://sosviolenceconjugale.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "New Brunswick",
        code = "NB",
        icon = Icons.Default.Water,
        contacts = listOf(
            ResourceContact(
                organizationName = "Chimo Helpline",
                phoneNumber = "1-800-667-5005",
                description = "24/7 provincial crisis line providing compassionate support and shelter referral.",
                websiteUrl = "https://www.chimohelpline.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Nova Scotia",
        code = "NS",
        icon = Icons.Default.Water,
        contacts = listOf(
            ResourceContact(
                organizationName = "Transition House Association Crisis Line",
                phoneNumber = "1-855-225-0220",
                description = "24/7 domestic violence crisis line for women and children in Nova Scotia.",
                websiteUrl = "https://thans.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Prince Edward Island",
        code = "PE",
        icon = Icons.Default.Landscape,
        contacts = listOf(
            ResourceContact(
                organizationName = "Island Helpline",
                phoneNumber = "1-800-218-2018",
                description = "24/7 bilingual crisis line for mental health and domestic violence support.",
                websiteUrl = "https://www.princeedwardisland.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Newfoundland & Labrador",
        code = "NL",
        icon = Icons.Default.Water,
        contacts = listOf(
            ResourceContact(
                organizationName = "NL Domestic Violence Helpline",
                phoneNumber = "1-888-709-7090",
                description = "24/7 province-wide domestic violence support line.",
                isTextAvailable = true,
                websiteUrl = "https://www.gov.nl.ca/vpi/"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Yukon",
        code = "YT",
        icon = Icons.Default.Snowboarding,
        contacts = listOf(
            ResourceContact(
                organizationName = "Yukon Shelter & Domestic Violence Line",
                phoneNumber = "1-800-661-0842",
                description = "24/7 women's transition home and crisis support in Yukon.",
                websiteUrl = "https://yukonshelter.com"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Northwest Territories",
        code = "NT",
        icon = Icons.Default.Terrain,
        contacts = listOf(
            ResourceContact(
                organizationName = "NWT Crisis Helpline",
                phoneNumber = "1-800-661-0844",
                description = "24/7 confidential crisis line across Northwest Territories.",
                websiteUrl = "https://www.hss.gov.nt.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Nunavut",
        code = "NU",
        icon = Icons.Default.Snowboarding,
        contacts = listOf(
            ResourceContact(
                organizationName = "Kamatsiaqtut Help Line",
                phoneNumber = "1-800-265-3333",
                description = "24/7 Northern crisis & healing line serving Nunavut.",
                websiteUrl = "http://www.nunavuthelpline.ca"
            )
        )
    ),
    ProvinceResources(
        provinceName = "Canada-Wide National Lines",
        code = "CA",
        icon = Icons.Default.Public,
        contacts = listOf(
            ResourceContact(
                organizationName = "ShelterSafe Canada",
                phoneNumber = "211",
                description = "24/7 map & shelter locator for women escaping domestic violence across Canada.",
                websiteUrl = "https://www.sheltersafe.ca"
            ),
            ResourceContact(
                organizationName = "988 Suicide Crisis Helpline",
                phoneNumber = "988",
                description = "24/7 Canada-wide suicide prevention and mental health crisis line.",
                isTextAvailable = true,
                websiteUrl = "https://988.ca"
            )
        )
    )
)

@Composable
fun CanadaResourcesScreen(
    onBack: () -> Unit = {}
) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 126.dp, bottom = 16.dp)
        ) {
            // Search Bar matching reference style
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Search for...", color = Navy)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Navy,
                        modifier = Modifier.size(26.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .shadow(4.dp, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFF8F8F8),
                    unfocusedContainerColor = Color(0xFFF8F8F8)
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Province Selector Filter Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isSelected = selectedProvinceFilter == null
                    Surface(
                        modifier = Modifier.clickable { selectedProvinceFilter = null },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) AccentPurple else ChipBackground
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = Navy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "All Canada",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Navy
                            )
                        }
                    }
                }
                items(CanadianEmergencyResources) { prov ->
                    val isSelected = selectedProvinceFilter == prov.code
                    Surface(
                        modifier = Modifier.clickable {
                            selectedProvinceFilter = if (selectedProvinceFilter == prov.code) null else prov.code
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) AccentPurple else ChipBackground
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = prov.icon,
                                contentDescription = null,
                                tint = Navy,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = prov.provinceName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Navy
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Province Cards
            filteredResources.forEach { province ->
                ProvinceResourceCard(province = province)
                Spacer(modifier = Modifier.height(14.dp))
            }

            Spacer(modifier = Modifier.height(80.dp))
        }

        // Header Bar matching doc screen layout exactly
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .zIndex(1f),
                //.shadow(elevation = 6.dp, shape = RoundedCornerShape(bottomEnd = 120.dp)),
            color = SoftGreenHeader,
            shape = RectangleShape
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Solid Back Button with proper shadow placement
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(elevation = 12.dp, shape = RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Purple)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Secure Home",
                        tint = Color.White
                    )
                }

                Spacer(modifier = Modifier.width(24.dp))

                Text(
                    text = "Resources",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
        }

        // Floating Close Button with drop shadow
        FloatingActionButton(
            onClick = onBack,
            containerColor = Purple,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .zIndex(2f)
                .padding(20.dp)
                .size(56.dp)
                .shadow(elevation = 8.dp, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Back to Cover Page"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProvinceResourceCard(province: ProvinceResources) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ProvinceCardBg)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = province.icon,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = province.provinceName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Navy
                        )
                    )
                }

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
                        // White contact card with drop shadow
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(elevation = 3.dp, shape = RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Navy.copy(alpha = 0.08f))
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

                                    if (contact.is24Seven) {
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
                                    color = Navy.copy(alpha = 0.75f)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Phone & Action Buttons wrapped cleanly if space is constrained
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 2
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = Navy,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = contact.phoneNumber,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Navy
                                            )
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (contact.isTextAvailable) {
                                            OutlinedButton(
                                                onClick = {
                                                    try {
                                                        val intent = Intent(Intent.ACTION_SENDTO, "smsto:${contact.phoneNumber}".toUri())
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
                                                    val intent = Intent(Intent.ACTION_DIAL, "tel:${contact.phoneNumber}".toUri())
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

                                // Additional Links (Web, Article, Social)
                                if (contact.websiteUrl != null || contact.articleTitle != null || contact.socialMediaHandle != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        contact.websiteUrl?.let { url ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        try {
                                                            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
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
                                                    text = "Official Website: $url",
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Navy
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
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

                                        contact.articleTitle?.let { title ->
                                            val targetUrl = contact.articleUrl ?: contact.websiteUrl ?: ""
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (targetUrl.isNotEmpty()) {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, targetUrl.toUri())
                                                                context.startActivity(intent)
                                                            } catch (_: Exception) {
                                                                Toast.makeText(context, "Opening article...", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Article,
                                                    contentDescription = "Article",
                                                    tint = Navy,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        color = Navy
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        contact.socialMediaHandle?.let { handle ->
                                            val socialUrl = contact.socialMediaUrl ?: contact.websiteUrl ?: ""
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        if (socialUrl.isNotEmpty()) {
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, socialUrl.toUri())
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
                                                    contentDescription = "Social",
                                                    tint = Navy,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Social: $handle",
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

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 800)
@Composable
fun CanadaResourcesScreenPreview() {
    CanadaResourcesScreen()
}
package com.scampy_hippos.deals.ui.resources

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun ResourcesScreen(
    onBack: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onCloseClick: () -> Unit = {}
) {
    val fixedCountry = "Canada"
    val fixedProvince = "Alberta"

    var selectedCity by remember { mutableStateOf("Edmonton") }
    var searchQuery by remember { mutableStateOf("") }
    var showCityDropdown by remember { mutableStateOf(false) }

    val albertaCities = listOf("Edmonton", "Calgary", "Red Deer", "Lethbridge", "Medicine Hat", "St. Albert", "Grande Prairie")

    // Color Palette matching design
    val primaryPurple = Color(0xFF9C4D9B)
    val cardPurple = Color(0xFFC5B3E8)
    val darkTextColor = Color(0xFF262D3D)
    val lightGreenHeader = Color(0xFFE2EBE5)
    val fieldBackground = Color(0xFFF7F8FA)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar (Fixed at top)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(bottomEnd = 120.dp)),
                color = lightGreenHeader,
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
                            .background(primaryPurple, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(24.dp))

                    Text(
                        text = "24/7 Resources",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = darkTextColor
                    )
                }
            }

            // Scrollable Body Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                // Disabled Country Field (Greyed out)
                DisabledDropdownField(
                    label = "Select your country:",
                    value = fixedCountry
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Disabled Province Field (Greyed out)
                DisabledDropdownField(
                    label = "Select your province:",
                    value = fixedProvince
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Interactive City Field with Dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    InteractiveDropdownField(
                        label = "Select your city:",
                        value = selectedCity,
                        onClick = { showCityDropdown = true }
                    )

                    DropdownMenu(
                        expanded = showCityDropdown,
                        onDismissRequest = { showCityDropdown = false }
                    ) {
                        albertaCities.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city, color = darkTextColor, fontWeight = FontWeight.Medium) },
                                onClick = {
                                    selectedCity = city
                                    showCityDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearchQueryChange(it)
                    },
                    placeholder = { Text("Search for...", color = Color.Gray) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Icon",
                            tint = Color.Gray
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.LightGray,
                        unfocusedBorderColor = Color.LightGray,
                        focusedContainerColor = fieldBackground,
                        unfocusedContainerColor = fieldBackground
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Category Cards List
                val categories = listOf(
                    "Mental Health",
                    "Protective Services & 911",
                    "Financial & Legal Support",
                    "Childcare & Pet Care",
                    "Recognizing Signs of Abuse",
                    "Hotlines"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { category ->
                        Card(
                            onClick = { onCategoryClick(category) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = cardPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = category,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = darkTextColor
                                )
                            }
                        }
                    }
                }

                // Extra bottom spacing so content doesn't get hidden behind the FAB
                Spacer(modifier = Modifier.height(90.dp))
            }
        }

        // Bottom-Right Exit Floating Action Button
        FloatingActionButton(
            onClick = onCloseClick,
            shape = CircleShape,
            containerColor = primaryPurple,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White
            )
        }
    }
}

@Composable
fun DisabledDropdownField(
    label: String,
    value: String
) {
    val disabledTextColor = Color.Gray.copy(alpha = 0.7f)
    val fieldBackground = Color(0xFFF7F8FA).copy(alpha = 0.6f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = disabledTextColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(fieldBackground, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = disabledTextColor
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Dropdown Arrow",
                    tint = disabledTextColor
                )
            }
        }
    }
}

@Composable
fun InteractiveDropdownField(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val darkTextColor = Color(0xFF262D3D)
    val fieldBackground = Color(0xFFF7F8FA)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = darkTextColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(fieldBackground, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = darkTextColor
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Dropdown Arrow",
                    tint = darkTextColor
                )
            }
        }
    }
}

@Preview(
    name = "24/7 Resources Light Mode",
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ResourcesScreenPreview() {
    MaterialTheme {
        ResourcesScreen(
            onBack = {},
            onSearchQueryChange = {},
            onCategoryClick = {},
            onCloseClick = {}
        )
    }
}
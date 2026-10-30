package com.scampy_hippos.deals.ui.safetyplanning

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scampy_hippos.deals.ui.components.AppBottomNavigationBar
import com.scampy_hippos.deals.ui.components.AppHeaderBar
import com.scampy_hippos.deals.ui.theme.Green
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.TileBlue

private val ChecklistColorOptions = listOf(
    Color(0xFFE05B4C), // red
    Color(0xFFE08A3D), // orange
    Color(0xFFE0C23D), // yellow
    Green,
    TileBlue,
    Purple
)

private val FieldBorderColor = Color(0xFFDAD3F0)

@Composable
fun CreateSafetyPlanScreen(
    onBack: () -> Unit = {},
    onSave: (title: String, items: List<String>, accentColor: Color) -> Unit = { _, _, _ -> },
    onExitToCover: () -> Unit = {}
) {
    var selectedColorIndex by remember { mutableStateOf(0) }
    var titleInput by remember { mutableStateOf("") }
    var items by remember { mutableStateOf(listOf("Grab wallet")) }
    var newItemInput by remember { mutableStateOf("") }

    fun commitNewItem() {
        val trimmed = newItemInput.trim()
        if (trimmed.isNotEmpty()) {
            items = items + trimmed
            newItemInput = ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeaderBar(title = "Safety Planning", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Breadcrumb
                Row {
                    Text(text = "Safety Planning", fontSize = 12.sp, color = Navy.copy(alpha = 0.6f))
                    Text(text = " > ", fontSize = 12.sp, color = Navy.copy(alpha = 0.4f))
                    Text(
                        text = "Create New Checklist",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Navy
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Checklist color/category picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ChecklistColorOptions.forEachIndexed { index, color ->
                        val isSelected = index == selectedColorIndex
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(3.dp, Navy, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColorIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = "Checklist color option ${index + 1}",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Checklist Title",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )

                Spacer(modifier = Modifier.height(6.dp))

                ChecklistFieldRow(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = "Title...",
                    onEditClick = {}
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Add...",
                    fontSize = 13.sp,
                    color = Navy.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(6.dp))

                items.forEachIndexed { index, item ->
                    ChecklistFieldRow(
                        value = item,
                        onValueChange = { updated ->
                            items = items.toMutableList().also { it[index] = updated }
                        },
                        placeholder = "Action...",
                        onEditClick = {}
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                ChecklistFieldRow(
                    value = newItemInput,
                    onValueChange = { newItemInput = it },
                    placeholder = "Action...",
                    onEditClick = { commitNewItem() },
                    onDone = { commitNewItem() }
                )

                Spacer(modifier = Modifier.height(40.dp))

                // Reevaluate info note
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Navy.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "If your circumstances change, it may be beneficial to your safety to reevaluate your safety plans.",
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Navy.copy(alpha = 0.7f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        commitNewItem()
                        onSave(titleInput, items, ChecklistColorOptions[selectedColorIndex])
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Purple,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Save my safety plan", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        AppBottomNavigationBar(
            onClose = onExitToCover,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ChecklistFieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onEditClick: () -> Unit,
    onDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.replace("\n", "").replace("\r", "")) },
        placeholder = { Text(text = placeholder, fontSize = 14.sp, color = Navy.copy(alpha = 0.4f)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = Navy.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            Text(
                text = "Edit",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Purple,
                modifier = Modifier
                    .clickable(onClick = onEditClick)
                    .padding(end = 4.dp)
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FieldBorderColor,
            unfocusedBorderColor = FieldBorderColor,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedTextColor = Navy,
            unfocusedTextColor = Navy
        )
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 800)
@Composable
fun CreateSafetyPlanScreenPreview() {
    MaterialTheme {
        CreateSafetyPlanScreen()
    }
}

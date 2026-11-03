package com.scampy_hippos.deals.ui.coverapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.scampy_hippos.deals.data.model.LocalIngredient
import com.scampy_hippos.deals.data.model.MyRecipeDraft
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import com.scampy_hippos.deals.ui.theme.Lavender
import com.scampy_hippos.deals.ui.theme.Navy
import com.scampy_hippos.deals.ui.theme.PaleLavenderCard
import com.scampy_hippos.deals.ui.theme.Purple
import com.scampy_hippos.deals.ui.theme.White
import com.scampy_hippos.deals.viewmodel.coverVM.MyRecipesViewModel

// ============================================================================
// MY RECIPE EDITOR
// Add a new recipe ([recipeId] null) or edit / delete one of My Recipes.
// Only a name is required. Steps are one per line, numbered on the Recipe screen.
// ============================================================================

@Composable
fun MyRecipeEditorScreen(
    recipeId: Long?,
    onBack: () -> Unit,
    onSaved: (MyRecipeEntity) -> Unit,
    onDeleted: () -> Unit,
    myRecipesViewModel: MyRecipesViewModel? =
        if (LocalInspectionMode.current) null else hiltViewModel()
) {
    var draft by remember(recipeId) { mutableStateOf(MyRecipeDraft()) }
    // A new recipe starts empty straight away; an existing one waits for its saved copy
    var isLoaded by remember(recipeId) { mutableStateOf(recipeId == null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(recipeId) {
        if (recipeId != null) {
            myRecipesViewModel?.load(recipeId) { recipe ->
                if (recipe == null) onDeleted() else draft = MyRecipeDraft.from(recipe)
                isLoaded = true
            }
        }
    }

    MyRecipeEditorContent(
        draft = draft,
        isNew = recipeId == null,
        isLoaded = isLoaded,
        isSaving = isSaving,
        onDraftChange = { draft = it },
        onBack = onBack,
        onSave = {
            isSaving = true
            myRecipesViewModel?.save(recipeId, draft) { saved ->
                isSaving = false
                if (saved != null) onSaved(saved)
            }
        },
        onDelete = {
            if (recipeId != null) myRecipesViewModel?.delete(recipeId, onDeleted)
        }
    )
}

@Composable
fun MyRecipeEditorContent(
    draft: MyRecipeDraft,
    isNew: Boolean,
    isLoaded: Boolean = true,
    isSaving: Boolean = false,
    onDraftChange: (MyRecipeDraft) -> Unit = {},
    onBack: () -> Unit = {},
    onSave: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .background(Color.White)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EditorTopBar(title = if (isNew) "New Recipe" else "Edit Recipe", onBack = onBack)

            if (!isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Purple)
                }
                return@Column
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(0.dp))

                EditorField(
                    value = draft.title,
                    onValueChange = { onDraftChange(draft.copy(title = it)) },
                    label = "Recipe name",
                    placeholder = "e.g. Grandma's Brownies"
                )

                EditorField(
                    value = draft.category,
                    onValueChange = { onDraftChange(draft.copy(category = it)) },
                    label = "Category (optional)",
                    placeholder = "e.g. Dessert"
                )

                EditorSection(title = "Ingredients") {
                    draft.ingredients.forEachIndexed { index, ingredient ->
                        IngredientFields(
                            ingredient = ingredient,
                            canRemove = draft.ingredients.size > 1,
                            onChange = { changed ->
                                onDraftChange(draft.copy(ingredients = draft.ingredients.toMutableList().also { it[index] = changed }))
                            },
                            onRemove = {
                                onDraftChange(draft.copy(ingredients = draft.ingredients.toMutableList().also { it.removeAt(index) }))
                            }
                        )
                    }
                    TextButton(
                        onClick = { onDraftChange(draft.copy(ingredients = draft.ingredients + LocalIngredient("", ""))) }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Purple, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add ingredient", color = Purple, fontWeight = FontWeight.SemiBold)
                    }
                }

                EditorSection(title = "Instructions") {
                    Text(
                        text = "Put each step on its own line.",
                        color = Navy.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = draft.instructions,
                        onValueChange = { onDraftChange(draft.copy(instructions = it)) },
                        placeholder = { Text("Preheat the oven to 350°F.\nMix the dry ingredients...", color = Navy.copy(alpha = 0.45f)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        minLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        colors = editorFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = onSave,
                    enabled = draft.canSave && !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(if (isNew) "Save recipe" else "Save changes", fontSize = 16.sp)
                }
                if (!draft.canSave) {
                    Text(
                        text = "Give your recipe a name to save it.",
                        color = Navy.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isNew) {
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Delete recipe", color = Navy, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this recipe?") },
            text = { Text("“${draft.title.ifBlank { "Untitled recipe" }}” will be removed from My Recipes.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Delete", color = Purple, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = Navy)
                }
            },
            containerColor = White
        )
    }
}

@Composable
private fun EditorTopBar(title: String, onBack: () -> Unit) {
    // Same height as the other cover screens' top buttons
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = CoverTopBarTopPadding, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .shadow(12.dp, RoundedCornerShape(14.dp))
                .background(Purple, RoundedCornerShape(14.dp))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = White)
        }
        Text(
            text = title,
            color = Navy,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        // Balances the back button so the title stays centred
        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun EditorSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = PaleLavenderCard),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, color = Navy, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun IngredientFields(
    ingredient: LocalIngredient,
    canRemove: Boolean,
    onChange: (LocalIngredient) -> Unit,
    onRemove: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = ingredient.name,
            onValueChange = { onChange(ingredient.copy(name = it)) },
            placeholder = { Text("Ingredient", color = Navy.copy(alpha = 0.45f)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            colors = editorFieldColors(),
            modifier = Modifier.weight(1.4f)
        )
        OutlinedTextField(
            value = ingredient.measure,
            onValueChange = { onChange(ingredient.copy(measure = it)) },
            placeholder = { Text("Amount", color = Navy.copy(alpha = 0.45f)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            colors = editorFieldColors(),
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onRemove,
            enabled = canRemove,
            modifier = Modifier
                .size(32.dp)
                .background(if (canRemove) Lavender else Color.Transparent, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove ingredient",
                tint = if (canRemove) Navy else Color.Transparent,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = Navy.copy(alpha = 0.45f)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(14.dp),
        colors = editorFieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Purple,
    unfocusedBorderColor = Lavender,
    focusedContainerColor = Color(0xFFF8F8F8),
    unfocusedContainerColor = Color(0xFFF8F8F8),
    focusedLabelColor = Purple
)

// ============================================================================
// PREVIEW
// ============================================================================

@Preview(showBackground = true, heightDp = 1000)
@Composable
fun MyRecipeEditorPreview() {
    MyRecipeEditorContent(
        draft = MyRecipeDraft(
            title = "Grandma's Brownies",
            category = "Dessert",
            ingredients = listOf(LocalIngredient("Butter", "1/2 cup"), LocalIngredient("Cocoa", "1/3 cup")),
            instructions = "Melt the butter.\nStir in the cocoa.\nBake for 25 minutes."
        ),
        isNew = false
    )
}

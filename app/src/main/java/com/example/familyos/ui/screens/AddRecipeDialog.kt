package com.example.familyos.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.domain.AllergySentinel
import com.example.familyos.domain.RecipeImportEngine
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecipeIngredient
import com.example.familyos.ui.components.AdaptiveFormDialog
import com.example.ui.theme.RoseAllergy
import java.util.UUID

@Composable
fun AddRecipeDialog(
  onDismiss: () -> Unit,
  onConfirm: (Recipe) -> Unit,
  familyMembers: List<FamilyMember> = emptyList()
) {
  var title by remember { mutableStateOf("") }
  var titleError by remember { mutableStateOf<String?>(null) }
  var description by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(RecipeCategory.DINNER) }
  var difficulty by remember { mutableStateOf("Medium") }
  var prepTime by remember { mutableStateOf("15") }
  var cookTime by remember { mutableStateOf("25") }
  var servings by remember { mutableStateOf("4") }
  var costDollars by remember { mutableStateOf("15.00") }
  var calories by remember { mutableStateOf("450") }
  var proteinGrams by remember { mutableStateOf("35") }
  var carbsGrams by remember { mutableStateOf("40") }
  var fatGrams by remember { mutableStateOf("15") }
  var fiberGrams by remember { mutableStateOf("6") }
  var notes by remember { mutableStateOf("") }
  var ingredientsText by remember {
    mutableStateOf("1.5 lbs Chicken Breasts\n1 head Broccoli\n2 tbsp Olive oil")
  }
  var instructionsText by remember {
    mutableStateOf("Chop chicken and broccoli.\nSauté with olive oil over medium-high heat for 12 minutes.\nSeason to taste and serve warm.")
  }
  var tagsText by remember { mutableStateOf("Quick, High-Protein, Nut-Free") }

  fun parseIngredientsInput(rawText: String): List<RecipeIngredient> {
    val lines = if (rawText.contains("\n")) {
      rawText.lines()
    } else {
      rawText.split(",")
    }
    return lines
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .mapNotNull { RecipeImportEngine.parseIngredientLine(it) }
  }

  val parsedPreviewIngredients = remember(ingredientsText) {
    parseIngredientsInput(ingredientsText)
  }
  val allergyAlert = remember(title, parsedPreviewIngredients, familyMembers) {
    if (familyMembers.isEmpty() || parsedPreviewIngredients.isEmpty()) null
    else AllergySentinel.checkRecipe(
      Recipe(
        id = "preview_draft",
        title = title,
        description = description,
        category = category,
        prepTimeMinutes = prepTime.toIntOrNull()?.coerceAtLeast(1) ?: 15,
        cookTimeMinutes = cookTime.toIntOrNull()?.coerceAtLeast(0) ?: 25,
        servings = servings.toIntOrNull()?.coerceAtLeast(1) ?: 4,
        ingredients = parsedPreviewIngredients
      ),
      familyMembers
    ).takeIf { it.hasConflict }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "New Household Recipe",
    subtitle = "Enter ingredients, cooking steps, nutrition & estimated cost",
    footer = {
      com.example.familyos.ui.components.AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Add Recipe",
        onCancel = onDismiss,
        onConfirm = {
          if (title.isBlank()) {
            titleError = "Please enter a recipe title before saving."
            return@AdaptiveDialogActionFooter
          }
          val ingList = parseIngredientsInput(ingredientsText)
          val steps = instructionsText.lines().map { it.trim() }.filter { it.isNotBlank() }
          val tags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
          val costCents = ((costDollars.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0) * 100).toInt()

          val recipe = Recipe(
            id = "rec_${UUID.randomUUID()}",
            title = title.trim(),
            description = description.trim(),
            category = category,
            prepTimeMinutes = prepTime.toIntOrNull()?.coerceAtLeast(1) ?: 15,
            cookTimeMinutes = cookTime.toIntOrNull()?.coerceAtLeast(0) ?: 25,
            servings = servings.toIntOrNull()?.coerceAtLeast(1) ?: 4,
            difficulty = difficulty.ifBlank { "Medium" },
            estimatedCostCents = costCents,
            instructions = steps,
            ingredients = ingList,
            calories = calories.toIntOrNull()?.coerceAtLeast(0) ?: 450,
            proteinGrams = proteinGrams.toIntOrNull()?.coerceAtLeast(0) ?: 25,
            carbsGrams = carbsGrams.toIntOrNull()?.coerceAtLeast(0) ?: 40,
            fatGrams = fatGrams.toIntOrNull()?.coerceAtLeast(0) ?: 15,
            fiberGrams = fiberGrams.toIntOrNull()?.coerceAtLeast(0) ?: 6,
            tags = tags,
            notes = notes.trim()
          )
          onConfirm(recipe)
        },
        confirmTestTag = "btn_confirm_add_recipe"
      )
    }
  ) {

    if (allergyAlert != null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(RoseAllergy.copy(alpha = 0.14f))
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = RoseAllergy)
        Text(
          text = "Allergy Alert: Conflicts with ${allergyAlert.conflictingMemberNames.joinToString(", ")} (${allergyAlert.allergensFound.joinToString(", ")})",
          style = MaterialTheme.typography.labelSmall.copy(
            color = RoseAllergy,
            fontWeight = FontWeight.Bold
          )
        )
      }
    }

    OutlinedTextField(
      value = title,
      onValueChange = {
        title = it
        if (titleError != null && it.isNotBlank()) titleError = null
      },
      label = { Text("Recipe Title") },
      isError = titleError != null,
      supportingText = titleError?.let { msg -> { Text(msg) } },
      modifier = Modifier
        .fillMaxWidth()
        .testTag("add_recipe_title_input")
    )

    OutlinedTextField(
      value = description,
      onValueChange = { description = it },
      label = { Text("Description") },
      modifier = Modifier.fillMaxWidth()
    )

    Text(text = "Category:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(RecipeCategory.values()) { cat ->
        val isSel = cat == category
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { category = cat }
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Text(
            text = cat.displayName,
            style = MaterialTheme.typography.labelSmall.copy(
              color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
          )
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(listOf("Easy", "Medium", "Hard"), key = { it }) { diff ->
        FilterChip(
          selected = difficulty.equals(diff, ignoreCase = true),
          onClick = { difficulty = diff },
          label = { Text(diff) }
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = prepTime,
        onValueChange = { prepTime = it },
        label = { Text("Prep (min)") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = cookTime,
        onValueChange = { cookTime = it },
        label = { Text("Cook (min)") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = servings,
        onValueChange = { servings = it },
        label = { Text("Servings") },
        modifier = Modifier.weight(1f)
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = costDollars,
        onValueChange = { costDollars = it },
        label = { Text("Est. Cost ($)") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = calories,
        onValueChange = { calories = it },
        label = { Text("Calories") },
        modifier = Modifier.weight(1f)
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = proteinGrams,
        onValueChange = { proteinGrams = it },
        label = { Text("Protein (g)") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = carbsGrams,
        onValueChange = { carbsGrams = it },
        label = { Text("Carbs (g)") },
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = fatGrams,
        onValueChange = { fatGrams = it },
        label = { Text("Fat (g)") },
        modifier = Modifier.weight(1f)
      )
    }

    OutlinedTextField(
      value = ingredientsText,
      onValueChange = { ingredientsText = it },
      label = { Text("Ingredients (one per line or comma separated)") },
      placeholder = { Text("1.5 lbs Chicken Breasts\n2 tbsp Olive oil") },
      modifier = Modifier.fillMaxWidth(),
      minLines = 3
    )

    OutlinedTextField(
      value = instructionsText,
      onValueChange = { instructionsText = it },
      label = { Text("Instructions (one per line)") },
      modifier = Modifier.fillMaxWidth(),
      minLines = 3
    )

    OutlinedTextField(
      value = tagsText,
      onValueChange = { tagsText = it },
      label = { Text("Tags (comma separated)") },
      modifier = Modifier.fillMaxWidth()
    )
  }
}


package com.example.familyos.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun EditHouseholdNameDialog(
  currentHouseholdName: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit
) {
  var nameInput by remember(currentHouseholdName) { mutableStateOf(currentHouseholdName) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Edit Household Name",
    subtitle = "Shown on your welcome cover page, side menu, and shared household header.",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Name",
        onCancel = onDismiss,
        onConfirm = {
          val clean = nameInput.trim()
          if (clean.isNotBlank()) {
            onSave(clean)
          }
        },
        confirmEnabled = nameInput.trim().isNotBlank(),
        confirmTestTag = "btn_save_household_name"
      )
    }
  ) {
    OutlinedTextField(
      value = nameInput,
      onValueChange = { nameInput = it.take(80) },
      label = { Text("Household Name") },
      singleLine = true,
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_edit_household_name"),
      shape = RoundedCornerShape(12.dp)
    )
  }
}

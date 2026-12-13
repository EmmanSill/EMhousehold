package com.example.familyos.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.familyos.domain.FinanceCalculationEngine
import com.example.familyos.model.*
import com.example.familyos.ui.components.AdaptiveDialogActionFooter
import com.example.familyos.ui.components.AdaptiveFormDialog
import java.util.Locale
import kotlin.math.roundToLong

private fun parseDollarsToCents(raw: String): Long =
  ((raw.trim().toDoubleOrNull() ?: 0.0) * 100.0).roundToLong().coerceAtLeast(0L)

private fun centsToInput(cents: Long): String =
  if (cents <= 0L) "" else String.format(Locale.US, "%.2f", cents / 100.0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinancialProfileEditorDialog(
  existing: FinancialProfile?,
  currencyCode: String,
  onDismiss: () -> Unit,
  onSave: (FinancialProfile) -> Unit
) {
  var displayName by remember(existing) { mutableStateOf(existing?.displayName ?: "Family Finances") }
  var structure by remember(existing) { mutableStateOf(existing?.householdType ?: HouseholdStructureType.FAMILY) }
  var incomeText by remember(existing) { mutableStateOf(centsToInput(existing?.monthlyIncomeCents ?: 0L)) }
  var includePartner by remember(existing) { mutableStateOf(existing?.incomeIncludesPartner ?: true) }
  var partnerName by remember(existing) { mutableStateOf(existing?.partnerName.orEmpty()) }
  var partnerIncomeText by remember(existing) { mutableStateOf(centsToInput(existing?.partnerMonthlyIncomeCents ?: 0L)) }
  var emergencyMonthsText by remember(existing) { mutableStateOf((existing?.emergencyTargetMonths ?: 6).toString()) }
  var notes by remember(existing) { mutableStateOf(existing?.coupleCheckInNotes.orEmpty()) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Financial Profile & Income",
    subtitle = "Baseline monthly income, partner share & emergency target",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Profile",
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: FinancialProfile()).copy(
              displayName = displayName.trim().ifBlank { "Family Finances" },
              householdType = structure,
              monthlyIncomeCents = parseDollarsToCents(incomeText),
              incomeIncludesPartner = includePartner,
              partnerName = partnerName.trim(),
              partnerMonthlyIncomeCents = parseDollarsToCents(partnerIncomeText),
              emergencyTargetMonths = (emergencyMonthsText.toIntOrNull() ?: 6).coerceIn(1, 36),
              coupleCheckInNotes = notes.trim(),
              currencyCode = currencyCode
            )
          )
        },
        confirmTestTag = "finance_profile_save_btn"
      )
    }
  ) {
    OutlinedTextField(
      value = displayName,
      onValueChange = { displayName = it.take(80) },
      label = { Text("Profile Label") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Text("Household Structure", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      HouseholdStructureType.entries.forEach { type ->
        FilterChip(
          selected = structure == type,
          onClick = { structure = type },
          label = { Text(type.label) }
        )
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = incomeText,
        onValueChange = { v -> incomeText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Primary Monthly Income") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = emergencyMonthsText,
        onValueChange = { v -> emergencyMonthsText = v.filter { it.isDigit() }.take(2) },
        label = { Text("Reserve Months") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.7f)
      )
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Include partner income", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = includePartner, onCheckedChange = { includePartner = it })
    }
    if (includePartner) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = partnerName,
          onValueChange = { partnerName = it.take(50) },
          label = { Text("Partner Name") },
          singleLine = true,
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = partnerIncomeText,
          onValueChange = { v -> partnerIncomeText = v.filter { it.isDigit() || it == '.' } },
          label = { Text("Monthly Income") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.weight(1f)
        )
      }
    }
    OutlinedTextField(
      value = notes,
      onValueChange = { notes = it.take(300) },
      label = { Text("Household Money Principles / Notes") },
      minLines = 2,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyLocationEditorDialog(
  existing: MoneyLocation?,
  onDismiss: () -> Unit,
  onSave: (MoneyLocation) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
  var type by remember(existing) { mutableStateOf(existing?.type ?: MoneyLocationType.BANK_CHECKING) }
  var institution by remember(existing) { mutableStateOf(existing?.institutionName.orEmpty()) }
  var last4 by remember(existing) { mutableStateOf(existing?.last4Digits.orEmpty()) }
  var balanceText by remember(existing) { mutableStateOf(centsToInput(existing?.balanceCents ?: 0L)) }
  var yieldText by remember(existing) {
    mutableStateOf(existing?.annualYieldPercent?.takeIf { it > 0.0 }?.toString().orEmpty())
  }
  var ownerLabel by remember(existing) { mutableStateOf(existing?.ownerLabel ?: "Household") }
  var note by remember(existing) { mutableStateOf(existing?.storageLocationNote.orEmpty()) }
  var countsHomeBank by remember(existing) { mutableStateOf(existing?.countsTowardHomeBankBacking ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Money Location" else "Edit Money Location",
    subtitle = "Checking, HYSA, cash safe, debit or investment account",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete account", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Account",
        confirmEnabled = name.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: MoneyLocation()).copy(
              name = name.trim(),
              type = type,
              institutionName = institution.trim(),
              last4Digits = last4.filter { it.isDigit() }.take(4),
              balanceCents = parseDollarsToCents(balanceText),
              annualYieldPercent = yieldText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 0.0,
              ownerLabel = ownerLabel.trim().ifBlank { "Household" },
              storageLocationNote = note.trim(),
              countsTowardHomeBankBacking = countsHomeBank,
              lastVerifiedAtMillis = System.currentTimeMillis()
            )
          )
        },
        confirmTestTag = "finance_location_save_btn"
      )
    }
  ) {
    OutlinedTextField(
      value = name,
      onValueChange = { name = it.take(80) },
      label = { Text("Account Name *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("finance_location_name_input")
    )
    Text("Account Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      MoneyLocationType.entries.forEach { t ->
        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = balanceText,
        onValueChange = { v -> balanceText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Balance") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f).testTag("finance_location_balance_input")
      )
      OutlinedTextField(
        value = yieldText,
        onValueChange = { v -> yieldText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("APY %") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(0.6f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = institution,
        onValueChange = { institution = it.take(60) },
        label = { Text("Bank / Safe Location") },
        singleLine = true,
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = last4,
        onValueChange = { v -> last4 = v.filter { it.isDigit() }.take(4) },
        label = { Text("Last 4") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.5f)
      )
    }
    OutlinedTextField(
      value = ownerLabel,
      onValueChange = { ownerLabel = it.take(40) },
      label = { Text("Owner Label") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
      value = note,
      onValueChange = { note = it.take(180) },
      label = { Text("Continuity Note (e.g. Safe key location)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Counts toward Home Bank Backing", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text("Real cash reserves backing kids' virtual jars", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Switch(checked = countsHomeBank, onCheckedChange = { countsHomeBank = it })
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringDepositEditorDialog(
  existing: RecurringDeposit?,
  locations: List<MoneyLocation>,
  onDismiss: () -> Unit,
  onSave: (RecurringDeposit) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var amountText by remember(existing) { mutableStateOf(centsToInput(existing?.amountCents ?: 0L)) }
  var frequency by remember(existing) { mutableStateOf(existing?.frequency ?: DepositFrequency.BIWEEKLY) }
  var dayText by remember(existing) { mutableStateOf((existing?.nextPayDayOfMonth ?: 1).toString()) }
  var targetId by remember(existing) {
    mutableStateOf(existing?.targetAccountId?.takeIf { it.isNotBlank() } ?: locations.firstOrNull()?.id.orEmpty())
  }
  var enabled by remember(existing) { mutableStateOf(existing?.isEnabled ?: true) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Recurring Income" else "Edit Recurring Income",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete deposit", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save",
        confirmEnabled = title.trim().isNotEmpty() && parseDollarsToCents(amountText) > 0L,
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: RecurringDeposit()).copy(
              title = title.trim(),
              amountCents = parseDollarsToCents(amountText),
              frequency = frequency,
              nextPayDayOfMonth = (dayText.toIntOrNull() ?: 1).coerceIn(1, 31),
              targetAccountId = targetId,
              isEnabled = enabled
            )
          )
        },
        confirmTestTag = "finance_deposit_save_btn"
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it.take(80) },
      label = { Text("Paycheck / Income Title *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = amountText,
        onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Deposit Amount *") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = dayText,
        onValueChange = { v -> dayText = v.filter { it.isDigit() }.take(2) },
        label = { Text("Pay Day (1-31)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.6f)
      )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      DepositFrequency.entries.forEach { f ->
        FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f.label) })
      }
    }
    if (locations.isNotEmpty()) {
      Text("Target Account", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        locations.forEach { loc ->
          FilterChip(selected = targetId == loc.id, onClick = { targetId = loc.id }, label = { Text(loc.name) })
        }
      }
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Include in monthly income", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = enabled, onCheckedChange = { enabled = it })
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountTransactionEditorDialog(
  locations: List<MoneyLocation>,
  onDismiss: () -> Unit,
  onSave: (AccountTransaction) -> Unit
) {
  var accountId by remember(locations) { mutableStateOf(locations.firstOrNull()?.id.orEmpty()) }
  var counterAccountId by remember(locations) { mutableStateOf(locations.getOrNull(1)?.id) }
  var direction by remember { mutableStateOf(AccountTxDirection.WITHDRAWAL) }
  var category by remember { mutableStateOf(AccountTxCategory.OTHER) }
  var amountText by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Log Account Transaction",
    subtitle = "Auto-categorizes merchants & guards against duplicates",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Record",
        confirmEnabled = accountId.isNotBlank() && parseDollarsToCents(amountText) > 0L,
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            AccountTransaction(
              accountId = accountId,
              counterpartyAccountId = if (direction == AccountTxDirection.TRANSFER) counterAccountId else null,
              direction = direction,
              category = category,
              amountCents = parseDollarsToCents(amountText),
              note = note.trim()
            )
          )
        },
        confirmTestTag = "finance_tx_save_btn"
      )
    }
  ) {
    if (locations.isEmpty()) {
      Text("Add a Money Location first before logging transactions.", color = MaterialTheme.colorScheme.error)
    } else {
      Text("Account", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        locations.forEach { loc ->
          FilterChip(selected = accountId == loc.id, onClick = { accountId = loc.id }, label = { Text(loc.name) })
        }
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(AccountTxDirection.WITHDRAWAL, AccountTxDirection.DEPOSIT, AccountTxDirection.TRANSFER).forEach { d ->
          FilterChip(selected = direction == d, onClick = { direction = d }, label = { Text(d.label) })
        }
      }
      if (direction == AccountTxDirection.TRANSFER && locations.size > 1) {
        Text("Destination Account", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          locations.filter { it.id != accountId }.forEach { loc ->
            FilterChip(selected = counterAccountId == loc.id, onClick = { counterAccountId = loc.id }, label = { Text(loc.name) })
          }
        }
      }
      OutlinedTextField(
        value = amountText,
        onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Amount *") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag("finance_tx_amount_input")
      )
      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(180) },
        label = { Text("Merchant / Note (auto-matches rules)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("finance_tx_note_input")
      )
      Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
          AccountTxCategory.GROCERY,
          AccountTxCategory.BILL,
          AccountTxCategory.SUBSCRIPTION,
          AccountTxCategory.PAYCHECK,
          AccountTxCategory.GIFT,
          AccountTxCategory.OTHER
        ).forEach { c ->
          FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringExpenseEditorDialog(
  existing: RecurringExpense?,
  onDismiss: () -> Unit,
  onSave: (RecurringExpense) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: ExpenseCategory.UTILITIES) }
  var scopeType by remember(existing) { mutableStateOf(existing?.ownershipScope ?: ExpenseOwnershipScope.HOUSEHOLD) }
  var amountText by remember(existing) { mutableStateOf(centsToInput(existing?.amountCents ?: 0L)) }
  var dueDayText by remember(existing) { mutableStateOf((existing?.dueDayOfMonth ?: 1).toString()) }
  var isAutoPay by remember(existing) { mutableStateOf(existing?.isAutoPay ?: true) }
  var isSub by remember(existing) { mutableStateOf(existing?.isSubscription ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Recurring Bill / Sub" else "Edit Recurring Bill / Sub",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete bill", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Bill",
        confirmEnabled = name.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: RecurringExpense()).copy(
              name = name.trim(),
              category = category,
              ownershipScope = scopeType,
              amountCents = parseDollarsToCents(amountText),
              dueDayOfMonth = (dueDayText.toIntOrNull() ?: 1).coerceIn(1, 31),
              isAutoPay = isAutoPay,
              isSubscription = isSub
            )
          )
        },
        confirmTestTag = "finance_bill_save_btn"
      )
    }
  ) {
    OutlinedTextField(
      value = name,
      onValueChange = { name = it.take(80) },
      label = { Text("Bill / Subscription Name *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = amountText,
        onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Monthly Amount *") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = dueDayText,
        onValueChange = { v -> dueDayText = v.filter { it.isDigit() }.take(2) },
        label = { Text("Due Day") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.weight(0.6f)
      )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      ExpenseCategory.entries.take(7).forEach { c ->
        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
      }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      ExpenseOwnershipScope.entries.forEach { s ->
        FilterChip(selected = scopeType == s, onClick = { scopeType = s }, label = { Text(s.label) })
      }
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Autopay enabled", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = isAutoPay, onCheckedChange = { isAutoPay = it })
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Subscription service", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = isSub, onCheckedChange = { isSub = it })
    }
  }
}

@Composable
fun CreditCardEditorDialog(
  existing: CreditCardAccount?,
  onDismiss: () -> Unit,
  onSave: (CreditCardAccount) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var nickname by remember(existing) { mutableStateOf(existing?.nickname.orEmpty()) }
  var issuer by remember(existing) { mutableStateOf(existing?.issuer.orEmpty()) }
  var balanceText by remember(existing) { mutableStateOf(centsToInput(existing?.statementBalanceCents ?: 0L)) }
  var limitText by remember(existing) { mutableStateOf(centsToInput(existing?.creditLimitCents ?: 0L)) }
  var aprText by remember(existing) { mutableStateOf((existing?.aprPercent ?: 19.99).toString()) }
  var minPayText by remember(existing) { mutableStateOf(centsToInput(existing?.minimumPaymentCents ?: 0L)) }
  var planPayText by remember(existing) { mutableStateOf(centsToInput(existing?.plannedMonthlyPaymentCents ?: 0L)) }
  var dueDayText by remember(existing) { mutableStateOf((existing?.dueDayOfMonth ?: 15).toString()) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Credit Card" else "Edit Credit Card",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete card", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Card",
        confirmEnabled = nickname.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: CreditCardAccount()).copy(
              nickname = nickname.trim(),
              issuer = issuer.trim(),
              statementBalanceCents = parseDollarsToCents(balanceText),
              creditLimitCents = parseDollarsToCents(limitText),
              aprPercent = aprText.toDoubleOrNull()?.coerceIn(0.0, 99.9) ?: 19.99,
              minimumPaymentCents = parseDollarsToCents(minPayText),
              plannedMonthlyPaymentCents = parseDollarsToCents(planPayText),
              dueDayOfMonth = (dueDayText.toIntOrNull() ?: 15).coerceIn(1, 31)
            )
          )
        },
        confirmTestTag = "finance_card_save_btn"
      )
    }
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = nickname,
        onValueChange = { nickname = it.take(60) },
        label = { Text("Card Nickname *") },
        singleLine = true,
        modifier = Modifier.weight(1.2f)
      )
      OutlinedTextField(
        value = issuer,
        onValueChange = { issuer = it.take(40) },
        label = { Text("Issuer") },
        singleLine = true,
        modifier = Modifier.weight(0.8f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = balanceText,
        onValueChange = { v -> balanceText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Statement Balance") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = limitText,
        onValueChange = { v -> limitText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Credit Limit") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = aprText,
        onValueChange = { v -> aprText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("APR %") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(0.8f)
      )
      OutlinedTextField(
        value = minPayText,
        onValueChange = { v -> minPayText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Min Pay") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = planPayText,
        onValueChange = { v -> planPayText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Planned") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
    }
    OutlinedTextField(
      value = dueDayText,
      onValueChange = { v -> dueDayText = v.filter { it.isDigit() }.take(2) },
      label = { Text("Due Day of Month (1-31)") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardPaymentDialog(
  card: CreditCardAccount,
  locations: List<MoneyLocation>,
  onDismiss: () -> Unit,
  onPay: (amountCents: Long, sourceAccountId: String?) -> Unit
) {
  var amountText by remember(card) {
    mutableStateOf(
      centsToInput(
        card.plannedMonthlyPaymentCents.takeIf { it > 0L }
          ?: card.minimumPaymentCents.takeIf { it > 0L }
          ?: card.statementBalanceCents
      )
    )
  }
  var sourceId by remember(locations) { mutableStateOf(locations.firstOrNull { it.type != MoneyLocationType.INVESTMENT }?.id) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Pay ${card.nickname}",
    subtitle = "Current balance ${FinanceCalculationEngine.formatCurrencyCents(card.statementBalanceCents)}",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Record Payment",
        confirmEnabled = parseDollarsToCents(amountText) > 0L,
        onCancel = onDismiss,
        onConfirm = { onPay(parseDollarsToCents(amountText), sourceId) },
        confirmTestTag = "finance_card_pay_confirm_btn"
      )
    }
  ) {
    OutlinedTextField(
      value = amountText,
      onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
      label = { Text("Payment Amount") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      modifier = Modifier.fillMaxWidth()
    )
    if (locations.isNotEmpty()) {
      Text("Deduct From Account", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        locations.filter { it.type != MoneyLocationType.INVESTMENT }.forEach { loc ->
          FilterChip(selected = sourceId == loc.id, onClick = { sourceId = loc.id }, label = { Text(loc.name) })
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestoneEditorDialog(
  existing: CoupleMilestone?,
  onDismiss: () -> Unit,
  onSave: (CoupleMilestone) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var type by remember(existing) { mutableStateOf(existing?.type ?: FinanceMilestoneType.EMERGENCY_FUND) }
  var targetText by remember(existing) { mutableStateOf(centsToInput(existing?.targetAmountCents ?: 0L)) }
  var savedText by remember(existing) { mutableStateOf(centsToInput(existing?.savedSoFarCents ?: 0L)) }
  var monthlyText by remember(existing) { mutableStateOf(centsToInput(existing?.monthlyContributionCents ?: 0L)) }
  var returnText by remember(existing) { mutableStateOf((existing?.expectedAnnualReturnPercent ?: 4.0).toString()) }
  var visionUri by remember(existing) { mutableStateOf(existing?.visionImageUri.orEmpty()) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      visionUri = uri.toString()
    }
  }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Long-Term Milestone" else "Edit Milestone",
    subtitle = "Projects compounding FV & ETA months automatically",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete milestone", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Milestone",
        confirmEnabled = title.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: CoupleMilestone()).copy(
              title = title.trim(),
              type = type,
              targetAmountCents = parseDollarsToCents(targetText),
              savedSoFarCents = parseDollarsToCents(savedText),
              monthlyContributionCents = parseDollarsToCents(monthlyText),
              expectedAnnualReturnPercent = returnText.toDoubleOrNull()?.coerceIn(0.0, 30.0) ?: 4.0,
              visionImageUri = visionUri
            )
          )
        }
      )
    }
  ) {
    OutlinedTextField(
      value = title,
      onValueChange = { title = it.take(80) },
      label = { Text("Milestone Title *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      FinanceMilestoneType.entries.forEach { t ->
        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = targetText,
        onValueChange = { v -> targetText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Target Amount") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = savedText,
        onValueChange = { v -> savedText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Saved So Far") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = monthlyText,
        onValueChange = { v -> monthlyText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Monthly Contribution") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(1f)
      )
      OutlinedTextField(
        value = returnText,
        onValueChange = { v -> returnText = v.filter { it.isDigit() || it == '.' } },
        label = { Text("Return %/yr") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.weight(0.7f)
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(
        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        modifier = Modifier.heightIn(min = 48.dp)
      ) {
        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (visionUri.isBlank()) "Add Vision Photo" else "Change Photo")
      }
      if (visionUri.isNotBlank()) {
        AsyncImage(
          model = visionUri,
          contentDescription = "Milestone vision photo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceWishlistEditorDialog(
  existing: FinanceWishlistItem?,
  onDismiss: () -> Unit,
  onSave: (FinanceWishlistItem) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var category by remember(existing) { mutableStateOf(existing?.category ?: "Family") }
  var priceText by remember(existing) { mutableStateOf(centsToInput(existing?.priceCents ?: 0L)) }
  var savedText by remember(existing) { mutableStateOf(centsToInput(existing?.savedForGoalCents ?: 0L)) }
  var installmentText by remember(existing) { mutableStateOf(centsToInput(existing?.monthlyInstallmentCents ?: 0L)) }
  var coolingText by remember(existing) { mutableStateOf((existing?.coolingOffDays ?: 3).toString()) }
  var priority by remember(existing) { mutableStateOf(existing?.priority ?: FinancePriority.MEDIUM) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Buy-vs-Save Item" else "Edit Buy-vs-Save Item",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete item", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Item",
        confirmEnabled = title.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: FinanceWishlistItem()).copy(
              title = title.trim(),
              category = category.trim().ifBlank { "Family" },
              priceCents = parseDollarsToCents(priceText),
              savedForGoalCents = parseDollarsToCents(savedText),
              monthlyInstallmentCents = parseDollarsToCents(installmentText),
              coolingOffDays = (coolingText.toIntOrNull() ?: 3).coerceIn(0, 90),
              priority = priority,
              priorityRank = priority.sortRank + 1
            )
          )
        }
      )
    }
  ) {
    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Item / Goal *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = priceText, onValueChange = { v -> priceText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Target Price") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
      OutlinedTextField(value = savedText, onValueChange = { v -> savedText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Saved") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = installmentText, onValueChange = { v -> installmentText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Monthly Save") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
      OutlinedTextField(value = coolingText, onValueChange = { v -> coolingText = v.filter { it.isDigit() }.take(2) }, label = { Text("Cooling Days") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
    }
    OutlinedTextField(value = category, onValueChange = { category = it.take(50) }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FinancePriority.entries.forEach { p ->
        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
      }
    }
  }
}

@Composable
fun MonthlyCheckInDialog(
  onDismiss: () -> Unit,
  onSave: (highlights: String, nextFocus: String, stressScore: Int, incomeConsistent: Boolean) -> Unit
) {
  var highlights by remember { mutableStateOf("") }
  var nextFocus by remember { mutableStateOf("") }
  var stress by remember { mutableIntStateOf(2) }
  var incomeConsistent by remember { mutableStateOf(true) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Record Monthly Check-In",
    subtitle = "Captures live cash, bills, debt, grocery spend & reflection",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Snapshot",
        onCancel = onDismiss,
        onConfirm = { onSave(highlights, nextFocus, stress, incomeConsistent) },
        confirmTestTag = "finance_checkin_save_btn"
      )
    }
  ) {
    Text("Money Stress Level: $stress / 5", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Slider(value = stress.toFloat(), onValueChange = { stress = it.toInt().coerceIn(1, 5) }, valueRange = 1f..5f, steps = 3)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Income consistent this month", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = incomeConsistent, onCheckedChange = { incomeConsistent = it })
    }
    OutlinedTextField(value = highlights, onValueChange = { highlights = it.take(300) }, label = { Text("Wins & Highlights") }, minLines = 2, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = nextFocus, onValueChange = { nextFocus = it.take(300) }, label = { Text("Next Month Focus") }, minLines = 2, modifier = Modifier.fillMaxWidth())
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeBankAccountEditorDialog(
  existing: HomeBankAccount?,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onSave: (HomeBankAccount) -> Unit,
  onDelete: (() -> Unit)? = null
) {
  var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
  var accountType by remember(existing) { mutableStateOf(existing?.accountType ?: HomeBankAccountType.SPEND_JAR) }
  var ownerMemberId by remember(existing) { mutableStateOf(existing?.ownerMemberId?.takeIf { it.isNotBlank() } ?: familyMembers.firstOrNull()?.id.orEmpty()) }
  var ownerName by remember(existing) { mutableStateOf(existing?.ownerName?.takeIf { it.isNotBlank() } ?: familyMembers.firstOrNull()?.name ?: "Family") }
  var balanceText by remember(existing) { mutableStateOf(centsToInput(existing?.balanceCents ?: 0L)) }
  var targetText by remember(existing) { mutableStateOf(centsToInput(existing?.targetCents ?: 0L)) }
  var apyText by remember(existing) { mutableStateOf((existing?.interestApyPercent ?: 3.5).toString()) }
  var locked by remember(existing) { mutableStateOf(existing?.isLocked ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Create Home Bank Jar" else "Edit Home Bank Jar",
    headerTrailing = onDelete?.let { del ->
      {
        IconButton(onClick = del, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete jar", tint = MaterialTheme.colorScheme.error)
        }
      }
    },
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Jar",
        confirmEnabled = title.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: HomeBankAccount()).copy(
              ownerMemberId = ownerMemberId,
              ownerName = ownerName.trim().ifBlank { "Family" },
              accountType = accountType,
              title = title.trim(),
              balanceCents = parseDollarsToCents(balanceText),
              targetCents = parseDollarsToCents(targetText).takeIf { it > 0L },
              interestApyPercent = if (accountType == HomeBankAccountType.SAVE_JAR) apyText.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 3.5 else 0.0,
              isLocked = locked
            )
          )
        },
        confirmTestTag = "homebank_jar_save_btn"
      )
    }
  ) {
    OutlinedTextField(value = title, onValueChange = { title = it.take(70) }, label = { Text("Jar Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      HomeBankAccountType.entries.forEach { t ->
        FilterChip(selected = accountType == t, onClick = { accountType = t }, label = { Text(t.label) })
      }
    }
    if (familyMembers.isNotEmpty()) {
      Text("Member", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        familyMembers.forEach { m ->
          FilterChip(
            selected = ownerMemberId == m.id,
            onClick = {
              ownerMemberId = m.id
              ownerName = m.name
            },
            label = { Text(m.name) }
          )
        }
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(value = balanceText, onValueChange = { v -> balanceText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Opening Balance") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
      OutlinedTextField(value = targetText, onValueChange = { v -> targetText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Goal Cap (opt)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
    }
    if (accountType == HomeBankAccountType.SAVE_JAR) {
      OutlinedTextField(value = apyText, onValueChange = { v -> apyText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Save Jar APY %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Lock jar withdrawals", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = locked, onCheckedChange = { locked = it })
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeBankTransferDialog(
  sourceAccount: HomeBankAccount,
  allAccounts: List<HomeBankAccount>,
  onDismiss: () -> Unit,
  onSubmit: (
    destination: HomeBankAccount?,
    requestType: TransferRequestType,
    amountCents: Long,
    title: String,
    note: String,
    payoutMethod: PayoutMethod
  ) -> Unit
) {
  var reqType by remember { mutableStateOf(TransferRequestType.SPEND_WITHDRAWAL) }
  var destId by remember { mutableStateOf<String?>(null) }
  var amountText by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var payoutMethod by remember { mutableStateOf(PayoutMethod.CASH_HANDOFF) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Request Transfer / Payout",
    subtitle = "${sourceAccount.title} • Available ${FinanceCalculationEngine.formatCurrencyCents(sourceAccount.availableBalanceCents)}",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Submit Hold",
        confirmEnabled = parseDollarsToCents(amountText) > 0L,
        onCancel = onDismiss,
        onConfirm = {
          onSubmit(
            allAccounts.firstOrNull { it.id == destId },
            reqType,
            parseDollarsToCents(amountText),
            title,
            note,
            payoutMethod
          )
        },
        confirmTestTag = "homebank_transfer_submit_btn"
      )
    }
  ) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      listOf(
        TransferRequestType.SPEND_WITHDRAWAL,
        TransferRequestType.INTERNAL_TRANSFER,
        TransferRequestType.PURCHASE_REQUEST,
        TransferRequestType.GOAL_CONTRIBUTION
      ).forEach { t ->
        FilterChip(selected = reqType == t, onClick = { reqType = t }, label = { Text(t.label) })
      }
    }
    if (reqType == TransferRequestType.INTERNAL_TRANSFER || reqType == TransferRequestType.GOAL_CONTRIBUTION) {
      val candidates = allAccounts.filter { it.id != sourceAccount.id }
      if (candidates.isNotEmpty()) {
        Text("Destination Jar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          candidates.forEach { acc ->
            FilterChip(selected = destId == acc.id, onClick = { destId = acc.id }, label = { Text(acc.title) })
          }
        }
      }
    }
    OutlinedTextField(value = amountText, onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Amount *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Reason / Item Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = note, onValueChange = { note = it.take(180) }, label = { Text("Optional Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      PayoutMethod.entries.forEach { m ->
        FilterChip(selected = payoutMethod == m, onClick = { payoutMethod = m }, label = { Text(m.label) })
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeBankRuleEditorDialog(
  existing: HomeBankRule?,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onSave: (HomeBankRule) -> Unit
) {
  var title by remember(existing) { mutableStateOf(existing?.title ?: "Weekly Allowance Split") }
  var ruleType by remember(existing) { mutableStateOf(existing?.ruleType ?: HomeBankRuleType.ALLOWANCE_SPLIT) }
  var memberId by remember(existing) { mutableStateOf(existing?.targetMemberId?.takeIf { it.isNotBlank() } ?: familyMembers.firstOrNull()?.id.orEmpty()) }
  var memberName by remember(existing) { mutableStateOf(existing?.targetMemberName?.takeIf { it.isNotBlank() } ?: familyMembers.firstOrNull()?.name ?: "Child") }
  var amountText by remember(existing) { mutableStateOf(centsToInput(existing?.amountCents ?: 1_000L)) }
  var spendPctText by remember(existing) { mutableStateOf((existing?.spendPercent ?: 50).toString()) }
  var savePctText by remember(existing) { mutableStateOf((existing?.savePercent ?: 35).toString()) }
  var givePctText by remember(existing) { mutableStateOf((existing?.givePercent ?: 15).toString()) }
  var centsPerPtText by remember(existing) { mutableStateOf((existing?.centsPerChorePoint ?: 5).toString()) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Configure Home Bank Rule",
    subtitle = "Allowance split (Spend/Save/Give) or Chore Point conversion",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Rule",
        onCancel = onDismiss,
        onConfirm = {
          onSave(
            (existing ?: HomeBankRule()).copy(
              targetMemberId = memberId,
              targetMemberName = memberName,
              ruleType = ruleType,
              title = title.trim().ifBlank { ruleType.label },
              amountCents = parseDollarsToCents(amountText),
              spendPercent = (spendPctText.toIntOrNull() ?: 50).coerceIn(0, 100),
              savePercent = (savePctText.toIntOrNull() ?: 35).coerceIn(0, 100),
              givePercent = (givePctText.toIntOrNull() ?: 15).coerceIn(0, 100),
              centsPerChorePoint = (centsPerPtText.toIntOrNull() ?: 5).coerceIn(1, 500)
            )
          )
        }
      )
    }
  ) {
    OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Rule Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(HomeBankRuleType.ALLOWANCE_SPLIT, HomeBankRuleType.CHORE_POINT_CONVERSION).forEach { rt ->
        FilterChip(selected = ruleType == rt, onClick = { ruleType = rt }, label = { Text(rt.label) })
      }
    }
    if (familyMembers.isNotEmpty() && ruleType == HomeBankRuleType.ALLOWANCE_SPLIT) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        familyMembers.forEach { m ->
          FilterChip(selected = memberId == m.id, onClick = { memberId = m.id; memberName = m.name }, label = { Text(m.name) })
        }
      }
      OutlinedTextField(value = amountText, onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Allowance Amount") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = spendPctText, onValueChange = { v -> spendPctText = v.filter { it.isDigit() }.take(3) }, label = { Text("Spend %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(value = savePctText, onValueChange = { v -> savePctText = v.filter { it.isDigit() }.take(3) }, label = { Text("Save %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        OutlinedTextField(value = givePctText, onValueChange = { v -> givePctText = v.filter { it.isDigit() }.take(3) }, label = { Text("Give %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
      }
    } else {
      OutlinedTextField(value = centsPerPtText, onValueChange = { v -> centsPerPtText = v.filter { it.isDigit() }.take(3) }, label = { Text("Cents per Chore/Routine Point (e.g. 5¢)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChorePointsConversionDialog(
  familyMembers: List<FamilyMember>,
  memberPointsMap: Map<String, Int>,
  centsPerPoint: Int,
  onDismiss: () -> Unit,
  onConvert: (memberId: String, memberName: String, points: Int) -> Unit
) {
  var selectedId by remember(familyMembers) { mutableStateOf(familyMembers.firstOrNull()?.id.orEmpty()) }
  var pointsText by remember { mutableStateOf("50") }
  val selectedMember = familyMembers.firstOrNull { it.id == selectedId }
  val availablePts = memberPointsMap[selectedId] ?: 0
  val ptsInt = pointsText.toIntOrNull() ?: 0

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = "Convert Chore Points -> Home Bank",
    subtitle = "Rate: ${centsPerPoint}¢ per point -> Spend Jar",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Credit ${FinanceCalculationEngine.formatCurrencyCents(ptsInt.toLong() * centsPerPoint)}",
        confirmEnabled = selectedMember != null && ptsInt > 0,
        onCancel = onDismiss,
        onConfirm = {
          selectedMember?.let { onConvert(it.id, it.name, ptsInt) }
        }
      )
    }
  ) {
    if (familyMembers.isEmpty()) {
      Text("Add a family member first.")
    } else {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        familyMembers.forEach { m ->
          val pts = memberPointsMap[m.id] ?: 0
          FilterChip(
            selected = selectedId == m.id,
            onClick = { selectedId = m.id },
            label = { Text("${m.name} (${pts} pts)") }
          )
        }
      }
      Text("Available chore & routine points: $availablePts pts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      OutlinedTextField(
        value = pointsText,
        onValueChange = { v -> pointsText = v.filter { it.isDigit() }.take(5) },
        label = { Text("Points to Redeem") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinanceAccessMemberEditorDialog(
  existing: FinanceAccessMember?,
  familyMembers: List<FamilyMember>,
  onDismiss: () -> Unit,
  onSave: (FinanceAccessMember) -> Unit
) {
  var displayName by remember(existing) { mutableStateOf(existing?.displayName ?: familyMembers.firstOrNull()?.name.orEmpty()) }
  var familyMemberId by remember(existing) { mutableStateOf(existing?.familyMemberId ?: familyMembers.firstOrNull()?.id.orEmpty()) }
  var role by remember(existing) { mutableStateOf(existing?.role ?: FinanceAccessRole.JUNIOR) }
  var hideBalances by remember(existing) { mutableStateOf(existing?.hideHouseholdBankBalances ?: false) }
  var lockSaveGive by remember(existing) { mutableStateOf(existing?.lockSaveAndGiveJars ?: false) }
  var maxTransferText by remember(existing) { mutableStateOf(centsToInput(existing?.maxTransferRequestCents ?: 5_000L)) }
  var pauseAllowance by remember(existing) { mutableStateOf(existing?.allowancePaused ?: false) }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = if (existing == null) "Add Finance Access Profile" else "Edit ${existing.displayName} Access",
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = "Save Permissions",
        confirmEnabled = displayName.trim().isNotEmpty(),
        onCancel = onDismiss,
        onConfirm = {
          val isAdultManager = role == FinanceAccessRole.ADMIN || role == FinanceAccessRole.PARTNER
          onSave(
            (existing ?: FinanceAccessMember(id = "famacc_${familyMemberId.ifBlank { displayName.lowercase(Locale.US).replace(" ", "_") }}")).copy(
              familyMemberId = familyMemberId,
              displayName = displayName.trim(),
              role = role,
              canViewHouseholdOverview = true,
              canViewBudgetAndBills = role != FinanceAccessRole.JUNIOR,
              canEditBudgetAndBills = isAdultManager,
              canViewMilestonesAndWishlist = true,
              canEditMilestonesAndWishlist = role != FinanceAccessRole.VIEWER,
              canViewAccountsAndCashFlow = isAdultManager,
              canEditAccountsAndCashFlow = isAdultManager,
              canManageHomeBank = isAdultManager,
              canApproveTransfers = isAdultManager,
              canManageFamilyAndRoles = role == FinanceAccessRole.ADMIN,
              canUseAiAdvisor = role != FinanceAccessRole.VIEWER,
              hideHouseholdBankBalances = hideBalances,
              lockSaveAndGiveJars = lockSaveGive,
              maxTransferRequestCents = parseDollarsToCents(maxTransferText).coerceAtLeast(100L),
              allowancePaused = pauseAllowance
            )
          )
        }
      )
    }
  ) {
    if (existing == null && familyMembers.isNotEmpty()) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        familyMembers.forEach { m ->
          FilterChip(selected = familyMemberId == m.id, onClick = { familyMemberId = m.id; displayName = m.name }, label = { Text(m.name) })
        }
      }
    }
    OutlinedTextField(value = displayName, onValueChange = { displayName = it.take(60) }, label = { Text("Display Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      FinanceAccessRole.entries.forEach { r ->
        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
      }
    }
    OutlinedTextField(value = maxTransferText, onValueChange = { v -> maxTransferText = v.filter { it.isDigit() || it == '.' } }, label = { Text("Max Transfer Request Limit") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Hide household bank balances", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = hideBalances, onCheckedChange = { hideBalances = it })
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Lock Save & Give jar withdrawals", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = lockSaveGive, onCheckedChange = { lockSaveGive = it })
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Pause automated allowances", style = MaterialTheme.typography.bodyMedium)
      Switch(checked = pauseAllowance, onCheckedChange = { pauseAllowance = it })
    }
  }
}

@Composable
fun QuickAmountDialog(
  title: String,
  subtitle: String,
  confirmLabel: String,
  onDismiss: () -> Unit,
  onConfirm: (amountCents: Long, note: String) -> Unit
) {
  var amountText by remember { mutableStateOf("25.00") }
  var note by remember { mutableStateOf("") }

  AdaptiveFormDialog(
    onDismissRequest = onDismiss,
    title = title,
    subtitle = subtitle,
    footer = {
      AdaptiveDialogActionFooter(
        cancelLabel = "Cancel",
        confirmLabel = confirmLabel,
        confirmEnabled = parseDollarsToCents(amountText) > 0L,
        onCancel = onDismiss,
        onConfirm = { onConfirm(parseDollarsToCents(amountText), note.trim()) }
      )
    }
  ) {
    OutlinedTextField(
      value = amountText,
      onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
      label = { Text("Amount *") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
      value = note,
      onValueChange = { note = it.take(140) },
      label = { Text("Note (optional)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

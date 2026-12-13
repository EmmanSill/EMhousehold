package com.example.familyos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familyos.model.EmailDraftPreview
import com.example.familyos.model.EmailRecipientPreset
import com.example.familyos.model.EmailTemplateType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmailComposerHubSection(
  recipientPresets: List<EmailRecipientPreset>,
  knownContactEmails: List<String>,
  onBuildDraft: (EmailTemplateType) -> EmailDraftPreview,
  onSavePreset: (EmailRecipientPreset) -> Unit,
  onSendEmail: (
    recipientsCsv: String,
    subject: String,
    body: String,
    attachPdf: Boolean,
    pdfSheetIds: List<String>,
    useInkSaverPdf: Boolean,
    attachIcs: Boolean,
    icsWindowDays: Int
  ) -> Unit,
  modifier: Modifier = Modifier
) {
  val cs = MaterialTheme.colorScheme
  var selectedTemplateName by rememberSaveable { mutableStateOf(EmailTemplateType.WEEKLY_FAMILY_BRIEFING.name) }
  val selectedTemplate = remember(selectedTemplateName) {
    runCatching { EmailTemplateType.valueOf(selectedTemplateName) }
      .getOrDefault(EmailTemplateType.WEEKLY_FAMILY_BRIEFING)
  }

  val baseDraft = remember(selectedTemplate) { onBuildDraft(selectedTemplate) }

  var recipientsText by rememberSaveable { mutableStateOf("") }
  var subjectText by rememberSaveable(selectedTemplateName) { mutableStateOf(baseDraft.subject) }
  var bodyText by rememberSaveable(selectedTemplateName) { mutableStateOf(baseDraft.body) }
  var attachPdf by rememberSaveable { mutableStateOf(true) }
  var useInkSaverPdf by rememberSaveable { mutableStateOf(false) }
  var attachIcs by rememberSaveable { mutableStateOf(true) }
  var editingPreset by remember { mutableStateOf<EmailRecipientPreset?>(null) }

  LaunchedEffect(selectedTemplate) {
    val fresh = onBuildDraft(selectedTemplate)
    subjectText = fresh.subject
    bodyText = fresh.body
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Template Picker Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(Icons.Default.Email, contentDescription = null, tint = cs.primary)
          Column {
            Text(
              text = "Smart Household Email Composer",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Choose a live briefing template, attach Print Center PDFs or .ics invites, and send in your email app.",
              style = MaterialTheme.typography.bodySmall,
              color = cs.onSurfaceVariant
            )
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          EmailTemplateType.entries.forEach { template ->
            val isSelected = template == selectedTemplate
            FilterChip(
              selected = isSelected,
              onClick = { selectedTemplateName = template.name },
              label = { Text(template.shortLabel) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("email_template_${template.name.lowercase()}")
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = cs.primaryContainer.copy(alpha = 0.45f)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = selectedTemplate.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimaryContainer
              )
              Text(
                text = selectedTemplate.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onPrimaryContainer.copy(alpha = 0.85f)
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = cs.primary
            ) {
              Text(
                text = "${baseDraft.highlightsCount} items",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onPrimary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }
        }
      }
    }

    // 2. Recipients & Saved Household Presets Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Recipients & Saved Presets",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          recipientPresets.forEach { preset ->
            val hasEmails = preset.emailsCsv.isNotBlank()
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (hasEmails) cs.secondaryContainer.copy(alpha = 0.65f) else cs.surfaceContainerHighest,
              border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable {
                  if (hasEmails) {
                    recipientsText = preset.emailsCsv
                  } else {
                    editingPreset = preset
                  }
                }
                .testTag("email_preset_${preset.id}")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = if (hasEmails) "${preset.label} (${preset.emailList.size})" else "${preset.label} + Set",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold
                )
                Icon(
                  imageVector = Icons.Default.Edit,
                  contentDescription = "Edit ${preset.label}",
                  modifier = Modifier
                    .size(16.dp)
                    .clickable { editingPreset = preset },
                  tint = cs.onSurfaceVariant
                )
              }
            }
          }
          if (knownContactEmails.isNotEmpty()) {
            OutlinedButton(
              onClick = {
                val merged = (recipientsText.split(",") + knownContactEmails)
                  .map { it.trim() }
                  .filter { it.isNotBlank() }
                  .distinct()
                  .joinToString(", ")
                recipientsText = merged
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("email_autofill_contacts_btn")
            ) {
              Text("Auto-fill Contacts (${knownContactEmails.size})")
            }
          }
        }

        OutlinedTextField(
          value = recipientsText,
          onValueChange = { recipientsText = it },
          label = { Text("To (comma-separated emails, optional)") },
          placeholder = { Text("partner@example.com, family@example.com") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("email_recipients_input")
        )
      }
    }

    // 3. Attachments Bundle Card (PDF + .ics)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(Icons.Default.AttachFile, contentDescription = null, tint = cs.primary)
          Text(
            text = "Smart Attachments",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = cs.error, modifier = Modifier.size(20.dp))
            Column {
              Text("Attach Print Center PDF Packet", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = "${baseDraft.suggestedPdfSheetIds.size} matching household sheet(s) bundled automatically",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
          }
          Switch(
            checked = attachPdf,
            onCheckedChange = { attachPdf = it },
            modifier = Modifier.testTag("email_attach_pdf_switch")
          )
        }

        if (attachPdf) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !useInkSaverPdf,
              onClick = { useInkSaverPdf = false },
              label = { Text("Color PDF") },
              modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
              selected = useInkSaverPdf,
              onClick = { useInkSaverPdf = true },
              label = { Text("Ink-Saver B&W PDF") },
              modifier = Modifier.heightIn(min = 48.dp)
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
            Column {
              Text("Attach Calendar Invite (.ics)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = "Next ${baseDraft.suggestedIcsWindowDays} day(s) of FamilyOS schedule — works on iOS, Android & Desktop",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
              )
            }
          }
          Switch(
            checked = attachIcs,
            onCheckedChange = { attachIcs = it },
            modifier = Modifier.testTag("email_attach_ics_switch")
          )
        }
      }
    }

    // 4. Live Editable Draft & Send CTA Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Draft Preview",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          TextButton(
            onClick = {
              val refreshed = onBuildDraft(selectedTemplate)
              subjectText = refreshed.subject
              bodyText = refreshed.body
            },
            modifier = Modifier.heightIn(min = 48.dp)
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Refresh Live Data")
          }
        }

        OutlinedTextField(
          value = subjectText,
          onValueChange = { subjectText = it },
          label = { Text("Subject") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("email_subject_input")
        )

        OutlinedTextField(
          value = bodyText,
          onValueChange = { bodyText = it },
          label = { Text("Email Body") },
          minLines = 6,
          maxLines = 12,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("email_body_input")
        )

        val attachCount = (if (attachPdf) 1 else 0) + (if (attachIcs) 1 else 0)
        Spacer(Modifier.height(2.dp))
        Button(
          onClick = {
            onSendEmail(
              recipientsText,
              subjectText,
              bodyText,
              attachPdf,
              baseDraft.suggestedPdfSheetIds,
              useInkSaverPdf,
              attachIcs,
              baseDraft.suggestedIcsWindowDays
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("email_send_launcher_button"),
          shape = RoundedCornerShape(16.dp)
        ) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (attachCount > 0) {
              "Open in Email App ($attachCount Attachment${if (attachCount > 1) "s" else ""})"
            } else {
              "Open in Email App"
            },
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }

  editingPreset?.let { preset ->
    var draftEmails by remember(preset.id) { mutableStateOf(preset.emailsCsv) }
    AdaptiveFormDialog(
      onDismissRequest = { editingPreset = null },
      title = "Edit ${preset.label} Emails",
      footer = {
        AdaptiveDialogActionFooter(
          onCancel = { editingPreset = null },
          onConfirm = {
            onSavePreset(preset.copy(emailsCsv = draftEmails.trim()))
            if (draftEmails.isNotBlank()) recipientsText = draftEmails.trim()
            editingPreset = null
          },
          confirmLabel = "Save Preset"
        )
      }
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Save comma-separated addresses for one-tap reuse in FamilyOS Email Composer.",
          style = MaterialTheme.typography.bodySmall,
          color = cs.onSurfaceVariant
        )
        OutlinedTextField(
          value = draftEmails,
          onValueChange = { draftEmails = it },
          label = { Text("Email Addresses") },
          placeholder = { Text("alex@example.com, sam@example.com") },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

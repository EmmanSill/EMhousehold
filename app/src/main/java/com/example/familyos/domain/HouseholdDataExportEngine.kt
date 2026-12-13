package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.familyos.model.EmergencyReadinessSnapshot
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HouseholdPrintDataSnapshot
import com.example.familyos.model.PrintRenderOptions
import com.example.familyos.model.PrintableSheetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DesktopCsvExportDataset(
  val title: String,
  val subtitle: String,
  val fileSlug: String
) {
  FINANCE_BILLS_AND_ACCOUNTS(
    title = "Finance Accounts & Recurring Bills",
    subtitle = "Balances, yields, recurring bills, due days, and credit card summary",
    fileSlug = "finance_accounts_bills"
  ),
  SHOPPING_AND_PANTRY(
    title = "Shopping List & Pantry Inventory",
    subtitle = "Needed groceries, quantities, storage locations, and expiration dates",
    fileSlug = "shopping_pantry_inventory"
  ),
  CHORES_AND_TASKS(
    title = "Household Chores & Maintenance",
    subtitle = "Active chore schedule, assignees, due times, points, and home maintenance",
    fileSlug = "chores_maintenance"
  ),
  HEALTH_MEDS_AND_CABINET(
    title = "Health Schedules, Complaints & Medicine Cabinet",
    subtitle = "Medication/supplement routines, tracked complaints, and cabinet inventory",
    fileSlug = "health_medicine_cabinet"
  ),
  EMERGENCY_CONTACTS(
    title = "Safety Hotlines & Emergency Contacts",
    subtitle = "National/custom emergency numbers, household ICE contacts, and meeting points",
    fileSlug = "safety_emergency_contacts"
  ),
  FULL_HOUSEHOLD_SUMMARY(
    title = "All-in-One Household Master Export",
    subtitle = "Combined multi-section spreadsheet covering Finance, Kitchen, Chores & Health",
    fileSlug = "household_master_export"
  )
}

/**
 * Desktop-friendly export engine producing:
 * - RFC-4180 UTF-8 BOM CSV files (opens cleanly in Microsoft Excel on Windows & Google Sheets)
 * - Direct multi-page PDF saves via zero-permission Android Storage Access Framework (SAF)
 * - Synced Web/PWA Companion architecture & setup blueprint (.md)
 */
object HouseholdDataExportEngine {

  private const val TAG = "HouseholdDataExport"
  private const val UTF8_BOM = "\uFEFF"

  fun suggestedFileName(slug: String, extension: String): String {
    val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    return "FamilyOS_${slug}_$stamp.$extension"
  }

  fun buildCsvContent(
    dataset: DesktopCsvExportDataset,
    printSnapshot: HouseholdPrintDataSnapshot,
    healthSnapshot: HealthMedicineSnapshot,
    emergencySnapshot: EmergencyReadinessSnapshot
  ): String {
    val rows = mutableListOf<List<String>>()
    val cur = printSnapshot.currencySymbol.ifBlank { "$" }

    fun money(cents: Long): String {
      val neg = cents < 0
      val abs = kotlin.math.abs(cents)
      return "${if (neg) "-" else ""}$cur${abs / 100}.${"%02d".format(abs % 100)}"
    }

    when (dataset) {
      DesktopCsvExportDataset.FINANCE_BILLS_AND_ACCOUNTS -> {
        rows += listOf("Section", "Name", "Category / Type", "Scope", "Amount / Balance", "Due Day / Yield", "Status / Notes")
        printSnapshot.moneyLocations.forEach { loc ->
          rows += listOf(
            "Account",
            loc.name,
            loc.type.name.replace('_', ' '),
            loc.scope.name,
            money(loc.balanceCents),
            "${loc.annualYieldPercent}% APY",
            "${loc.institutionName} ${loc.storageLocationNote}".trim()
          )
        }
        printSnapshot.recurringExpenses.forEach { bill ->
          rows += listOf(
            "Recurring Bill",
            bill.name,
            bill.category.name.replace('_', ' '),
            bill.scope.name,
            money(bill.amountCents),
            "Day ${bill.dueDayOfMonth}",
            if (bill.paidThisMonth) "Paid This Month" else if (bill.isAutoPay) "Auto-Pay Scheduled" else "Due"
          )
        }
        printSnapshot.creditCards.forEach { card ->
          rows += listOf(
            "Credit Card",
            card.nickname,
            card.issuer,
            card.scope.name,
            money(card.statementBalanceCents),
            "Limit ${money(card.creditLimitCents)} • Due Day ${card.dueDayOfMonth}",
            "${card.aprPercent}% APR"
          )
        }
      }

      DesktopCsvExportDataset.SHOPPING_AND_PANTRY -> {
        rows += listOf("List", "Item Name", "Category", "Quantity", "Unit", "Location", "Status / Expiry")
        printSnapshot.groceryItems.forEach { g ->
          rows += listOf(
            "Shopping List",
            g.name,
            g.category.displayName,
            g.quantity.toString(),
            g.unit,
            g.storageLocationName,
            if (g.isPurchased) "Purchased" else g.restockReason.badgeLabel
          )
        }
        printSnapshot.inventoryItems.forEach { inv ->
          rows += listOf(
            "Pantry Inventory",
            inv.name,
            inv.category.displayName,
            inv.quantity.toString(),
            inv.unit,
            inv.location.displayName,
            inv.expirationDate.ifBlank { if (inv.needsRestock) "Needs Restock" else "In Stock" }
          )
        }
      }

      DesktopCsvExportDataset.CHORES_AND_TASKS -> {
        rows += listOf("Type", "Title", "Zone / Area", "Assignee", "Due Date / Time", "Points / Priority", "Status")
        printSnapshot.chores.filter { !it.isDeleted }.forEach { ch ->
          rows += listOf(
            "Chore",
            ch.title,
            ch.zone.name.replace('_', ' '),
            ch.assignedMemberName.ifBlank { ch.assignedMemberNames.joinToString(", ") },
            "${ch.dueDateString} ${ch.dueTime}".trim(),
            "${ch.points} pts",
            ch.status.name
          )
        }
        printSnapshot.maintenanceTasks.forEach { m ->
          rows += listOf(
            "Home Maintenance",
            m.title,
            m.systemCategory.name.replace('_', ' '),
            m.assignedMemberName,
            m.dueDateString,
            m.scheduleType.name,
            m.status.name
          )
        }
      }

      DesktopCsvExportDataset.HEALTH_MEDS_AND_CABINET -> {
        rows += listOf("Section", "Member / Owner", "Name / Title", "Category / Kind", "Dosage / Qty", "Schedule / Status", "Safety & Notes")
        healthSnapshot.schedules.forEach { s ->
          rows += listOf(
            "Medication Routine",
            s.memberName,
            s.name,
            s.kind.displayName,
            s.dosage,
            "${s.frequency.shortLabel} (${s.reminderTimes.joinToString(" / ")})",
            listOf(s.instructions, s.purpose, s.notes).filter { it.isNotBlank() }.joinToString(" | ")
          )
        }
        healthSnapshot.complaints.forEach { c ->
          val remedies = c.treatments.joinToString("; ") { t ->
            "${t.name} [${if (t.isAlternativeRemedy) "Alt" else "Med"}: ${t.reliefRating.displayName}]"
          }
          rows += listOf(
            "Medical Complaint",
            c.memberName,
            c.title,
            "${c.bodyAreaOrCategory} (${c.severity.shortLabel})",
            c.onsetDateLabel,
            c.status.displayName,
            listOf(c.symptoms, remedies, c.doctorFollowUpNote).filter { it.isNotBlank() }.joinToString(" | ")
          )
        }
        healthSnapshot.cabinetItems.forEach { item ->
          rows += listOf(
            "Medicine Cabinet",
            item.assignedMemberName.ifBlank { "Shared Family" },
            item.name,
            item.category.displayName,
            "${item.quantityOnHand} ${item.unitLabel}",
            "${item.expiryStatus().label}${if (item.expiryDateIso.isNotBlank()) " (${item.expiryDateIso})" else ""}",
            listOf(item.activeIngredientOrHerb, item.storageLocation, item.ageAndSafetyNotes).filter { it.isNotBlank() }.joinToString(" | ")
          )
        }
      }

      DesktopCsvExportDataset.EMERGENCY_CONTACTS -> {
        rows += listOf("Section", "Name / Label", "Phone Number", "Category / Role", "Notes")
        emergencySnapshot.nationalEmergencyContacts.forEach { n ->
          rows += listOf("Emergency Hotline", n.label, n.number, n.category.shortLabel, n.description)
        }
        emergencySnapshot.medicalCards.forEach { mc ->
          val details = listOf(
            mc.bloodType.takeIf { it.isNotBlank() }?.let { "Blood: $it" },
            mc.allergies.takeIf { it.isNotBlank() }?.let { "Allergies: $it" },
            mc.primaryDoctorName.takeIf { it.isNotBlank() }?.let { "Doctor: $it ${mc.primaryDoctorPhone}".trim() }
          ).filterNotNull().joinToString(" | ")
          rows += listOf(
            "Member Medical / ICE",
            mc.memberName,
            mc.emergencyContactPhone,
            mc.emergencyContactName.ifBlank { mc.role },
            details
          )
        }
        emergencySnapshot.homeProfile.spots.forEach { sp ->
          rows += listOf("Home Safety Spot", sp.label, "", sp.type.name.replace('_', ' '), "${sp.locationDescription} ${sp.instructions}".trim())
        }
      }

      DesktopCsvExportDataset.FULL_HOUSEHOLD_SUMMARY -> {
        rows += listOf("Module", "Item", "Details", "Status / Value")
        printSnapshot.moneyLocations.forEach {
          rows += listOf("Finance Account", it.name, it.institutionName, money(it.balanceCents))
        }
        printSnapshot.recurringExpenses.forEach {
          rows += listOf("Recurring Bill", it.name, "Due Day ${it.dueDayOfMonth}", money(it.amountCents))
        }
        printSnapshot.groceryItems.filter { !it.isPurchased }.forEach {
          rows += listOf("Shopping Needed", it.name, "${it.quantity} ${it.unit}", it.restockReason.badgeLabel)
        }
        printSnapshot.chores.filter { !it.isDeleted }.forEach {
          rows += listOf("Chore", it.title, it.assignedMemberName, it.status.name)
        }
        healthSnapshot.schedules.forEach {
          rows += listOf("Medication", it.name, "${it.memberName} • ${it.dosage}", it.reminderTimes.joinToString(", "))
        }
        healthSnapshot.cabinetItems.forEach {
          rows += listOf("Medicine Cabinet", it.name, it.storageLocation, "${it.quantityOnHand} ${it.unitLabel}")
        }
      }
    }

    return buildString {
      append(UTF8_BOM)
      rows.forEach { row ->
        append(row.joinToString(",") { escapeCsvCell(it) })
        append("\r\n")
      }
    }
  }

  private fun escapeCsvCell(raw: String): String {
    val clean = raw.replace("\r\n", " ").replace("\n", " ")
    val needsQuotes = clean.contains(',') || clean.contains('"') || clean.contains('\n')
    return if (needsQuotes) "\"${clean.replace("\"", "\"\"")}\"" else clean
  }

  suspend fun writeTextToUri(
    context: Context,
    uri: Uri,
    content: String
  ): Boolean = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        out.write(content.toByteArray(Charsets.UTF_8))
        out.flush()
      } != null
    }.getOrElse { err ->
      Log.e(TAG, "Failed writing text export to URI", err)
      false
    }
  }

  suspend fun writePrintPacketPdfToUri(
    context: Context,
    uri: Uri,
    sheets: List<PrintableSheetType>,
    snapshot: HouseholdPrintDataSnapshot,
    options: PrintRenderOptions
  ): Boolean = withContext(Dispatchers.IO) {
    if (sheets.isEmpty()) return@withContext false
    val pdf = PdfDocument()
    try {
      val pageW = options.paperSize.pdfWidthPts
      val pageH = options.paperSize.pdfHeightPts
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
      sheets.forEachIndexed { idx, sheet ->
        val bmp = HouseholdPrintPacketEngine.renderSheetBitmap(
          sheet = sheet,
          snapshot = snapshot,
          options = options,
          pageNumber = idx + 1,
          totalPages = sheets.size,
          scale = 1.0f,
          context = context
        )
        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, idx + 1).create()
        val page = pdf.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, null, Rect(0, 0, pageW, pageH), paint)
        pdf.finishPage(page)
        if (!bmp.isRecycled) bmp.recycle()
      }
      context.contentResolver.openOutputStream(uri)?.use { out ->
        pdf.writeTo(out)
        out.flush()
      } != null
    } catch (e: Exception) {
      Log.e(TAG, "Failed saving PDF packet via SAF", e)
      false
    } finally {
      pdf.close()
    }
  }

  fun shareTextFile(
    context: Context,
    fileName: String,
    mimeType: String,
    content: String,
    chooserTitle: String
  ): Boolean {
    return runCatching {
      val dir = File(context.cacheDir, "desktop_exports").apply { if (!exists()) mkdirs() }
      val file = File(dir, fileName)
      FileOutputStream(file).use { it.write(content.toByteArray(Charsets.UTF_8)) }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, fileName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(Intent.createChooser(intent, chooserTitle))
      true
    }.getOrElse { err ->
      Log.e(TAG, "Failed sharing exported file", err)
      false
    }
  }
}


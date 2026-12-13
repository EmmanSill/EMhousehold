package com.example.familyos.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// -----------------------------------------------------------------------------
// 1. Medication & Supplement Routine System
// -----------------------------------------------------------------------------

enum class MedicationItemKind(val displayName: String, val shortLabel: String) {
  PRESCRIPTION("Prescription Medication", "Prescription"),
  OTC_MEDICATION("Over-the-Counter Med", "OTC Med"),
  SUPPLEMENT("Vitamin / Supplement", "Supplement"),
  ALTERNATIVE_REMEDY("Herbal / Alternative Remedy", "Herbal / Alt")
}

enum class MedicationFrequency(val displayName: String, val shortLabel: String) {
  DAILY("Every Day", "Daily"),
  TWICE_DAILY("Twice Daily", "2x Daily"),
  SPECIFIC_DAYS("Specific Days", "Custom Days"),
  WEEKLY("Weekly", "Weekly"),
  AS_NEEDED("As Needed (PRN)", "As Needed")
}

enum class DoseLogStatus(val displayName: String) {
  TAKEN("Taken"),
  SKIPPED("Skipped")
}

data class MedicationReminderSchedule(
  val id: String = "med_sched_${UUID.randomUUID().toString().take(8)}",
  val memberId: String = "",
  val memberName: String = "",
  val name: String = "",
  val kind: MedicationItemKind = MedicationItemKind.SUPPLEMENT,
  val dosage: String = "",
  val instructions: String = "",
  val purpose: String = "",
  val frequency: MedicationFrequency = MedicationFrequency.DAILY,
  val reminderTimes: List<String> = listOf("08:00"), // 24h "HH:mm"
  val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7), // 1=Mon .. 7=Sun
  val reminderEnabled: Boolean = true,
  val linkedCabinetItemId: String = "",
  val active: Boolean = true,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val primaryTimeLabel: String
    get() = reminderTimes.firstOrNull().orEmpty().ifBlank { "08:00" }
}

data class MedicationDoseLog(
  val id: String = "dose_${UUID.randomUUID().toString().take(8)}",
  val scheduleId: String = "",
  val memberId: String = "",
  val memberName: String = "",
  val medicationName: String = "",
  val dateKey: String = todayDateKey(), // yyyy-MM-dd
  val scheduledTime: String = "08:00",
  val status: DoseLogStatus = DoseLogStatus.TAKEN,
  val loggedAtMillis: Long = System.currentTimeMillis(),
  val notes: String = ""
) {
  companion object {
    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
  }
}

// -----------------------------------------------------------------------------
// 2. Household Member Medical Complaints & Remedy Tracking
// -----------------------------------------------------------------------------

enum class ComplaintSeverity(val displayName: String, val shortLabel: String) {
  MILD("Mild", "Mild"),
  MODERATE("Moderate", "Moderate"),
  SEVERE("Severe / Urgent", "Severe")
}

enum class ComplaintStatus(val displayName: String, val shortLabel: String) {
  ACTIVE("Active", "Active"),
  MONITORING("Monitoring", "Monitoring"),
  RESOLVED("Resolved", "Resolved")
}

enum class RemedyReliefRating(val displayName: String) {
  HELPED_GREATLY("Helped Greatly"),
  MILD_RELIEF("Mild Relief"),
  NO_RELIEF("No Relief"),
  UNCERTAIN("Still Observing")
}

data class AppliedTreatmentRecord(
  val id: String = "treat_${UUID.randomUUID().toString().take(8)}",
  val name: String = "",
  val isAlternativeRemedy: Boolean = false,
  val dosageOrMethod: String = "",
  val reliefRating: RemedyReliefRating = RemedyReliefRating.UNCERTAIN,
  val notes: String = "",
  val recordedAtMillis: Long = System.currentTimeMillis()
)

data class MemberMedicalComplaint(
  val id: String = "comp_${UUID.randomUUID().toString().take(8)}",
  val memberId: String = "",
  val memberName: String = "",
  val title: String = "",
  val bodyAreaOrCategory: String = "General",
  val symptoms: String = "",
  val triggersOrNotes: String = "",
  val severity: ComplaintSeverity = ComplaintSeverity.MILD,
  val status: ComplaintStatus = ComplaintStatus.ACTIVE,
  val onsetDateLabel: String = "",
  val doctorFollowUpNote: String = "",
  val treatments: List<AppliedTreatmentRecord> = emptyList(),
  val updatedAtMillis: Long = System.currentTimeMillis()
)

// -----------------------------------------------------------------------------
// 3. Family Medicine Cabinet & Remedy Inventory
// -----------------------------------------------------------------------------

enum class MedicineCabinetCategory(val displayName: String, val shortLabel: String) {
  PAIN_FEVER("Pain & Fever Relief", "Pain/Fever"),
  COLD_ALLERGY("Cold, Flu & Allergy", "Cold/Allergy"),
  DIGESTIVE("Digestive & Hydration", "Digestive"),
  VITAMINS_SUPPLEMENTS("Vitamins & Supplements", "Supplements"),
  HERBAL_ALTERNATIVE("Herbal & Natural Remedies", "Herbal/Alt"),
  FIRST_AID_TOPICAL("First Aid & Topicals", "First Aid"),
  PRESCRIPTION("Prescriptions", "Rx")
}

data class MedicineCabinetItem(
  val id: String = "cab_${UUID.randomUUID().toString().take(8)}",
  val name: String = "",
  val activeIngredientOrHerb: String = "",
  val category: MedicineCabinetCategory = MedicineCabinetCategory.PAIN_FEVER,
  val isAlternativeRemedy: Boolean = false,
  val quantityOnHand: Int = 1,
  val unitLabel: String = "tablets",
  val lowStockThreshold: Int = 4,
  val expiryDateIso: String = "", // yyyy-MM-dd (optional)
  val storageLocation: String = "Medicine Cabinet",
  val ageAndSafetyNotes: String = "",
  val assignedMemberName: String = "", // blank = shared family stock
  val updatedAtMillis: Long = System.currentTimeMillis()
) {
  val isOutOfStock: Boolean get() = quantityOnHand <= 0
  val isLowStock: Boolean get() = quantityOnHand in 1..lowStockThreshold

  fun expiryStatus(nowMillis: Long = System.currentTimeMillis()): CabinetExpiryStatus {
    val clean = expiryDateIso.trim()
    if (clean.isBlank()) return CabinetExpiryStatus.NO_DATE
    val parsed = runCatching {
      SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(clean)?.time
    }.getOrNull() ?: return CabinetExpiryStatus.NO_DATE
    val daysLeft = ((parsed - nowMillis) / 86_400_000L).toInt()
    return when {
      daysLeft < 0 -> CabinetExpiryStatus.EXPIRED
      daysLeft <= 30 -> CabinetExpiryStatus.EXPIRING_SOON
      else -> CabinetExpiryStatus.GOOD
    }
  }
}

enum class CabinetExpiryStatus(val label: String) {
  GOOD("Valid"),
  EXPIRING_SOON("Expiring Soon"),
  EXPIRED("Expired"),
  NO_DATE("No Expiry Set")
}

// -----------------------------------------------------------------------------
// 4. Common Ailments Guide & AI Wellness Advisor
// -----------------------------------------------------------------------------

data class CommonAilmentGuide(
  val id: String,
  val title: String,
  val category: String,
  val keywords: List<String>,
  val otcOptions: List<String>,
  val alternativeRemedies: List<String>,
  val homeComfortCare: List<String>,
  val redFlagWarnings: List<String>
)

data class AiWellnessAdviceResult(
  val symptomSummary: String = "",
  val memberContextLabel: String = "",
  val gentleHomeAndAlternativeRemedies: List<String> = emptyList(),
  val generalOtcOptionsToDiscuss: List<String> = emptyList(),
  val matchingCabinetItems: List<String> = emptyList(),
  val allergyAndSafetyCautions: List<String> = emptyList(),
  val seekImmediateCareSigns: List<String> = emptyList(),
  val medicalDisclaimer: String = DEFAULT_HEALTH_DISCLAIMER
)

sealed interface HealthAiUiState {
  data object Idle : HealthAiUiState
  data object Loading : HealthAiUiState
  data class Success(val advice: AiWellnessAdviceResult) : HealthAiUiState
  data class Error(val message: String) : HealthAiUiState
}

enum class HealthMedicinePrintSheetType(
  val title: String,
  val subtitle: String,
  val badge: String
) {
  MEDICATION_SCHEDULE(
    title = "Daily Medication & Supplement Schedule",
    subtitle = "Organized dosage times, instructions, and daily check-off grid",
    badge = "SCHEDULE"
  ),
  MEDICAL_COMPLAINTS_LOG(
    title = "Medical Complaints & Treatments Summary",
    subtitle = "Tracked symptoms, medications, alternative remedies, and doctor follow-ups",
    badge = "HEALTH LOG"
  ),
  MEDICINE_CABINET_AUDIT(
    title = "Family Medicine Cabinet & Expiry Audit",
    subtitle = "Household medications, supplements, natural remedies, stock counts, and expiries",
    badge = "CABINET"
  )
}

data class HealthMedicineSnapshot(
  val schedules: List<MedicationReminderSchedule> = emptyList(),
  val doseLogs: List<MedicationDoseLog> = emptyList(),
  val complaints: List<MemberMedicalComplaint> = emptyList(),
  val cabinetItems: List<MedicineCabinetItem> = emptyList(),
  val linkedRoutineIdsByMember: Map<String, String> = emptyMap(),
  val lastRoutineSyncMillis: Long = 0L,
  val updatedAtMillis: Long = System.currentTimeMillis()
)

data class HealthMedicineSummary(
  val totalSchedulesToday: Int = 0,
  val completedDosesToday: Int = 0,
  val activeComplaintsCount: Int = 0,
  val cabinetTotalCount: Int = 0,
  val lowOrOutOfStockCount: Int = 0,
  val expiredOrSoonCount: Int = 0
) {
  val adherencePercentToday: Int
    get() = if (totalSchedulesToday <= 0) 100 else ((completedDosesToday * 100f) / totalSchedulesToday).toInt().coerceIn(0, 100)
}

const val DEFAULT_HEALTH_DISCLAIMER =
  "Informational household wellness reference only — not a medical diagnosis or prescription. Always consult a licensed doctor or pharmacist before starting, combining, or giving medications or herbal remedies (especially for children, pregnancy, or chronic conditions)."

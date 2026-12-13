package com.example.familyos.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.util.Log
import androidx.core.content.FileProvider
import com.example.familyos.model.CivicRightsScenarioGuide
import com.example.familyos.model.EmergencyCategory
import com.example.familyos.model.EmergencyHotlineCategory
import com.example.familyos.model.EmergencyPosterType
import com.example.familyos.model.EmergencyScenario
import com.example.familyos.model.ExternalContact
import com.example.familyos.model.HomeSafetyProfile
import com.example.familyos.model.MemberMedicalCard
import com.example.familyos.model.NationalEmergencyContact
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

/**
 * Generates optional calm editorial safety illustrations (`Firebase.ai` with `gemini-nano-banana-2.1`)
 * and renders high-contrast printable Wall Posters & Fridge Sheets for:
 * 1. Scenario Action Wall Posters (numbered steps, kid cues, roles, mastery punch stars)
 * 2. Home Shutoffs, Exits & Family Meeting Spots Map
 * 3. Fridge Emergency Contacts & Family Medical/Allergy Cards
 */
object EmergencyPosterRenderer {

  private const val TAG = "EmergencyPosterRenderer"
  private const val AI_IMAGE_MODEL = "gemini-nano-banana-2.1"
  private const val AI_TIMEOUT_MS = 60_000L
  private const val POSTER_ART_DIR = "emergency_posters"

  private val imageModel by lazy {
    Firebase.ai.generativeModel(
      modelName = AI_IMAGE_MODEL,
      generationConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
      }
    )
  }

  private fun artDir(context: Context): File {
    val dir = File(context.applicationContext.filesDir, POSTER_ART_DIR)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun generateSafetyIllustration(
    context: Context,
    scenario: EmergencyScenario
  ): Result<String> = withContext(Dispatchers.IO) {
    try {
      val stepSummary = scenario.steps.take(4).joinToString("; ") { it.title }
      val prompt = """
        Create a warm, calm, modern Nordic-style editorial family safety poster illustration for:
        "${scenario.title}" (${scenario.category.displayName}).
        Key visual themes: $stepSummary.
        Style guidelines:
        - Friendly, reassuring, clear flat-editorial illustration with warm cream background, emerald green, soft sky blue, and muted coral accents.
        - Empowering and kid-friendly—NEVER scary, violent, dark, or graphic.
        - Wide horizontal banner composition (16:9).
        - NO text, NO words, NO letters, NO numbers inside the artwork.
      """.trimIndent()

      val response = withTimeout(AI_TIMEOUT_MS) {
        imageModel.generateContent(prompt)
      }
      val imgPart = response.candidates
        .firstOrNull()
        ?.content
        ?.parts
        ?.filterIsInstance<ImagePart>()
        ?.firstOrNull()
        ?: return@withContext Result.failure(IllegalStateException("AI did not return an illustration image."))

      val bmp = imgPart.image
      val cleanId = scenario.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
      val outFile = File(artDir(context), "poster_${cleanId}.jpg")
      FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
      }
      Result.success(outFile.absolutePath)
    } catch (ce: CancellationException) {
      throw ce
    } catch (te: TimeoutCancellationException) {
      Result.failure(Exception("Illustration timed out. Tap Generate Illustration to try again."))
    } catch (qe: QuotaExceededException) {
      Result.failure(Exception("AI image limit reached temporarily. Please try again shortly."))
    } catch (e: Exception) {
      Log.e(TAG, "Safety illustration generation failed", e)
      Result.failure(Exception(e.message ?: "Unable to generate safety poster artwork right now."))
    }
  }

  fun renderPosterBitmap(
    posterType: EmergencyPosterType,
    householdName: String,
    scenario: EmergencyScenario?,
    homeProfile: HomeSafetyProfile,
    medicalCards: List<MemberMedicalCard>,
    externalEmergencyContacts: List<ExternalContact>,
    selectedCountryName: String = "United States",
    nationalContacts: List<NationalEmergencyContact> = emptyList(),
    selectedRightsGuide: CivicRightsScenarioGuide? = null,
    personalLegalContactName: String = "",
    personalLegalContactPhone: String = "",
    inkSaver: Boolean = false,
    widthPx: Int = 1240,
    heightPx: Int = 1754
  ): Bitmap {
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)

    val accent = when {
      inkSaver -> Color.parseColor("#111827")
      posterType == EmergencyPosterType.MEDICAL_AND_ICE_FRIDGE_SHEET -> Color.parseColor("#B91C1C")
      posterType == EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER -> Color.parseColor("#B91C1C")
      posterType == EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD -> Color.parseColor("#1E3A8A")
      posterType == EmergencyPosterType.RIGHTS_SCENARIO_SHEET -> Color.parseColor("#1E3A8A")
      posterType == EmergencyPosterType.HOME_SHUTOFFS_AND_EXITS -> Color.parseColor("#0F766E")
      scenario?.category == EmergencyCategory.FIRE_EVACUATION -> Color.parseColor("#C2410C")
      scenario?.category == EmergencyCategory.MEDICAL_FIRST_AID -> Color.parseColor("#B91C1C")
      scenario?.category == EmergencyCategory.WEATHER_OUTAGE -> Color.parseColor("#0369A1")
      else -> Color.parseColor("#15803D")
    }
    val softBg = if (inkSaver) Color.parseColor("#F8FAFC") else Color.parseColor("#F1F5F9")
    val ink = Color.parseColor("#0F172A")
    val muted = Color.parseColor("#475569")

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 5f
      color = accent
    }
    canvas.drawRoundRect(RectF(24f, 24f, widthPx - 24f, heightPx - 24f), 26f, 26f, borderPaint)

    val margin = 52f
    var y = 52f

    // Header Banner
    val headerRect = RectF(margin, y, widthPx - margin, y + 148f)
    val headerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (inkSaver) Color.WHITE else accent
    }
    canvas.drawRoundRect(headerRect, 20f, 20f, headerFill)
    if (inkSaver) {
      canvas.drawRoundRect(headerRect, 20f, 20f, borderPaint)
    }

    val headerTextColor = if (inkSaver) ink else Color.WHITE
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerTextColor
      textSize = 38f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = headerTextColor
      textSize = 23f
    }

    val mainTitle = when (posterType) {
      EmergencyPosterType.SCENARIO_ACTION_POSTER -> scenario?.title ?: "Family Emergency Action Plan"
      EmergencyPosterType.HOME_SHUTOFFS_AND_EXITS -> "Home Shutoffs, Exits & Meeting Spots"
      EmergencyPosterType.MEDICAL_AND_ICE_FRIDGE_SHEET -> "Emergency Contacts & Family Medical Card"
      EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER -> "$selectedCountryName Emergency Speed-Dial"
      EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD -> "Know Your Rights • Pocket Wallet Card"
      EmergencyPosterType.RIGHTS_SCENARIO_SHEET -> selectedRightsGuide?.title ?: "Know Your Rights Reference"
    }
    canvas.drawText(mainTitle.take(44), margin + 28f, y + 66f, titlePaint)
    val subLine = when (posterType) {
      EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD, EmergencyPosterType.RIGHTS_SCENARIO_SHEET ->
        "$selectedCountryName • $householdName • Emergency: ${homeProfile.emergencyNumber.ifBlank { "911" }}"
      else ->
        "$householdName • EMERGENCY CALL: ${homeProfile.emergencyNumber.ifBlank { "911" }}"
    }
    canvas.drawText(
      subLine.take(66),
      margin + 28f,
      y + 114f,
      subPaint
    )
    y += 178f

    when (posterType) {
      EmergencyPosterType.SCENARIO_ACTION_POSTER -> {
        drawScenarioPosterBody(canvas, scenario, homeProfile, widthPx, heightPx, margin, y, accent, softBg, ink, muted)
      }
      EmergencyPosterType.HOME_SHUTOFFS_AND_EXITS -> {
        drawHomeMapBody(canvas, homeProfile, widthPx, heightPx, margin, y, accent, softBg, ink, muted)
      }
      EmergencyPosterType.MEDICAL_AND_ICE_FRIDGE_SHEET -> {
        drawMedicalIceBody(canvas, homeProfile, medicalCards, externalEmergencyContacts, widthPx, heightPx, margin, y, accent, softBg, ink, muted)
      }
      EmergencyPosterType.NATIONAL_SPEED_DIAL_POSTER -> {
        drawNationalSpeedDialBody(
          canvas = canvas,
          countryName = selectedCountryName,
          contacts = nationalContacts,
          homeProfile = homeProfile,
          externalEmergencyContacts = externalEmergencyContacts,
          personalLegalContactName = personalLegalContactName,
          personalLegalContactPhone = personalLegalContactPhone,
          widthPx = widthPx,
          heightPx = heightPx,
          margin = margin,
          startY = y,
          accent = accent,
          softBg = softBg,
          ink = ink,
          muted = muted
        )
      }
      EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD -> {
        drawRightsWalletCardBody(
          canvas = canvas,
          countryName = selectedCountryName,
          guide = selectedRightsGuide,
          homeProfile = homeProfile,
          nationalContacts = nationalContacts,
          personalLegalContactName = personalLegalContactName,
          personalLegalContactPhone = personalLegalContactPhone,
          widthPx = widthPx,
          heightPx = heightPx,
          margin = margin,
          startY = y,
          accent = accent,
          softBg = softBg,
          ink = ink,
          muted = muted
        )
      }
      EmergencyPosterType.RIGHTS_SCENARIO_SHEET -> {
        drawRightsScenarioSheetBody(
          canvas = canvas,
          guide = selectedRightsGuide,
          personalLegalContactName = personalLegalContactName,
          personalLegalContactPhone = personalLegalContactPhone,
          widthPx = widthPx,
          heightPx = heightPx,
          margin = margin,
          startY = y,
          accent = accent,
          softBg = softBg,
          ink = ink,
          muted = muted
        )
      }
    }

    // Footer
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 19f
    }
    val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
    val footerNote = when (posterType) {
      EmergencyPosterType.RIGHTS_WALLET_POCKET_CARD, EmergencyPosterType.RIGHTS_SCENARIO_SHEET ->
        "Printed $dateStr • Educational civic reference only — not formal legal advice • Stay calm & safe."
      else ->
        "FamilyOS Safety & Readiness Hub • Printed $dateStr • Call ${homeProfile.emergencyNumber.ifBlank { "911" }} in a real crisis"
    }
    canvas.drawText(footerNote, margin, heightPx - 44f, footerPaint)
    return bmp
  }

  private fun drawScenarioPosterBody(
    canvas: Canvas,
    scenario: EmergencyScenario?,
    homeProfile: HomeSafetyProfile,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    if (scenario == null) return

    // Optional AI illustration banner
    if (scenario.posterImagePath.isNotBlank()) {
      val artFile = File(scenario.posterImagePath)
      if (artFile.exists()) {
        val artBmp = BitmapFactory.decodeFile(artFile.absolutePath)
        if (artBmp != null) {
          val boxH = 310f
          val dst = RectF(margin, y, widthPx - margin, y + boxH)
          canvas.drawBitmap(artBmp, Rect(0, 0, artBmp.width, artBmp.height), dst, null)
          artBmp.recycle()
          y += boxH + 26f
        }
      }
    }

    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
    val numFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    val numText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 28f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val stepTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 28f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 22f
    }
    val kidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 21f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Numbered Steps
    val maxStepsY = heightPx - 360f
    scenario.steps.sortedBy { it.orderIndex }.forEachIndexed { idx, step ->
      if (y > maxStepsY) return@forEachIndexed
      val cardH = 148f
      canvas.drawRoundRect(RectF(margin, y, widthPx - margin, y + cardH), 18f, 18f, cardFill)
      canvas.drawCircle(margin + 42f, y + 48f, 26f, numFill)
      canvas.drawText("${idx + 1}", margin + 42f, y + 58f, numText)
      canvas.drawText("${step.title} (${step.targetSeconds}s)", margin + 84f, y + 54f, stepTitlePaint)
      drawWrappedText(canvas, step.actionInstruction, margin + 84f, y + 88f, widthPx - margin * 2 - 104f, bodyPaint, maxLines = 2)
      if (step.kidCue.isNotBlank()) {
        canvas.drawText("Kid Cue: ${step.kidCue.take(78)}", margin + 84f, y + 132f, kidPaint)
      }
      y += cardH + 16f
    }

    // Family Roles & Practice Stars Box
    val rolesTop = min(y + 10f, heightPx - 280f)
    canvas.drawRoundRect(RectF(margin, rolesTop, widthPx - margin, heightPx - 88f), 18f, 18f, cardFill)
    canvas.drawText("Family Roles & Practice Tracker", margin + 24f, rolesTop + 42f, stepTitlePaint)
    var ry = rolesTop + 76f
    scenario.roleAssignments.take(3).forEach { role ->
      val assignee = role.assignedMemberName.ifBlank { "Assign in Safety Hub" }
      canvas.drawText(
        "• ${role.roleTitle} ($assignee): ${role.kidFriendlyDescription.take(66)}",
        margin + 24f,
        ry,
        bodyPaint
      )
      ry += 32f
    }
    val nearSpot = homeProfile.spots.firstOrNull { it.type.name == "MEETING_SPOT_NEAR" }?.locationDescription
    if (!nearSpot.isNullOrBlank()) {
      canvas.drawText("Outside Meeting Spot: $nearSpot", margin + 24f, heightPx - 112f, kidPaint)
    }
  }

  private fun drawHomeMapBody(
    canvas: Canvas,
    homeProfile: HomeSafetyProfile,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 28f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 23f
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 24f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Address & Key Info Box
    canvas.drawRoundRect(RectF(margin, y, widthPx - margin, y + 170f), 18f, 18f, cardFill)
    canvas.drawText("Home Address (Recite to Emergency Dispatch)", margin + 24f, y + 42f, accentPaint)
    canvas.drawText(
      homeProfile.homeAddress.ifBlank { "Add your street address in Safety Hub → Home Map" },
      margin + 24f,
      y + 82f,
      headingPaint
    )
    canvas.drawText(
      "Cross-Streets: ${homeProfile.crossStreets.ifBlank { "—" }}   |   Access/Gate: ${homeProfile.gateOrAccessCode.ifBlank { "—" }}",
      margin + 24f,
      y + 118f,
      bodyPaint
    )
    canvas.drawText(
      "Out-of-Area Contact: ${homeProfile.outOfAreaContactName.ifBlank { "Not set" }} ${homeProfile.outOfAreaContactPhone}",
      margin + 24f,
      y + 150f,
      bodyPaint
    )
    y += 196f

    // Spots Grid
    homeProfile.spots.forEach { spot ->
      if (y > heightPx - 160f) return@forEach
      val boxH = 136f
      canvas.drawRoundRect(RectF(margin, y, widthPx - margin, y + boxH), 16f, 16f, cardFill)
      canvas.drawText("${spot.type.shortLabel.uppercase()}: ${spot.label}", margin + 24f, y + 40f, headingPaint)
      canvas.drawText(
        "Where: ${spot.locationDescription.ifBlank { "Tap to fill exact location in FamilyOS" }}",
        margin + 24f,
        y + 76f,
        accentPaint
      )
      drawWrappedText(canvas, spot.instructions, margin + 24f, y + 108f, widthPx - margin * 2 - 48f, bodyPaint, maxLines = 2)
      y += boxH + 16f
    }
  }

  private fun drawMedicalIceBody(
    canvas: Canvas,
    homeProfile: HomeSafetyProfile,
    medicalCards: List<MemberMedicalCard>,
    externalEmergencyContacts: List<ExternalContact>,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 27f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 22f
    }
    val alertPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 24f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Top Hotlines Banner
    canvas.drawRoundRect(RectF(margin, y, widthPx - margin, y + 136f), 18f, 18f, cardFill)
    canvas.drawText(
      "EMERGENCY: ${homeProfile.emergencyNumber.ifBlank { "911" }}   •   POISON CONTROL: ${homeProfile.poisonControlNumber.ifBlank { "1-800-222-1222" }}",
      margin + 24f,
      y + 46f,
      alertPaint
    )
    canvas.drawText(
      "Address: ${homeProfile.homeAddress.ifBlank { "Set in Safety Hub" }}",
      margin + 24f,
      y + 84f,
      headingPaint
    )
    canvas.drawText(
      "Out-of-Area Family Check-In: ${homeProfile.outOfAreaContactName.ifBlank { "—" }} (${homeProfile.outOfAreaContactPhone.ifBlank { "—" }})",
      margin + 24f,
      y + 116f,
      bodyPaint
    )
    y += 162f

    // Family Medical Cards
    canvas.drawText("Family Medical & Allergy Profiles", margin, y + 26f, alertPaint)
    y += 44f
    medicalCards.take(5).forEach { card ->
      if (y > heightPx - 290f) return@forEach
      val boxH = 148f
      canvas.drawRoundRect(RectF(margin, y, widthPx - margin, y + boxH), 16f, 16f, cardFill)
      canvas.drawText(
        "${card.memberName} (${card.role.ifBlank { "Family" }}) • Blood: ${card.bloodType.ifBlank { "—" }} • DOB: ${card.dateOfBirth.ifBlank { "—" }}",
        margin + 22f,
        y + 38f,
        headingPaint
      )
      canvas.drawText("Allergies: ${card.allergies.ifBlank { "None recorded" }}", margin + 22f, y + 72f, alertPaint)
      canvas.drawText("Meds / Conditions: ${listOf(card.medications, card.medicalConditions).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "None recorded" }}", margin + 22f, y + 104f, bodyPaint)
      canvas.drawText("Doctor / ICE: ${card.primaryDoctorName.ifBlank { "—" }} ${card.primaryDoctorPhone}  |  ${card.emergencyContactName} ${card.emergencyContactPhone}", margin + 22f, y + 132f, bodyPaint)
      y += boxH + 14f
    }

    // External Emergency Contacts
    if (externalEmergencyContacts.isNotEmpty() && y < heightPx - 180f) {
      y += 12f
      canvas.drawText("Household Emergency Contacts", margin, y + 24f, alertPaint)
      y += 40f
      externalEmergencyContacts.take(4).forEach { c ->
        if (y > heightPx - 90f) return@forEach
        canvas.drawText("• ${c.fullName} (${c.category.name}): ${c.phone.ifBlank { c.email }}", margin + 16f, y + 24f, bodyPaint)
        y += 32f
      }
    }
  }

  private fun drawNationalSpeedDialBody(
    canvas: Canvas,
    countryName: String,
    contacts: List<NationalEmergencyContact>,
    homeProfile: HomeSafetyProfile,
    externalEmergencyContacts: List<ExternalContact>,
    personalLegalContactName: String,
    personalLegalContactPhone: String,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 28f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 42f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 24f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 19f
    }

    canvas.drawText("NATIONAL EMERGENCY HOTLINES ($countryName)".uppercase(), margin, y + 24f, sectionPaint)
    y += 44f

    val ordered = contacts.sortedByDescending { it.isPinnedToSpeedDial }.take(8)
    val colGap = 20f
    val colW = (widthPx - margin * 2 - colGap) / 2f
    val cardH = 176f
    ordered.chunked(2).forEach { pair ->
      if (y + cardH > heightPx - 320f) return@forEach
      pair.forEachIndexed { idx, c ->
        val x = margin + idx * (colW + colGap)
        val rect = RectF(x, y, x + colW, y + cardH)
        canvas.drawRoundRect(rect, 18f, 18f, cardFill)
        val badgeText = if (c.isPinnedToSpeedDial) "★ SPEED DIAL • ${c.category.shortLabel}" else c.category.shortLabel
        canvas.drawText(badgeText.take(30), x + 20f, y + 32f, descPaint)
        canvas.drawText(c.number.take(18), x + 20f, y + 86f, numPaint)
        canvas.drawText(c.label.take(28), x + 20f, y + 120f, labelPaint)
        drawWrappedText(canvas, c.description, x + 20f, y + 146f, colW - 36f, descPaint, 2)
      }
      y += cardH + 16f
    }

    y += 12f
    val infoRect = RectF(margin, y, widthPx - margin, (heightPx - 92f).coerceAtLeast(y + 180f))
    canvas.drawRoundRect(infoRect, 18f, 18f, cardFill)
    var iy = y + 38f
    canvas.drawText("HOUSEHOLD ADDRESS, LEGAL & ICE CONTACTS", margin + 22f, iy, sectionPaint)
    iy += 36f
    val addr = homeProfile.homeAddress.ifBlank { "Write household street address & nearest cross-street here" }
    drawWrappedText(canvas, "Home Address: $addr", margin + 22f, iy, widthPx - margin * 2 - 44f, labelPaint, 2)
    iy += 54f
    val attorneyLine = if (personalLegalContactName.isNotBlank() || personalLegalContactPhone.isNotBlank()) {
      "Personal Attorney / Legal Contact: ${personalLegalContactName.ifBlank { "Legal Contact" }} • ${personalLegalContactPhone.ifBlank { "Add phone" }}"
    } else {
      "Personal Attorney / Legal Contact: ________________________________________"
    }
    canvas.drawText(attorneyLine.take(78), margin + 22f, iy, descPaint)
    iy += 34f
    val iceLine = externalEmergencyContacts.take(3).joinToString("   |   ") { "${it.fullName}: ${it.phone}" }
      .ifBlank { "Family ICE Contacts: _____________________________________________________" }
    drawWrappedText(canvas, iceLine, margin + 22f, iy, widthPx - margin * 2 - 44f, descPaint, 2)
  }

  private fun drawRightsWalletCardBody(
    canvas: Canvas,
    countryName: String,
    guide: CivicRightsScenarioGuide?,
    homeProfile: HomeSafetyProfile,
    nationalContacts: List<NationalEmergencyContact>,
    personalLegalContactName: String,
    personalLegalContactPhone: String,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    var y = startY
    val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 22f
    }
    canvas.drawText("Cut along the outer dashed box and fold down the center line to keep in your wallet or glovebox.", margin, y + 22f, infoPaint)
    y += 46f

    // Bi-fold Wallet Card Box (Front & Back side-by-side)
    val cardTop = y
    val cardBottom = y + 660f
    val midX = widthPx / 2f
    val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3f
      color = accent
      pathEffect = android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }
    canvas.drawRect(margin, cardTop, widthPx - margin, cardBottom, dashPaint)
    canvas.drawLine(midX, cardTop, midX, cardBottom, dashPaint)

    val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 25f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 21f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 19f
    }
    val smallMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 17f
    }

    // LEFT PANEL: Calm Spoken Phrases
    val leftW = midX - margin - 40f
    var ly = cardTop + 42f
    canvas.drawText("CALM WORDS TO SAY ALOUD", margin + 20f, ly, headingPaint)
    ly += 34f
    val coreScripts = listOf(
      "\"I want to remain calm and respectful.\"",
      "\"Am I being detained, or am I free to leave?\"",
      "\"I do not consent to a search of my person, vehicle, bag, home, or phone.\"",
      "\"I am exercising my right to remain silent until I have spoken with a lawyer.\"",
      "\"Before opening my door, please show a judge-signed warrant through the window.\""
    )
    coreScripts.forEach { script ->
      val boxRect = RectF(margin + 18f, ly - 20f, midX - 18f, ly + 66f)
      canvas.drawRoundRect(boxRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg })
      drawWrappedText(canvas, script, margin + 28f, ly + 8f, leftW - 14f, boldPaint, 3)
      ly += 102f
    }

    // RIGHT PANEL: Rights Reminders + Numbers
    val rightX = midX + 20f
    val rightW = widthPx - margin - rightX - 16f
    var ry = cardTop + 42f
    canvas.drawText("CORE SAFETY & RIGHTS ($countryName)".take(34), rightX, ry, headingPaint)
    ry += 34f
    val bullets = listOf(
      "1. Keep hands visible and announce every movement slowly.",
      "2. Never run, argue roadside, or physically resist—dispute later.",
      "3. Do not sign statements or consent forms without legal advice.",
      "4. Write down badge numbers, names, time, and witnesses immediately."
    )
    bullets.forEach { b ->
      drawWrappedText(canvas, b, rightX, ry, rightW, bodyPaint, 2)
      ry += 60f
    }
    ry += 12f
    canvas.drawText("EMERGENCY & LEGAL CONTACTS", rightX, ry, headingPaint)
    ry += 32f
    val topContacts = nationalContacts.filter { it.isPinnedToSpeedDial }.ifEmpty { nationalContacts }.take(3)
    topContacts.forEach { c ->
      canvas.drawText("• ${c.label.take(22)}: ${c.number}", rightX, ry, boldPaint)
      ry += 30f
    }
    val legalLine = if (personalLegalContactName.isNotBlank() || personalLegalContactPhone.isNotBlank()) {
      "Attorney: ${personalLegalContactName.ifBlank { "Saved Contact" }} (${personalLegalContactPhone})"
    } else {
      "My Attorney / ICE: ___________________________"
    }
    ry += 10f
    drawWrappedText(canvas, legalLine, rightX, ry, rightW, bodyPaint, 2)
    ry += 56f
    drawWrappedText(
      canvas,
      guide?.legalAidResource?.ifBlank { NationalSafetyAndRightsCatalog.EDUCATIONAL_DISCLAIMER }
        ?: NationalSafetyAndRightsCatalog.EDUCATIONAL_DISCLAIMER,
      rightX,
      ry,
      rightW,
      smallMuted,
      4
    )

    // Bottom Quick Reference Box (Selected Scenario Summary)
    y = cardBottom + 44f
    val bottomRect = RectF(margin, y, widthPx - margin, heightPx - 92f)
    canvas.drawRoundRect(bottomRect, 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg })
    var by = y + 44f
    val scTitle = guide?.title ?: "Calm Family Readiness Reminders"
    canvas.drawText("QUICK REMINDER: $scTitle".uppercase().take(54), margin + 26f, by, headingPaint)
    by += 38f
    val actions = guide?.protectiveActions?.take(4) ?: listOf(
      "Stay calm, speak clearly, and keep hands visible.",
      "Verify official ID and judicial warrants before granting home entry.",
      "Keep emergency hotlines and family attorney numbers saved offline.",
      "Review these scripts periodically with teens and adult household members."
    )
    actions.forEachIndexed { idx, act ->
      drawWrappedText(canvas, "${idx + 1}. $act", margin + 26f, by, widthPx - margin * 2 - 52f, bodyPaint, 2)
      by += 68f
    }
    by += 14f
    drawWrappedText(canvas, NationalSafetyAndRightsCatalog.EDUCATIONAL_DISCLAIMER, margin + 26f, by, widthPx - margin * 2 - 52f, smallMuted, 3)
  }

  private fun drawRightsScenarioSheetBody(
    canvas: Canvas,
    guide: CivicRightsScenarioGuide?,
    personalLegalContactName: String,
    personalLegalContactPhone: String,
    widthPx: Int,
    heightPx: Int,
    margin: Float,
    startY: Float,
    accent: Int,
    softBg: Int,
    ink: Int,
    muted: Int
  ) {
    val g = guide ?: NationalSafetyAndRightsCatalog.rightsGuidesForCountry("US").first()
    var y = startY
    val fullW = widthPx - margin * 2
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accent
      textSize = 26f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ink
      textSize = 21f
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = muted
      textSize = 19f
    }
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBg }

    // Summary box
    val sumRect = RectF(margin, y, widthPx - margin, y + 118f)
    canvas.drawRoundRect(sumRect, 16f, 16f, cardFill)
    drawWrappedText(canvas, g.summary, margin + 22f, y + 36f, fullW - 44f, bodyPaint, 3)
    y += 142f

    // 1. Calm Spoken Scripts
    canvas.drawText("1. WHAT TO SAY CALMLY (VERBATIM SCRIPTS)", margin, y + 22f, sectionPaint)
    y += 38f
    g.calmSpokenScripts.take(4).forEach { script ->
      val rect = RectF(margin, y, widthPx - margin, y + 84f)
      canvas.drawRoundRect(rect, 14f, 14f, cardFill)
      drawWrappedText(canvas, script, margin + 20f, y + 32f, fullW - 40f, quotePaint, 2)
      y += 96f
    }

    y += 10f
    // 2. Two Columns: DO vs AVOID
    val colGap = 20f
    val colW = (fullW - colGap) / 2f
    val colTop = y
    val colH = 380f
    val leftRect = RectF(margin, colTop, margin + colW, colTop + colH)
    val rightRect = RectF(margin + colW + colGap, colTop, widthPx - margin, colTop + colH)
    canvas.drawRoundRect(leftRect, 16f, 16f, cardFill)
    canvas.drawRoundRect(rightRect, 16f, 16f, cardFill)

    var ly = colTop + 36f
    canvas.drawText("2. PROTECTIVE ACTIONS (DO)", margin + 18f, ly, sectionPaint)
    ly += 34f
    g.protectiveActions.take(4).forEach { act ->
      drawWrappedText(canvas, "• $act", margin + 18f, ly, colW - 32f, bodyPaint, 3)
      ly += 76f
    }

    var ry = colTop + 36f
    val warnPaint = Paint(sectionPaint).apply { color = Color.parseColor("#B91C1C") }
    canvas.drawText("3. SAFETY BOUNDARIES (AVOID)", margin + colW + colGap + 18f, ry, warnPaint)
    ry += 34f
    g.avoidActions.take(3).forEach { avoid ->
      drawWrappedText(canvas, "✕ $avoid", margin + colW + colGap + 18f, ry, colW - 32f, bodyPaint, 3)
      ry += 92f
    }

    y = colTop + colH + 22f
    // 4. Documentation Checklist & Legal Aid
    val docRect = RectF(margin, y, widthPx - margin, (heightPx - 90f).coerceAtLeast(y + 180f))
    canvas.drawRoundRect(docRect, 16f, 16f, cardFill)
    var dy = y + 36f
    canvas.drawText("4. DOCUMENT & LEGAL AID", margin + 20f, dy, sectionPaint)
    dy += 34f
    g.documentationChecklist.take(4).forEach { item ->
      canvas.drawText("☐  ${item.take(78)}", margin + 20f, dy, bodyPaint)
      dy += 32f
    }
    dy += 8f
    drawWrappedText(canvas, "Legal Aid: ${g.legalAidResource}", margin + 20f, dy, fullW - 40f, mutedPaint, 2)
    if (personalLegalContactName.isNotBlank() || personalLegalContactPhone.isNotBlank() || g.personalAttorneyNote.isNotBlank()) {
      dy += 52f
      val personal = listOf(personalLegalContactName, personalLegalContactPhone, g.personalAttorneyNote)
        .filter { it.isNotBlank() }
        .joinToString(" • ")
      drawWrappedText(canvas, "Household Legal Note: $personal", margin + 20f, dy, fullW - 40f, mutedPaint, 2)
    }
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxWidth: Float,
    paint: Paint,
    maxLines: Int
  ) {
    val words = text.trim().split(Regex("\\s+"))
    if (words.isEmpty()) return
    var line = ""
    var lineCount = 0
    var y = startY
    for (word in words) {
      val test = if (line.isEmpty()) word else "$line $word"
      if (paint.measureText(test) <= maxWidth) {
        line = test
      } else {
        canvas.drawText(line, x, y, paint)
        lineCount++
        if (lineCount >= maxLines) return
        y += paint.textSize + 6f
        line = word
      }
    }
    if (line.isNotBlank() && lineCount < maxLines) {
      canvas.drawText(line, x, y, paint)
    }
  }

  fun exportPosterPdfAndShare(
    context: Context,
    bitmap: Bitmap,
    fileStem: String
  ): Result<File> = runCatching {
    val outDir = File(context.cacheDir, "emergency_prints")
    if (!outDir.exists()) outDir.mkdirs()
    val safeStem = fileStem.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
    val pdfFile = File(outDir, "${safeStem}.pdf")

    val pdf = PdfDocument()
    try {
      if (bitmap.isRecycled) error("Poster preview is no longer available. Please regenerate.")
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = pdf.startPage(pageInfo)
      page.canvas.drawBitmap(
        bitmap,
        Rect(0, 0, bitmap.width, bitmap.height),
        RectF(0f, 0f, 595f, 842f),
        Paint(Paint.FILTER_BITMAP_FLAG)
      )
      pdf.finishPage(page)
      FileOutputStream(pdfFile).use { fos -> pdf.writeTo(fos) }
    } finally {
      pdf.close()
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = android.content.ClipData.newUri(context.contentResolver, "FamilyOS Emergency Poster", uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share or Save Emergency Poster PDF").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
    pdfFile
  }

  fun printPosterWithAndroidPrintManager(
    context: Context,
    bitmap: Bitmap,
    jobName: String
  ): Result<Unit> = runCatching {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
      ?: error("Print service unavailable on this device.")
    val adapter = object : PrintDocumentAdapter() {
      private var pdfDoc: PrintedPdfDocument? = null
      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
      ) {
        pdfDoc = PrintedPdfDocument(context, newAttributes)
        if (cancellationSignal?.isCanceled == true) {
          callback.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder("${jobName.take(36)}.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(1)
          .build()
        callback.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
      ) {
        val doc = pdfDoc ?: return callback.onWriteFailed("No print document")
        if (bitmap.isRecycled) {
          doc.close()
          pdfDoc = null
          return callback.onWriteFailed("Poster preview bitmap was recycled")
        }
        val page = doc.startPage(0)
        val bounds = RectF(0f, 0f, page.info.pageWidth.toFloat(), page.info.pageHeight.toFloat())
        page.canvas.drawBitmap(
          bitmap,
          Rect(0, 0, bitmap.width, bitmap.height),
          bounds,
          Paint(Paint.FILTER_BITMAP_FLAG)
        )
        doc.finishPage(page)
        try {
          FileOutputStream(destination.fileDescriptor).use { fos -> doc.writeTo(fos) }
          callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback.onWriteFailed(e.message)
        } finally {
          doc.close()
          pdfDoc = null
        }
      }
    }
    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
  }
}

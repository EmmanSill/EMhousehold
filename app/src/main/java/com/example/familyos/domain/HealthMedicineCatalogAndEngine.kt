package com.example.familyos.domain

import com.example.familyos.model.CabinetExpiryStatus
import com.example.familyos.model.CommonAilmentGuide
import com.example.familyos.model.ComplaintStatus
import com.example.familyos.model.DoseLogStatus
import com.example.familyos.model.HealthMedicineSnapshot
import com.example.familyos.model.HealthMedicineSummary
import com.example.familyos.model.MedicationDoseLog
import com.example.familyos.model.MedicationFrequency
import com.example.familyos.model.MedicineCabinetCategory
import com.example.familyos.model.MedicineCabinetItem

/**
 * Curated offline reference library for everyday household health problems,
 * starter family medicine cabinet items, live cabinet stock & allergy matching,
 * and daily adherence summary computation.
 */
object HealthMedicineCatalogAndEngine {

  fun createStarterSnapshot(): HealthMedicineSnapshot {
    return HealthMedicineSnapshot(
      schedules = emptyList(),
      doseLogs = emptyList(),
      complaints = emptyList(),
      cabinetItems = starterCabinetItems(),
      updatedAtMillis = System.currentTimeMillis()
    )
  }

  fun starterCabinetItems(): List<MedicineCabinetItem> = listOf(
    MedicineCabinetItem(
      id = "cab_acetaminophen",
      name = "Acetaminophen (Paracetamol) 500mg",
      activeIngredientOrHerb = "Acetaminophen / Paracetamol",
      category = MedicineCabinetCategory.PAIN_FEVER,
      isAlternativeRemedy = false,
      quantityOnHand = 24,
      unitLabel = "tablets",
      lowStockThreshold = 6,
      storageLocation = "Main Medicine Cabinet",
      ageAndSafetyNotes = "Follow label max daily dose; avoid combining with other acetaminophen products."
    ),
    MedicineCabinetItem(
      id = "cab_ibuprofen",
      name = "Ibuprofen 200mg",
      activeIngredientOrHerb = "Ibuprofen (NSAID)",
      category = MedicineCabinetCategory.PAIN_FEVER,
      isAlternativeRemedy = false,
      quantityOnHand = 20,
      unitLabel = "tablets",
      lowStockThreshold = 6,
      storageLocation = "Main Medicine Cabinet",
      ageAndSafetyNotes = "Take with food or water; avoid if sensitive to NSAIDs."
    ),
    MedicineCabinetItem(
      id = "cab_saline_spray",
      name = "Saline Nasal Spray",
      activeIngredientOrHerb = "Isotonic Saline",
      category = MedicineCabinetCategory.COLD_ALLERGY,
      isAlternativeRemedy = true,
      quantityOnHand = 2,
      unitLabel = "bottles",
      lowStockThreshold = 1,
      storageLocation = "Bathroom Shelf",
      ageAndSafetyNotes = "Drug-free gentle sinus relief safe for daily moisture."
    ),
    MedicineCabinetItem(
      id = "cab_antihistamine",
      name = "Cetirizine 10mg (Non-Drowsy Allergy)",
      activeIngredientOrHerb = "Cetirizine",
      category = MedicineCabinetCategory.COLD_ALLERGY,
      isAlternativeRemedy = false,
      quantityOnHand = 14,
      unitLabel = "tablets",
      lowStockThreshold = 4,
      storageLocation = "Main Medicine Cabinet",
      ageAndSafetyNotes = "Once daily for seasonal sneezing/itchy eyes; verify pediatric dosing with pharmacist."
    ),
    MedicineCabinetItem(
      id = "cab_ors",
      name = "Oral Rehydration Electrolyte Packets",
      activeIngredientOrHerb = "Sodium, Potassium, Glucose Electrolytes",
      category = MedicineCabinetCategory.DIGESTIVE,
      isAlternativeRemedy = false,
      quantityOnHand = 8,
      unitLabel = "packets",
      lowStockThreshold = 3,
      storageLocation = "Kitchen Pantry",
      ageAndSafetyNotes = "Dissolve in clean water for fever, upset stomach, or heat recovery."
    ),
    MedicineCabinetItem(
      id = "cab_ginger_tea",
      name = "Organic Ginger & Peppermint Herbal Tea",
      activeIngredientOrHerb = "Ginger Root & Peppermint Leaf",
      category = MedicineCabinetCategory.HERBAL_ALTERNATIVE,
      isAlternativeRemedy = true,
      quantityOnHand = 16,
      unitLabel = "tea bags",
      lowStockThreshold = 5,
      storageLocation = "Kitchen Tea Shelf",
      ageAndSafetyNotes = "Soothing warm infusion for mild nausea, bloating, or chills."
    ),
    MedicineCabinetItem(
      id = "cab_raw_honey",
      name = "Raw Honey & Lemon Throat Soother",
      activeIngredientOrHerb = "Honey",
      category = MedicineCabinetCategory.HERBAL_ALTERNATIVE,
      isAlternativeRemedy = true,
      quantityOnHand = 1,
      unitLabel = "jar",
      lowStockThreshold = 1,
      storageLocation = "Kitchen Pantry",
      ageAndSafetyNotes = "NEVER give honey to infants under 12 months old."
    ),
    MedicineCabinetItem(
      id = "cab_vitamin_d",
      name = "Vitamin D3 1000 IU Daily Supplement",
      activeIngredientOrHerb = "Cholecalciferol (Vitamin D3)",
      category = MedicineCabinetCategory.VITAMINS_SUPPLEMENTS,
      isAlternativeRemedy = false,
      quantityOnHand = 45,
      unitLabel = "softgels",
      lowStockThreshold = 10,
      storageLocation = "Kitchen Counter Organizer",
      ageAndSafetyNotes = "Best absorbed with a meal containing healthy fats."
    ),
    MedicineCabinetItem(
      id = "cab_thermometer",
      name = "Digital Thermometer & First-Aid Antiseptic Kit",
      activeIngredientOrHerb = "Antiseptic Wipes, Bandages, Gauze",
      category = MedicineCabinetCategory.FIRST_AID_TOPICAL,
      isAlternativeRemedy = false,
      quantityOnHand = 1,
      unitLabel = "kit",
      lowStockThreshold = 1,
      storageLocation = "Hallway First-Aid Bin",
      ageAndSafetyNotes = "Clean thermometer probe with alcohol pad after each use."
    )
  )

  val commonAilmentGuides: List<CommonAilmentGuide> = listOf(
    CommonAilmentGuide(
      id = "ail_headache",
      title = "Tension Headache & Mild Migraine",
      category = "Head & Pain",
      keywords = listOf("headache", "migraine", "head", "temple", "tension", "acetaminophen", "ibuprofen", "peppermint", "magnesium", "electrolyte"),
      otcOptions = listOf(
        "Acetaminophen (Paracetamol) or Ibuprofen per package dosing",
        "Electrolyte hydration drink if dehydration triggered the headache"
      ),
      alternativeRemedies = listOf(
        "Cool compress on forehead or warm compress on back of neck",
        "Diluted peppermint oil on temples (keep away from eyes)",
        "Ginger or chamomile herbal tea in a dim, quiet room"
      ),
      homeComfortCare = listOf(
        "Drink 1–2 glasses of water slowly and step away from bright screens",
        "Rest eyes for 20 minutes and gently stretch neck/shoulders"
      ),
      redFlagWarnings = listOf(
        "Sudden 'thunderclap' worst headache of life, stiff neck, high fever, vision loss, confusion, or headache after head injury — seek urgent emergency care."
      )
    ),
    CommonAilmentGuide(
      id = "ail_cold_congestion",
      title = "Common Cold & Sinus Congestion",
      category = "Respiratory",
      keywords = listOf("cold", "congestion", "stuffy", "runny nose", "sinus", "saline", "steam", "zinc", "honey", "eucalyptus"),
      otcOptions = listOf(
        "Saline nasal spray or sinus rinse (using distilled or boiled-and-cooled water only)",
        "Acetaminophen or Ibuprofen for body aches; pharmacist-guided decongestant for adults"
      ),
      alternativeRemedies = listOf(
        "Warm steam inhalation or hot shower to loosen mucus",
        "Warm broth, ginger-lemon tea, and elevated pillow while sleeping",
        "Cool-mist bedside humidifier cleaned daily"
      ),
      homeComfortCare = listOf(
        "Prioritize extra sleep and steady warm fluids throughout the day",
        "Wash hands often and replace toothbrush after recovering"
      ),
      redFlagWarnings = listOf(
        "Trouble breathing, chest pain, persistent high fever, severe ear pain, or symptoms worsening past 10 days."
      )
    ),
    CommonAilmentGuide(
      id = "ail_sore_throat",
      title = "Sore Throat & Scratchy Voice",
      category = "Throat & Voice",
      keywords = listOf("sore throat", "throat", "swallow", "hoarse", "honey", "salt", "lozenge", "chamomile", "acetaminophen", "ibuprofen"),
      otcOptions = listOf(
        "Throat lozenges (for older children/adults only — choking hazard for toddlers)",
        "Acetaminophen or Ibuprofen to ease swallowing discomfort"
      ),
      alternativeRemedies = listOf(
        "Warm saltwater gargle (1/2 tsp salt in 8 oz warm water, spit out)",
        "Warm herbal tea with a spoon of raw honey (ages 1+ ONLY — never under 12 months)",
        "Slippery elm, chamomile, or marshmallow root soothing tea"
      ),
      homeComfortCare = listOf(
        "Rest voice, sip warm liquids, and keep room air humidified"
      ),
      redFlagWarnings = listOf(
        "Difficulty breathing or swallowing saliva, muffled voice, rash with high fever, or white patches — see a doctor promptly (strep check)."
      )
    ),
    CommonAilmentGuide(
      id = "ail_cough",
      title = "Mild Dry or Chest Cough",
      category = "Respiratory",
      keywords = listOf("cough", "phlegm", "chest", "honey", "saline", "steam", "tea", "ginger", "thyme"),
      otcOptions = listOf(
        "Pharmacist-recommended cough suppressant or expectorant (adults; avoid OTC cough syrups in young children unless doctor-directed)",
        "Saline nasal drops/spray to reduce post-nasal drip"
      ),
      alternativeRemedies = listOf(
        "1 teaspoon honey before bedtime (strictly for ages 1 year and older)",
        "Warm thyme, ginger, or lemon herbal infusion",
        "Steam shower and propped-up upper body during rest"
      ),
      homeComfortCare = listOf(
        "Avoid smoke, strong fragrances, and dry cold drafts; hydrate steadily"
      ),
      redFlagWarnings = listOf(
        "Wheezing, fast or labored breathing, bluish lips, coughing blood, barking cough in a young child, or cough lasting over 3 weeks."
      )
    ),
    CommonAilmentGuide(
      id = "ail_stomach_upset",
      title = "Stomach Upset, Mild Nausea & Indigestion",
      category = "Digestive",
      keywords = listOf("stomach", "nausea", "indigestion", "reflux", "diarrhea", "bloat", "ginger", "peppermint", "electrolyte", "ors", "antacid"),
      otcOptions = listOf(
        "Oral Rehydration Solution (electrolyte packets) in small, frequent sips",
        "Antacid for heartburn/acid reflux as directed by pharmacist"
      ),
      alternativeRemedies = listOf(
        "Fresh ginger tea or mild peppermint tea sipped warm",
        "Warm heating pad on abdomen and gentle bland foods (bananas, rice, toast, applesauce)",
        "Chamomile tea and staying upright 2–3 hours after meals for reflux"
      ),
      homeComfortCare = listOf(
        "Pause heavy, greasy, spicy, or dairy foods until stomach settles; focus on small frequent sips"
      ),
      redFlagWarnings = listOf(
        "Severe sharp abdominal pain (especially lower right), inability to keep fluids down >24h, signs of dehydration, high fever, or blood in vomit/stool."
      )
    ),
    CommonAilmentGuide(
      id = "ail_fever",
      title = "Mild Fever & Chills",
      category = "General",
      keywords = listOf("fever", "chills", "temperature", "hot", "acetaminophen", "ibuprofen", "thermometer", "electrolyte"),
      otcOptions = listOf(
        "Acetaminophen (Paracetamol) or Ibuprofen (weight-based dosing for children — verify with pediatrician/pharmacist; never give aspirin to children/teens)",
        "Oral Rehydration Solution or clear broths"
      ),
      alternativeRemedies = listOf(
        "Lukewarm damp washcloth on forehead/wrists (avoid ice baths or alcohol rubs)",
        "Light breathable cotton clothing and single thin sheet"
      ),
      homeComfortCare = listOf(
        "Track temperature and dose times clearly in the Health Log; prioritize rest and hydration"
      ),
      redFlagWarnings = listOf(
        "ANY fever in an infant under 3 months (≥100.4°F / 38°C), fever ≥104°F (40°C), stiff neck, rash, seizure, extreme lethargy, or fever lasting >3 days."
      )
    ),
    CommonAilmentGuide(
      id = "ail_allergies",
      title = "Seasonal Allergies & Sneezing",
      category = "Cold & Allergy",
      keywords = listOf("allergy", "allergies", "pollen", "sneeze", "itchy eyes", "cetirizine", "antihistamine", "saline"),
      otcOptions = listOf(
        "Non-drowsy oral antihistamine (e.g., Cetirizine or Loratadine) per label",
        "Saline nasal rinse to wash pollen from nasal passages"
      ),
      alternativeRemedies = listOf(
        "Cool damp cloth over closed eyes to calm itchiness",
        "Shower and change clothes after coming indoors on high-pollen days",
        "HEPA bedroom air filter and keeping windows shut during morning pollen peaks"
      ),
      homeComfortCare = listOf(
        "Wash pillowcases weekly in hot water and track seasonal triggers in your complaint log"
      ),
      redFlagWarnings = listOf(
        "Swelling of lips/tongue/throat, hives spreading rapidly, dizziness, or trouble breathing (anaphylaxis) — call emergency services immediately."
      )
    ),
    CommonAilmentGuide(
      id = "ail_muscle_ache",
      title = "Minor Muscle Strain, Back or Joint Soreness",
      category = "Muscles & Joints",
      keywords = listOf("muscle", "back", "sore", "ache", "strain", "sprain", "ibuprofen", "acetaminophen", "epsom", "heat", "ice"),
      otcOptions = listOf(
        "Ibuprofen or topical menthol/arnica gel per label directions",
        "Acetaminophen if NSAIDs are not tolerated"
      ),
      alternativeRemedies = listOf(
        "Ice pack wrapped in cloth for 15 min during first 24–48h of swelling; gentle warmth afterward for stiffness",
        "Warm Epsom salt bath and light stretching once sharp pain subsides",
        "Turmeric-ginger warm drink for gentle soothing comfort"
      ),
      homeComfortCare = listOf(
        "Rest the strained area, elevate if swollen, and resume movement gradually"
      ),
      redFlagWarnings = listOf(
        "Inability to bear weight, visible joint deformity, numbness/tingling, or pain radiating down the leg/arm."
      )
    ),
    CommonAilmentGuide(
      id = "ail_sleep_stress",
      title = "Occasional Sleeplessness & Evening Tension",
      category = "Sleep & Calm",
      keywords = listOf("sleep", "insomnia", "restless", "stress", "tired", "chamomile", "magnesium", "lavender", "tea"),
      otcOptions = listOf(
        "Discuss low-dose Magnesium Glycinate or short-term sleep options with a doctor/pharmacist before starting"
      ),
      alternativeRemedies = listOf(
        "Warm chamomile or lemon balm herbal tea 45 minutes before bed",
        "4-7-8 slow breathing, warm shower, and dim lighting 1 hour before sleep",
        "Subtle lavender pillow mist or calm reading routine"
      ),
      homeComfortCare = listOf(
        "Avoid caffeine after early afternoon, keep bedroom cool/dark, and put phones away 45 minutes prior"
      ),
      redFlagWarnings = listOf(
        "Chronic insomnia lasting weeks, loud gasping/snoring (possible sleep apnea), or severe daytime exhaustion."
      )
    ),
    CommonAilmentGuide(
      id = "ail_minor_cuts",
      title = "Minor Cuts, Scrapes & Mild Skin Irritation",
      category = "First Aid & Skin",
      keywords = listOf("cut", "scrape", "burn", "skin", "rash", "itch", "bandage", "antiseptic", "aloe", "oatmeal", "thermometer"),
      otcOptions = listOf(
        "Gentle saline/clean water rinse, plain petroleum jelly or OTC antiseptic ointment, and sterile bandage",
        "Colloidal oatmeal or fragrance-free moisturizer for mild dry itch"
      ),
      alternativeRemedies = listOf(
        "Pure aloe vera gel for mild sunburn or minor skin cooling",
        "Cool running water (10–15 min) for minor kitchen heat burns (never apply ice or butter)"
      ),
      homeComfortCare = listOf(
        "Wash hands before dressing wounds and change bandages daily or when wet"
      ),
      redFlagWarnings = listOf(
        "Deep/gaping wound, bleeding that won't stop after 10 min pressure, spreading redness/pus/warmth, animal bite, or burns larger than a palm."
      )
    )
  )

  /**
   * Matches a [CommonAilmentGuide] against the household's live [MedicineCabinetItem] inventory.
   */
  fun findMatchingCabinetItems(
    guide: CommonAilmentGuide,
    cabinetItems: List<MedicineCabinetItem>
  ): List<MedicineCabinetItem> {
    if (cabinetItems.isEmpty()) return emptyList()
    val guideTokens = (guide.keywords + guide.otcOptions + guide.alternativeRemedies)
      .joinToString(" ")
      .lowercase()
    return cabinetItems.filter { item ->
      val itemText = "${item.name} ${item.activeIngredientOrHerb}".lowercase()
      guide.keywords.any { kw -> kw.length >= 3 && itemText.contains(kw.lowercase()) } ||
        item.activeIngredientOrHerb
          .split(",", "/", " ")
          .map { it.trim().lowercase() }
          .filter { it.length >= 4 }
          .any { token -> guideTokens.contains(token) }
    }
  }

  /**
   * Checks whether a cabinet item name/ingredient potentially overlaps any recorded allergy keywords.
   */
  fun findAllergyOverlap(
    itemNameAndIngredient: String,
    recordedAllergies: List<String>
  ): String? {
    val cleanText = itemNameAndIngredient.lowercase()
    return recordedAllergies
      .map { it.trim() }
      .filter { it.length >= 3 }
      .firstOrNull { allergy -> cleanText.contains(allergy.lowercase()) }
  }

  fun computeSummary(
    snapshot: HealthMedicineSnapshot,
    selectedMemberId: String? = null
  ): HealthMedicineSummary {
    val todayKey = MedicationDoseLog.todayDateKey()
    val activeSchedules = snapshot.schedules.filter { sched ->
      sched.active &&
        sched.frequency != MedicationFrequency.AS_NEEDED &&
        (selectedMemberId.isNullOrBlank() || sched.memberId == selectedMemberId)
    }
    val totalSlotsToday = activeSchedules.sumOf { it.reminderTimes.size.coerceAtLeast(1) }
    val doneLogsToday = snapshot.doseLogs.count { log ->
      log.dateKey == todayKey &&
        log.status == DoseLogStatus.TAKEN &&
        (selectedMemberId.isNullOrBlank() || log.memberId == selectedMemberId)
    }
    val activeComplaints = snapshot.complaints.count { c ->
      c.status != ComplaintStatus.RESOLVED &&
        (selectedMemberId.isNullOrBlank() || c.memberId == selectedMemberId)
    }
    val lowOrOut = snapshot.cabinetItems.count { it.isOutOfStock || it.isLowStock }
    val expCount = snapshot.cabinetItems.count {
      val st = it.expiryStatus()
      st == CabinetExpiryStatus.EXPIRED || st == CabinetExpiryStatus.EXPIRING_SOON
    }
    return HealthMedicineSummary(
      totalSchedulesToday = totalSlotsToday,
      completedDosesToday = doneLogsToday.coerceAtMost(totalSlotsToday),
      activeComplaintsCount = activeComplaints,
      cabinetTotalCount = snapshot.cabinetItems.size,
      lowOrOutOfStockCount = lowOrOut,
      expiredOrSoonCount = expCount
    )
  }
}

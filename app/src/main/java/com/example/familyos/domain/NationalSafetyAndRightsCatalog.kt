package com.example.familyos.domain

import com.example.familyos.model.CivicRightsScenarioGuide
import com.example.familyos.model.CivicRightsScenarioType
import com.example.familyos.model.EmergencyHotlineCategory
import com.example.familyos.model.NationalEmergencyContact

data class NationalCountryPreset(
  val code: String,
  val name: String,
  val primaryEmergencyNumber: String,
  val legalFrameworkBadge: String,
  val legalAidDirectoryNote: String
)

/**
 * Offline-ready global directory of National Emergency Hotlines and calm, empowering
 * Know-Your-Rights civic protection playbooks covering 11 countries/regions plus custom nations.
 *
 * Educational civic preparedness reference — not formal legal counsel.
 */
object NationalSafetyAndRightsCatalog {

  const val EDUCATIONAL_DISCLAIMER =
    "Educational civic reference only — not formal legal advice. Laws vary by state, province, or municipality. Consult a licensed attorney or national legal aid office for specific legal matters."

  val presets: List<NationalCountryPreset> = listOf(
    NationalCountryPreset(
      code = "US",
      name = "United States",
      primaryEmergencyNumber = "911",
      legalFrameworkBadge = "U.S. Constitution (4th, 5th, 6th Amendments)",
      legalAidDirectoryNote = "Call 211 or visit LawHelp.org / Legal Services Corporation for free local legal aid."
    ),
    NationalCountryPreset(
      code = "GB",
      name = "United Kingdom",
      primaryEmergencyNumber = "999",
      legalFrameworkBadge = "PACE 1984 & Human Rights Act 1998",
      legalAidDirectoryNote = "Duty Solicitor scheme is free at any police station; Citizens Advice: 0800 144 8848."
    ),
    NationalCountryPreset(
      code = "CA",
      name = "Canada",
      primaryEmergencyNumber = "911",
      legalFrameworkBadge = "Canadian Charter of Rights and Freedoms (ss. 7–10)",
      legalAidDirectoryNote = "Dial 211 or contact your provincial Legal Aid & 24/7 Duty Counsel."
    ),
    NationalCountryPreset(
      code = "NG",
      name = "Nigeria",
      primaryEmergencyNumber = "112",
      legalFrameworkBadge = "1999 Constitution (Ch. IV) & ACJA 2015",
      legalAidDirectoryNote = "Legal Aid Council of Nigeria & National Human Rights Commission (NHRC) toll-free helpdesks."
    ),
    NationalCountryPreset(
      code = "GH",
      name = "Ghana",
      primaryEmergencyNumber = "112",
      legalFrameworkBadge = "1992 Constitution of Ghana (Ch. 5 Fundamental Rights)",
      legalAidDirectoryNote = "Legal Aid Commission Ghana & CHRAJ (Commission on Human Rights and Administrative Justice)."
    ),
    NationalCountryPreset(
      code = "SL",
      name = "Sierra Leone",
      primaryEmergencyNumber = "117",
      legalFrameworkBadge = "1991 Constitution of Sierra Leone (Ch. III) & CPA 2024",
      legalAidDirectoryNote = "Legal Aid Board Sierra Leone & Human Rights Commission of Sierra Leone (HRCSL)."
    ),
    NationalCountryPreset(
      code = "KE",
      name = "Kenya",
      primaryEmergencyNumber = "999",
      legalFrameworkBadge = "Constitution of Kenya 2010 (Bill of Rights, Art. 49–50)",
      legalAidDirectoryNote = "National Legal Aid Service (NLAS), IPOA (Police Oversight), and Kituo Cha Sheria."
    ),
    NationalCountryPreset(
      code = "ZA",
      name = "South Africa",
      primaryEmergencyNumber = "10111",
      legalFrameworkBadge = "Constitution of South Africa (Bill of Rights, s. 35)",
      legalAidDirectoryNote = "Legal Aid South Africa toll-free advice line: 0800 110 110."
    ),
    NationalCountryPreset(
      code = "EU",
      name = "European Union (112)",
      primaryEmergencyNumber = "112",
      legalFrameworkBadge = "EU Charter of Fundamental Rights & ECHR",
      legalAidDirectoryNote = "Dial 116 006 for EU Victims of Crime Support or your national Legal Aid / Ombudsman."
    ),
    NationalCountryPreset(
      code = "AU",
      name = "Australia",
      primaryEmergencyNumber = "000",
      legalFrameworkBadge = "Australian Federal & State Law + Common Law Protections",
      legalAidDirectoryNote = "Contact your state Legal Aid office or Community Legal Centres Australia."
    ),
    NationalCountryPreset(
      code = "IN",
      name = "India",
      primaryEmergencyNumber = "112",
      legalFrameworkBadge = "Constitution of India (Articles 20, 21, 22) & BNSS",
      legalAidDirectoryNote = "NALSA National Free Legal Aid Helpline: 15100."
    )
  )

  fun findPreset(countryCode: String): NationalCountryPreset {
    return presets.firstOrNull { it.code.equals(countryCode, ignoreCase = true) } ?: presets.first()
  }

  fun contactsForCountry(countryCode: String): List<NationalEmergencyContact> {
    val code = countryCode.uppercase()
    return when (code) {
      "US" -> listOf(
        NationalEmergencyContact("nat_us_911", "US", "Police / Fire / Ambulance", "911", EmergencyHotlineCategory.POLICE_EMERGENCY, "Immediate life-threatening emergencies anywhere in the U.S.", "24/7 Emergency", true),
        NationalEmergencyContact("nat_us_988", "US", "Suicide & Crisis Lifeline", "988", EmergencyHotlineCategory.MENTAL_CRISIS, "Free confidential mental health & emotional crisis support (call or text)", "24/7 Free", true),
        NationalEmergencyContact("nat_us_poison", "US", "Poison Control Center", "18002221222", EmergencyHotlineCategory.POISON_ROADSIDE, "Immediate guidance for accidental ingestion, chemical or medication exposure", "24/7 Free", true),
        NationalEmergencyContact("nat_us_dv", "US", "Domestic Violence Hotline", "18007997233", EmergencyHotlineCategory.FAMILY_PROTECTION, "Confidential safety planning, crisis support, and local shelter referrals", "24/7 Confidential", false),
        NationalEmergencyContact("nat_us_child", "US", "Childhelp National Hotline", "18004224453", EmergencyHotlineCategory.FAMILY_PROTECTION, "Child safety crisis intervention and family protection guidance", "24/7 Confidential", false),
        NationalEmergencyContact("nat_us_211", "US", "211 Community & Legal Aid", "211", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Connects to local housing, utility, disaster relief & free legal aid", "24/7 Info", true)
      )
      "GB" -> listOf(
        NationalEmergencyContact("nat_gb_999", "GB", "Police / Fire / Ambulance", "999", EmergencyHotlineCategory.POLICE_EMERGENCY, "Life-threatening emergency or crime in progress (also 112)", "24/7 Emergency", true),
        NationalEmergencyContact("nat_gb_111", "GB", "NHS Urgent Medical Help", "111", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Urgent non-life-threatening medical advice and triage", "24/7 NHS", true),
        NationalEmergencyContact("nat_gb_101", "GB", "Police Non-Emergency", "101", EmergencyHotlineCategory.POLICE_EMERGENCY, "Report non-urgent crimes or contact local policing", "24/7", false),
        NationalEmergencyContact("nat_gb_sam", "GB", "Samaritans Crisis Line", "116123", EmergencyHotlineCategory.MENTAL_CRISIS, "Free confidential emotional support across the UK", "24/7 Free", true),
        NationalEmergencyContact("nat_gb_dv", "GB", "National Domestic Abuse", "08082000247", EmergencyHotlineCategory.FAMILY_PROTECTION, "Refuge 24-hour National Domestic Abuse Helpline", "24/7 Free", false),
        NationalEmergencyContact("nat_gb_cab", "GB", "Citizens Advice & Rights", "08001448848", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Free guidance on housing, workplace, consumer & legal rights", "Mon–Fri", true)
      )
      "CA" -> listOf(
        NationalEmergencyContact("nat_ca_911", "CA", "Police / Fire / Ambulance", "911", EmergencyHotlineCategory.POLICE_EMERGENCY, "Immediate emergency dispatch across Canada", "24/7 Emergency", true),
        NationalEmergencyContact("nat_ca_988", "CA", "Suicide Crisis Helpline", "988", EmergencyHotlineCategory.MENTAL_CRISIS, "Call or text 988 for immediate bilingual mental health support", "24/7 Free", true),
        NationalEmergencyContact("nat_ca_811", "CA", "811 Health Link Nurse", "811", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Free non-emergency nurse health advice in most provinces", "24/7 Health", true),
        NationalEmergencyContact("nat_ca_poison", "CA", "Poison Control Canada", "18447647669", EmergencyHotlineCategory.POISON_ROADSIDE, "National toll-free poison center connection", "24/7 Free", false),
        NationalEmergencyContact("nat_ca_kids", "CA", "Kids Help Phone", "18006686868", EmergencyHotlineCategory.FAMILY_PROTECTION, "Confidential youth & family counseling support", "24/7 Free", false),
        NationalEmergencyContact("nat_ca_211", "CA", "211 Community & Legal Aid", "211", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Local tenant, social, and legal aid services referral", "24/7", true)
      )
      "NG" -> listOf(
        NationalEmergencyContact("nat_ng_112", "NG", "National Emergency (NCC)", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "Toll-free national unified Police, Fire, and Ambulance dispatch", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_ng_767", "NG", "Rapid Emergency Response", "767", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Emergency rescue, ambulance & fire response (Lagos & partnered states)", "24/7 Emergency", true),
        NationalEmergencyContact("nat_ng_122", "NG", "FRSC Road Safety Rescue", "122", EmergencyHotlineCategory.POISON_ROADSIDE, "Federal Road Safety Corps highway accident and roadside rescue", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_ng_naptip", "NG", "NAPTIP Protection Helpline", "08002255627847", EmergencyHotlineCategory.FAMILY_PROTECTION, "Protection against abuse, trafficking, and family exploitation", "24/7", false),
        NationalEmergencyContact("nat_ng_ncdc", "NG", "NCDC Public Health Line", "6232", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Nigeria Centre for Disease Control health advisory hotline", "Toll-Free", false),
        NationalEmergencyContact("nat_ng_nhrc", "NG", "NHRC Human Rights Desk", "080064722255", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "National Human Rights Commission complaints & civic rights support", "Toll-Free", true)
      )
      "GH" -> listOf(
        NationalEmergencyContact("nat_gh_112", "GH", "National Unified Emergency", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "Unified Ghana Emergency dispatch for Police, Fire & Ambulance", "24/7 Emergency", true),
        NationalEmergencyContact("nat_gh_191", "GH", "Ghana Police Service", "191", EmergencyHotlineCategory.POLICE_EMERGENCY, "Direct Ghana Police emergency line (also 18555)", "24/7", true),
        NationalEmergencyContact("nat_gh_193", "GH", "National Ambulance Service", "193", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Emergency medical response and ambulance dispatch", "24/7", true),
        NationalEmergencyContact("nat_gh_192", "GH", "Ghana National Fire Service", "192", EmergencyHotlineCategory.FIRE_RESCUE, "Fire emergency and rescue dispatch", "24/7", true),
        NationalEmergencyContact("nat_gh_dv", "GH", "DOVVSU Family Protection", "0800111222", EmergencyHotlineCategory.FAMILY_PROTECTION, "Domestic Violence & Victim Support helpline", "Confidential", false),
        NationalEmergencyContact("nat_gh_chraj", "GH", "CHRAJ Rights Commission", "0800100150", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Civic rights protection and administrative justice assistance", "Business Hours", false)
      )
      "SL" -> listOf(
        NationalEmergencyContact("nat_sl_117", "SL", "Health & Medical Emergency", "117", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Sierra Leone national health & medical emergency hotline", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_sl_019", "SL", "Sierra Leone Police", "019", EmergencyHotlineCategory.POLICE_EMERGENCY, "Police emergency dispatch & public safety response", "24/7", true),
        NationalEmergencyContact("nat_sl_999", "SL", "Emergency Response Line", "999", EmergencyHotlineCategory.FIRE_RESCUE, "General national emergency and fire response line", "24/7", true),
        NationalEmergencyContact("nat_sl_116", "SL", "Child & Family Helpline", "116", EmergencyHotlineCategory.FAMILY_PROTECTION, "Free child protection, domestic safety & family support line", "Toll-Free", true),
        NationalEmergencyContact("nat_sl_800", "SL", "Rainbo / GBV Support", "116", EmergencyHotlineCategory.MENTAL_CRISIS, "Confidential survivor support & trauma guidance", "Confidential", false),
        NationalEmergencyContact("nat_sl_lab", "SL", "Legal Aid Board SL", "076600999", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Free legal representation and civic rights advice for citizens", "Legal Aid", false)
      )
      "KE" -> listOf(
        NationalEmergencyContact("nat_ke_999", "KE", "Police & National Emergency", "999", EmergencyHotlineCategory.POLICE_EMERGENCY, "Kenya Police emergency response (also 112 / 911)", "24/7 Emergency", true),
        NationalEmergencyContact("nat_ke_1199", "KE", "Red Cross Ambulance", "1199", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Kenya Red Cross emergency medical & disaster dispatch", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_ke_116", "KE", "Childline Kenya", "116", EmergencyHotlineCategory.FAMILY_PROTECTION, "Free 24/7 child safety, rescue & counseling helpline", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_ke_1195", "KE", "GBV National Helpline", "1195", EmergencyHotlineCategory.FAMILY_PROTECTION, "Gender-based violence support, shelter & referral", "24/7 Toll-Free", false),
        NationalEmergencyContact("nat_ke_1190", "KE", "Mental Health & Crisis", "1190", EmergencyHotlineCategory.MENTAL_CRISIS, "Befrienders / emergency emotional counseling", "24/7", false),
        NationalEmergencyContact("nat_ke_ipoa", "KE", "IPOA Police Oversight", "1559", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Independent Policing Oversight Authority complaints line", "Toll-Free", true)
      )
      "ZA" -> listOf(
        NationalEmergencyContact("nat_za_10111", "ZA", "SAPS Police Emergency", "10111", EmergencyHotlineCategory.POLICE_EMERGENCY, "South African Police Service immediate emergency response", "24/7 Emergency", true),
        NationalEmergencyContact("nat_za_10177", "ZA", "Ambulance & Fire Rescue", "10177", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "National medical emergency and fire department", "24/7 Emergency", true),
        NationalEmergencyContact("nat_za_112", "ZA", "Mobile Emergency (112)", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "Works from any South African mobile phone even without airtime", "24/7 Mobile", true),
        NationalEmergencyContact("nat_za_sadag", "ZA", "SADAG Suicide Crisis", "0800567567", EmergencyHotlineCategory.MENTAL_CRISIS, "South African Depression and Anxiety Group crisis helpline", "24/7 Toll-Free", false),
        NationalEmergencyContact("nat_za_gbv", "ZA", "GBV Command Centre", "0800428428", EmergencyHotlineCategory.FAMILY_PROTECTION, "24-hour gender-based violence protection & social workers", "24/7 Toll-Free", false),
        NationalEmergencyContact("nat_za_legal", "ZA", "Legal Aid South Africa", "0800110110", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Free national legal advice and rights representation", "Toll-Free", true)
      )
      "EU" -> listOf(
        NationalEmergencyContact("nat_eu_112", "EU", "Universal EU Emergency", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "Police, Ambulance & Fire across all 27 EU member states", "24/7 Free", true),
        NationalEmergencyContact("nat_eu_116117", "EU", "Non-Urgent Medical Duty", "116117", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "On-call doctor & medical advice in participating EU nations", "24/7", true),
        NationalEmergencyContact("nat_eu_116123", "EU", "Emotional Support Line", "116123", EmergencyHotlineCategory.MENTAL_CRISIS, "Harmonized European emotional & mental crisis helpline", "24/7 Free", true),
        NationalEmergencyContact("nat_eu_116111", "EU", "European Child Helpline", "116111", EmergencyHotlineCategory.FAMILY_PROTECTION, "Confidential support for children and teens across Europe", "24/7 Free", false),
        NationalEmergencyContact("nat_eu_116000", "EU", "Missing Children Hotline", "116000", EmergencyHotlineCategory.FAMILY_PROTECTION, "24/7 cross-border rapid response for missing children", "24/7 Free", false),
        NationalEmergencyContact("nat_eu_116006", "EU", "Victims of Crime Support", "116006", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "Free legal orientation & rights support for crime victims", "Free", true)
      )
      "AU" -> listOf(
        NationalEmergencyContact("nat_au_000", "AU", "Triple Zero Emergency", "000", EmergencyHotlineCategory.POLICE_EMERGENCY, "Police, Fire & Ambulance across Australia (mobile backup: 112)", "24/7 Emergency", true),
        NationalEmergencyContact("nat_au_131444", "AU", "Police Assistance Line", "131444", EmergencyHotlineCategory.POLICE_EMERGENCY, "Non-urgent police reporting & assistance nationwide", "24/7", false),
        NationalEmergencyContact("nat_au_131114", "AU", "Lifeline Crisis Support", "131114", EmergencyHotlineCategory.MENTAL_CRISIS, "24-hour crisis counseling and suicide prevention", "24/7", true),
        NationalEmergencyContact("nat_au_131126", "AU", "Poisons Information", "131126", EmergencyHotlineCategory.POISON_ROADSIDE, "Immediate poison and medication overdose guidance", "24/7", true),
        NationalEmergencyContact("nat_au_respect", "AU", "1800RESPECT Helpline", "1800737732", EmergencyHotlineCategory.FAMILY_PROTECTION, "National domestic, family & sexual violence counseling", "24/7 Free", false),
        NationalEmergencyContact("nat_au_health", "AU", "Healthdirect Nurse Line", "1800022222", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Free 24/7 registered nurse medical advice", "24/7 Free", true)
      )
      "IN" -> listOf(
        NationalEmergencyContact("nat_in_112", "IN", "National Emergency (ERSS)", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "All-in-one Police, Fire, Medical & Women safety dispatch", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_in_108", "IN", "Ambulance & Trauma", "108", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Emergency ambulance & medical transport (also 102)", "24/7 Toll-Free", true),
        NationalEmergencyContact("nat_in_101", "IN", "Fire & Rescue Service", "101", EmergencyHotlineCategory.FIRE_RESCUE, "Direct national fire emergency number", "24/7", true),
        NationalEmergencyContact("nat_in_1098", "IN", "Childline India", "1098", EmergencyHotlineCategory.FAMILY_PROTECTION, "Emergency rescue and protection for children in distress", "24/7 Toll-Free", false),
        NationalEmergencyContact("nat_in_181", "IN", "Women Safety Helpline", "181", EmergencyHotlineCategory.FAMILY_PROTECTION, "24-hour domestic violence & women protection assistance", "24/7 Toll-Free", false),
        NationalEmergencyContact("nat_in_15100", "IN", "NALSA Free Legal Aid", "15100", EmergencyHotlineCategory.LEGAL_CIVIC_AID, "National Legal Services Authority free legal advice helpline", "Toll-Free", true)
      )
      else -> listOf(
        NationalEmergencyContact("nat_int_112", code, "International GSM Emergency", "112", EmergencyHotlineCategory.POLICE_EMERGENCY, "Global mobile emergency standard supported on most networks", "24/7 Mobile", true),
        NationalEmergencyContact("nat_int_911", code, "Emergency Backup Line", "911", EmergencyHotlineCategory.MEDICAL_AMBULANCE, "Widely routed international emergency dispatch backup", "24/7", true)
      )
    }
  }

  fun rightsGuidesForCountry(countryCode: String, countryNameOverride: String = ""): List<CivicRightsScenarioGuide> {
    val preset = presets.firstOrNull { it.code.equals(countryCode, ignoreCase = true) }
    val code = countryCode.uppercase().ifBlank { "US" }
    val name = countryNameOverride.ifBlank { preset?.name ?: code }
    val framework = preset?.legalFrameworkBadge ?: "National Constitutional & Universal Human Rights Standards"
    val legalAid = preset?.legalAidDirectoryNote ?: "Contact your country's Legal Aid office, Bar Association, or Ombudsman."

    val countryTrafficNuance = when (code) {
      "US" -> "Under the U.S. 4th & 5th Amendments, drivers must show license, registration, and proof of insurance, but may politely decline consent to vehicle searches and remain silent beyond required ID."
      "GB" -> "Under the Road Traffic Act & PACE 1984, drivers must provide name, address, license, and insurance details, and officers must state legal grounds (e.g., reasonable suspicion) before searching a vehicle."
      "CA" -> "Under the Canadian Charter (ss. 8–10), drivers must provide license, registration, and insurance; you have the right to remain silent on investigative questions and to speak with duty counsel if detained."
      "NG" -> "Under the 1999 Constitution (Ch. IV) & ACJA 2015, show vehicle papers calmly, ask officers to identify themselves clearly, and you have the right to be informed of any alleged offense and contact a lawyer."
      "GH" -> "Under Ghana's 1992 Constitution (Art. 14 & 18), present valid driving documents calmly, request identification if in plain clothes, and do not sign statements without reading or consulting a lawyer."
      "SL" -> "Under the 1991 Constitution (Ch. III), present required vehicle documents respectfully, ask clearly for the basis of any stop, and you have the right to legal representation if detained."
      "KE" -> "Under Article 49 of Kenya's 2010 Constitution, show your driving license calmly, ask for an official receipt for any traffic notice, and never pay unofficial cash demands."
      "ZA" -> "Under Section 35 of South Africa's Constitution, display your license calmly; if arrested or detained, you have the immediate right to remain silent and consult Legal Aid SA (0800 110 110)."
      "EU" -> "Under EU & ECHR protections, provide required driving and identity documents calmly, ask for an interpreter if needed, and request written documentation of any fine or citation."
      "AU" -> "Provide your driver's license and confirm your name and address as required by state road law; beyond legally required questions, you have the right to remain silent."
      "IN" -> "Show your Driving License, RC, PUC, and Insurance (digital DigiLocker copies are valid nationwide); ask for an official e-challan receipt for any fine."
      else -> "Present required driving documents calmly, keep hands visible, and politely ask for the legal reason for the stop or any search."
    }

    val countryHomeNuance = when (code) {
      "US" -> "Police generally need a judge-signed search or arrest warrant (or true emergency) to enter your home without consent. You may ask to see the warrant through a window or under the door."
      "GB" -> "Unless officers hold a warrant or have specific statutory emergency/arrest powers under PACE s.17, you do not have to invite them inside. You may speak through a latched door."
      "CA" -> "Under Charter s.8, your home carries the highest expectation of privacy. Without a judicial warrant or urgent safety emergency, you may decline entry politely."
      "NG", "GH", "SL", "KE", "ZA" -> "Constitutional home-privacy protections generally require a lawful search warrant signed by a magistrate/judge or strict statutory urgency. Ask for official ID and a copy of any warrant."
      "IN" -> "Ask to inspect official ID and a magistrate's search warrant; under BNSS safeguards, home searches require witnesses and a signed seizure memo (panchnama)."
      else -> "Ask officers to show official identification and a judge-signed warrant before granting voluntary entry into your home."
    }

    return listOf(
      CivicRightsScenarioGuide(
        id = "rights_${code}_traffic",
        scenarioType = CivicRightsScenarioType.TRAFFIC_STOP,
        countryCode = code,
        countryName = name,
        title = "Traffic Stops & Vehicle Encounters",
        summary = "$countryTrafficNuance ($framework)",
        calmSpokenScripts = listOf(
          "\"Good [morning/evening], officer. My hands are on the wheel. Before I reach for my license and papers, I am letting you know they are in my [glovebox/pocket].\"",
          "\"Officer, I am happy to comply with lawful instructions. May I ask the reason for the stop?\"",
          "\"I do not consent to a search of my vehicle or belongings, though I will not physically interfere.\"",
          "\"I prefer to remain silent until I have spoken with a lawyer. Am I free to leave?\""
        ),
        protectiveActions = listOf(
          "Pull safely to the right shoulder, turn off the engine, turn on hazard lights, and switch on the interior dome light at night.",
          "Keep both hands clearly visible on the steering wheel; passengers should keep hands visible on their laps.",
          "Announce every movement slowly before reaching into a glovebox, console, or bag.",
          "Stay inside the vehicle unless clearly instructed to step out; if asked to exit, lock the doors behind you only if safe and permitted."
        ),
        avoidActions = listOf(
          "Do not make sudden movements, reach under seats, or jump out of the car uninvited.",
          "Do not argue roadside, raise your voice, or physically resist even if you believe the stop is unfair—dispute citations later in writing or court.",
          "Do not volunteer extra stories, guesses about your speed, or sign admissions of guilt without reading carefully."
        ),
        documentationChecklist = listOf(
          "Officer's name, badge/service number, and patrol vehicle number",
          "Exact time, road/mile marker, and weather/lighting conditions",
          "Copy or photo of any citation, e-challan, or warning receipt",
          "Names and phone numbers of passengers or witnesses"
        ),
        legalAidResource = legalAid
      ),
      CivicRightsScenarioGuide(
        id = "rights_${code}_home",
        scenarioType = CivicRightsScenarioType.HOME_DOORSTEP,
        countryCode = code,
        countryName = name,
        title = "Home Doorstep & Police Questioning",
        summary = "$countryHomeNuance ($framework)",
        calmSpokenScripts = listOf(
          "\"Hello. Before I open the door, could you please state your name, agency, and badge number?\"",
          "\"Do you have a warrant signed by a judge? Please hold it up to the window or slip it under the door so I can read it.\"",
          "\"I do not consent to entry or a search of my home.\"",
          "\"I am exercising my right to remain silent and would like to speak with an attorney before answering any questions.\""
        ),
        protectiveActions = listOf(
          "Speak calmly through a closed door, intercom, or security screen until you verify official credentials.",
          "If presented with a warrant, check four things: your exact address, the named person/items, the date, and a judge/magistrate's signature.",
          "If you step outside to talk, pull the door shut behind you so you do not accidentally imply consent to enter.",
          "If officers enter with a valid warrant, stay calm, keep hands visible, ask for an itemized receipt of any property taken, and observe without interfering."
        ),
        avoidActions = listOf(
          "Do not open the door wide or step back invitingly if you do not intend to grant entry.",
          "Do not answer investigative questions at the doorstep—even casual 'just clearing things up' chats are recorded.",
          "Do not block, touch, or obstruct officers if they assert legal entry; state clearly that you do not consent and let a lawyer challenge it later."
        ),
        documentationChecklist = listOf(
          "Photo or full notes of the warrant (judge name, case number, scope)",
          "Names, agencies, and badge numbers of every official present",
          "Itemized inventory receipt for any seized documents or devices",
          "Immediate call to your household emergency contact or attorney"
        ),
        legalAidResource = legalAid
      ),
      CivicRightsScenarioGuide(
        id = "rights_${code}_public",
        scenarioType = CivicRightsScenarioType.PUBLIC_STOP_ID,
        countryCode = code,
        countryName = name,
        title = "Public Stops, ID Requests & Recording",
        summary = "Stay calm, clarify whether the encounter is voluntary or an official detention, and preserve your safety while exercising civic rights in $name ($framework).",
        calmSpokenScripts = listOf(
          "\"Excuse me, officer—am I being detained, or am I free to go?\"",
          "\"If I am free to leave, I am going to walk away respectfully now. Have a safe day.\"",
          "\"I am exercising my right to remain silent. I do not consent to any search of my pockets or bag.\"",
          "\"I am standing at a safe distance and peacefully recording this public interaction for everyone's safety.\""
        ),
        protectiveActions = listOf(
          "Keep your hands out of pockets, maintain a calm posture, and step back to a respectful distance.",
          "Ask clearly: 'Am I free to leave?' If yes, leave calmly without running or taunting.",
          "Know local ID rules: only provide legally required identifying details if lawfully detained under local statute.",
          "When recording in public spaces, keep your phone steady at a clear safe distance so you never interfere with official duties."
        ),
        avoidActions = listOf(
          "Do not run away, make false statements, or present fraudulent identification.",
          "Do not crowd officers, ignore clear physical safety perimeters, or physically resist a pat-down.",
          "Do not delete recordings if unlawfully pressured—back up footage to cloud/family contacts when safe."
        ),
        documentationChecklist = listOf(
          "Time, street corner or landmark, and duration of the stop",
          "Officer badge numbers, uniform markings, and stated reason for stop",
          "Contact details of nearby bystanders who witnessed the encounter",
          "Immediate written memo of exact quotes while memory is fresh"
        ),
        legalAidResource = legalAid
      ),
      CivicRightsScenarioGuide(
        id = "rights_${code}_work_housing",
        scenarioType = CivicRightsScenarioType.WORKPLACE_HOUSING,
        countryCode = code,
        countryName = name,
        title = "Workplace, Housing & Tenant Rights",
        summary = "Protect your livelihood and home in $name by insisting on written notices, lawful due process, safe living/working conditions, and documented communication ($framework).",
        calmSpokenScripts = listOf(
          "\"Thank you for raising this. Could you please send that request or notice to me in writing so I have an accurate record?\"",
          "\"Before signing this agreement or warning, I need reasonable time to review it and seek advice.\"",
          "\"Per our lease and local tenant law, I am requesting proper written advance notice before entry or changes to my tenancy.\"",
          "\"I am documenting this safety/wage concern in writing today and respectfully request a written response with next steps.\""
        ),
        protectiveActions = listOf(
          "Move verbal disputes into dated emails or text messages summarizing what was discussed ('To confirm our conversation today...').",
          "Save copies of employment contracts, pay slips, timecards, lease agreements, rent receipts, and dated photos of repair/safety issues.",
          "Remember that landlords generally cannot perform 'self-help' lockouts, utility shutoffs, or throw out belongings without court/statutory process.",
          "Before signing severance, non-compete, or disciplinary forms, ask for a copy to review privately."
        ),
        avoidActions = listOf(
          "Do not sign blank forms, coerced resignations, or retroactive write-ups on the spot.",
          "Do not withhold rent or abandon a lease without first checking local escrow/repair-and-deduct rules.",
          "Do not rely solely on verbal promises regarding pay raises, lease renewals, or deposit returns."
        ),
        documentationChecklist = listOf(
          "Signed lease or employment contract + handbook/policy pages",
          "Timestamped photos/videos of apartment conditions or workplace hazards",
          "Log of dates, hours worked, rent payments, and repair requests",
          "All emails, notices, and witness names stored outside work devices"
        ),
        legalAidResource = legalAid
      ),
      CivicRightsScenarioGuide(
        id = "rights_${code}_medical_consumer",
        scenarioType = CivicRightsScenarioType.MEDICAL_CONSUMER,
        countryCode = code,
        countryName = name,
        title = "Medical Consent, Hospital & Consumer Rights",
        summary = "Safeguard bodily autonomy, clear informed consent, transparent billing, and fair consumer protections for your family in $name ($framework).",
        calmSpokenScripts = listOf(
          "\"Before I consent to this procedure or medication, please explain the benefits, risks, alternatives, and what happens if we wait.\"",
          "\"I would like my family advocate present, and please note my request and any declined tests directly in my medical chart.\"",
          "\"Could I please receive a fully itemized bill with service codes and written financial-assistance or dispute options before paying?\"",
          "\"I am exercising my consumer right to cancel/dispute this charge in writing and request a confirmation number for this call.\""
        ),
        protectiveActions = listOf(
          "Bring a trusted family member or notebook to medical visits to write down diagnoses, medication dosages, and follow-up plans.",
          "Request an interpreter at no cost if medical terminology is unclear in your primary language.",
          "Always ask for an itemized hospital statement and compare every line before authorizing payment plans or debt collection.",
          "Keep receipts, warranty terms, screenshots of advertised prices, and written cancellation confirmations for consumer disputes."
        ),
        avoidActions = listOf(
          "Do not sign broad medical or financial consent forms without reading the key boxes and crossing out blank lines.",
          "Do not feel pressured to accept an unexpected bill or high-pressure sales contract on the spot.",
          "Do not leave a clinic without a written discharge summary and medication list."
        ),
        documentationChecklist = listOf(
          "Clinician names, visit summary, medication names & dosages",
          "Itemized billing codes, insurance claim numbers, and payment receipts",
          "Customer-service representative name, date, and reference/case ID",
          "Written refund, warranty, or patient-advocate complaint copies"
        ),
        legalAidResource = legalAid
      ),
      CivicRightsScenarioGuide(
        id = "rights_${code}_youth_digital",
        scenarioType = CivicRightsScenarioType.YOUTH_SCHOOL_DIGITAL,
        countryCode = code,
        countryName = name,
        title = "Youth, School & Phone Privacy Rights",
        summary = "Empower children, teens, and parents in $name with clear words for parent presence, fair school procedures, and strong digital privacy boundaries ($framework).",
        calmSpokenScripts = listOf(
          "\"I want to be respectful, and I am asking for my parent or guardian to be called and present before I answer questions.\"",
          "\"I am exercising my right to remain silent until my parent and a lawyer are here.\"",
          "\"I do not consent to unlocking or searching my phone, messages, or personal accounts without a proper warrant.\"",
          "\"As a parent, I am requesting a written summary of any incident, disciplinary policy, or evaluation before my child signs anything.\""
        ),
        protectiveActions = listOf(
          "Teach kids and teens to memorize two parent phone numbers and practice calmly asking for a parent before answering serious questioning.",
          "Use a strong alphanumeric passcode (rather than biometric-only unlock) if heightened device privacy is important, and enable automatic lock.",
          "Parents: attend school disciplinary hearings, request copies of student records, and put accommodation or safety requests in writing.",
          "Keep backup copies of important family documents and emergency numbers outside a single locked phone."
        ),
        avoidActions = listOf(
          "Kids/teens should never sign written confessions or waive parent presence just to 'get it over with quickly.'",
          "Do not share account passwords, one-time verification codes, or private photos under pressure or social engineering.",
          "Do not destroy evidence or tamper with devices during an active legal process—simply decline voluntary consent politely."
        ),
        documentationChecklist = listOf(
          "Names and titles of school administrators, resource officers, or officials",
          "Time parent/guardian was notified and copies of all written notices",
          "School code-of-conduct section cited and witness statements",
          "Device serial/IMEI record and receipt if a phone is ever confiscated"
        ),
        legalAidResource = legalAid
      )
    )
  }
}

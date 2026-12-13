package com.example.familyos.domain

import com.example.familyos.model.AssignedHouseholdRole
import com.example.familyos.model.BabyBudgetCategory
import com.example.familyos.model.ChildDevelopmentStage
import com.example.familyos.model.ChildTrainingMilestone
import com.example.familyos.model.DevelopmentFocusArea
import com.example.familyos.model.DisciplinePlaybookEntry
import com.example.familyos.model.DisciplineStage
import com.example.familyos.model.FamilyCoreValue
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.HouseholdResponsibilityItem
import com.example.familyos.model.HouseholdRoleTitle
import com.example.familyos.model.MemberHouseholdRoleCharter
import com.example.familyos.model.PreBirthBudgetItem
import com.example.familyos.model.PreBirthChecklistItem
import com.example.familyos.model.PreBirthPhase
import com.example.familyos.model.ResponsibilityCadence
import com.example.familyos.model.RolesAndParentingSnapshot
import com.example.familyos.model.RolesAndParentingSummary

/**
 * Generates curated, immediately actionable starter charters, pre-birth readiness checklists,
 * baby preparation budgets, core family values, calm discipline guidelines, and infant-to-teen
 * training milestones, plus computes live readiness summaries.
 */
object RolesAndParentingEngine {

  fun createStarterSnapshot(members: List<FamilyMember>): RolesAndParentingSnapshot {
    return RolesAndParentingSnapshot(
      charters = members.map { defaultCharterForMember(it) },
      parentingJourneyTitle = "Child Arrival & Training Preparedness Plan",
      expectedDueDateLabel = "",
      preBirthChecklist = starterPreBirthChecklist(),
      preBirthBudget = starterPreBirthBudget(),
      coreValues = starterCoreValues(),
      disciplinePlaybook = starterDisciplinePlaybook(),
      trainingMilestones = starterTrainingMilestones(),
      updatedAtMillis = System.currentTimeMillis()
    )
  }

  fun defaultCharterForMember(member: FamilyMember): MemberHouseholdRoleCharter {
    val roleLower = member.role.trim().lowercase()
    val starterRoles = when {
      roleLower.contains("husband") || roleLower.contains("father") || roleLower.contains("dad") -> listOf(
        starterRole(HouseholdRoleTitle.HUSBAND),
        starterRole(HouseholdRoleTitle.FINANCE_LEAD)
      )
      roleLower.contains("wife") || roleLower.contains("mother") || roleLower.contains("mom") -> listOf(
        starterRole(HouseholdRoleTitle.WIFE),
        starterRole(HouseholdRoleTitle.HOUSEHOLD_STEWARD)
      )
      roleLower.contains("guardian") -> listOf(
        starterRole(HouseholdRoleTitle.GUARDIAN)
      )
      roleLower.contains("parent") || roleLower.contains("partner") || roleLower.contains("creator") || roleLower.contains("admin") -> listOf(
        starterRole(HouseholdRoleTitle.GUARDIAN),
        starterRole(HouseholdRoleTitle.HOUSEHOLD_STEWARD)
      )
      roleLower.contains("teen") -> listOf(
        starterRole(HouseholdRoleTitle.TEEN_HELPER)
      )
      roleLower.contains("child") || roleLower.contains("kid") -> listOf(
        starterRole(HouseholdRoleTitle.CHILD_LEARNER)
      )
      roleLower.contains("elder") || roleLower.contains("grand") -> listOf(
        starterRole(HouseholdRoleTitle.ELDER_ADVISOR)
      )
      roleLower.contains("guest") -> listOf(
        starterRole(HouseholdRoleTitle.GUEST)
      )
      else -> listOf(
        starterRole(HouseholdRoleTitle.HOUSEHOLD_STEWARD)
      )
    }

    val mission = starterRoles.firstOrNull()?.summary.orEmpty().ifBlank {
      "Contributes reliably to a calm, loving, and well-ordered home."
    }

    return MemberHouseholdRoleCharter(
      memberId = member.id,
      memberName = member.name,
      avatarColorHex = member.avatarColorHex,
      householdMission = mission,
      roles = starterRoles,
      updatedAtMillis = System.currentTimeMillis(),
      updatedByName = "Starter Charter"
    )
  }

  fun starterRole(title: HouseholdRoleTitle): AssignedHouseholdRole {
    val duties = when (title) {
      HouseholdRoleTitle.HUSBAND -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_husb_1",
          title = "Steady Partnership & Weekly Family Check-In",
          description = "Lead calm weekly alignment with spouse/partner on schedules, emotional pulse, and priorities.",
          cadence = ResponsibilityCadence.WEEKLY
        ),
        HouseholdResponsibilityItem(
          id = "duty_husb_2",
          title = "Protection, Provision & Home Readiness",
          description = "Ensure safety plans, emergency readiness, and long-term household stability are cared for.",
          cadence = ResponsibilityCadence.ONGOING
        ),
        HouseholdResponsibilityItem(
          id = "duty_husb_3",
          title = "Intentional Child Mentorship & Presence",
          description = "Invest consistent one-on-one time modeling calm patience, honesty, and practical skills.",
          cadence = ResponsibilityCadence.DAILY
        )
      )
      HouseholdRoleTitle.WIFE -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_wife_1",
          title = "Warm Home Rhythm & Family Alignment",
          description = "Co-lead daily routines, family hospitality, and weekly check-ins with spouse/partner.",
          cadence = ResponsibilityCadence.WEEKLY
        ),
        HouseholdResponsibilityItem(
          id = "duty_wife_2",
          title = "Nurturing Care & Child Development Coaching",
          description = "Cultivate emotional safety, daily learning curiosity, and core character habits.",
          cadence = ResponsibilityCadence.DAILY
        ),
        HouseholdResponsibilityItem(
          id = "duty_wife_3",
          title = "Family Wellness & Seasonal Planning",
          description = "Coordinate health appointments, seasonal milestones, and restful home rhythms.",
          cadence = ResponsibilityCadence.MONTHLY
        )
      )
      HouseholdRoleTitle.GUARDIAN, HouseholdRoleTitle.PARENT -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_guard_1",
          title = "Safe Structure & Consistent Care",
          description = "Maintain predictable routines, healthy meals, rest, and clear loving boundaries.",
          cadence = ResponsibilityCadence.DAILY
        ),
        HouseholdResponsibilityItem(
          id = "duty_guard_2",
          title = "Values, Education & Emotional Guidance",
          description = "Coach character values, school progress, and calm problem-solving each week.",
          cadence = ResponsibilityCadence.WEEKLY
        )
      )
      HouseholdRoleTitle.FINANCE_LEAD -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_fin_1",
          title = "Monthly Budget & Bills Review",
          description = "Keep recurring bills current and review savings targets with household leaders.",
          cadence = ResponsibilityCadence.MONTHLY
        ),
        HouseholdResponsibilityItem(
          id = "duty_fin_2",
          title = "Child & Emergency Fund Stewardship",
          description = "Track dedicated savings buckets for family milestones and pre-birth/child readiness.",
          cadence = ResponsibilityCadence.MONTHLY
        )
      )
      HouseholdRoleTitle.HOUSEHOLD_STEWARD -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_stew_1",
          title = "Shared Calendar & Supply Readiness",
          description = "Keep household schedules, shared checklists, and essential supplies updated.",
          cadence = ResponsibilityCadence.WEEKLY
        )
      )
      HouseholdRoleTitle.KITCHEN_CHEF -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_kitch_1",
          title = "Weekly Meal Plan & Grocery Prep",
          description = "Plan balanced family meals and minimize pantry waste.",
          cadence = ResponsibilityCadence.WEEKLY
        )
      )
      HouseholdRoleTitle.HOME_CARE_LEAD -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_home_1",
          title = "Preventive Home Maintenance & Safety",
          description = "Keep seasonal checks, repairs, and safety equipment in reliable working order.",
          cadence = ResponsibilityCadence.MONTHLY
        )
      )
      HouseholdRoleTitle.ELDER_ADVISOR -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_eld_1",
          title = "Family Heritage & Generational Encouragement",
          description = "Share family stories, counsel, and caring presence during family gatherings.",
          cadence = ResponsibilityCadence.ONGOING
        )
      )
      HouseholdRoleTitle.TEEN_HELPER -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_teen_1",
          title = "Personal Room, Laundry & Study Discipline",
          description = "Manage school deadlines, personal laundry, and keep bedroom tidy without reminders.",
          cadence = ResponsibilityCadence.DAILY
        ),
        HouseholdResponsibilityItem(
          id = "duty_teen_2",
          title = "Weekly Household Contribution",
          description = "Complete assigned family chores and mentor younger siblings respectfully.",
          cadence = ResponsibilityCadence.WEEKLY
        )
      )
      HouseholdRoleTitle.CHILD_LEARNER -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_child_1",
          title = "Tidy Toys & Morning/Bedtime Routine",
          description = "Put toys away after play, brush teeth, and follow bedtime steps with a cheerful heart.",
          cadence = ResponsibilityCadence.DAILY
        ),
        HouseholdResponsibilityItem(
          id = "duty_child_2",
          title = "Kind Words & Listening First Time",
          description = "Practice gentle hands, polite words, and helping with one small daily task.",
          cadence = ResponsibilityCadence.DAILY
        )
      )
      HouseholdRoleTitle.GUEST -> listOf(
        HouseholdResponsibilityItem(
          id = "duty_guest_1",
          title = "Respect Shared Spaces & Quiet Hours",
          description = "Coordinate schedules kindly and keep guest spaces tidy.",
          cadence = ResponsibilityCadence.ONGOING
        )
      )
      HouseholdRoleTitle.CUSTOM -> emptyList()
    }

    return AssignedHouseholdRole(
      roleTitle = title,
      summary = title.defaultSummary,
      responsibilities = duties
    )
  }

  fun starterPreBirthChecklist(): List<PreBirthChecklistItem> = listOf(
    PreBirthChecklistItem(
      id = "pb_c1",
      phase = PreBirthPhase.EARLY_PLANNING,
      title = "Select prenatal care provider & hospital/birth center",
      notes = "Verify maternity coverage, emergency clinic route, and delivery preferences.",
      dueTarget = "Month 2–3"
    ),
    PreBirthChecklistItem(
      id = "pb_c2",
      phase = PreBirthPhase.EARLY_PLANNING,
      title = "Agree on parenting vision, core values & leave plan",
      notes = "Husband, Wife, or Guardians align on maternity/paternity leave and family support.",
      dueTarget = "Month 3–4"
    ),
    PreBirthChecklistItem(
      id = "pb_c3",
      phase = PreBirthPhase.EARLY_PLANNING,
      title = "Open or fund Child Arrival savings goal",
      notes = "Sync pre-birth budget estimates directly with Finance & Home Bank.",
      dueTarget = "Month 3"
    ),
    PreBirthChecklistItem(
      id = "pb_c4",
      phase = PreBirthPhase.MID_PREP_SETUP,
      title = "Prepare safe sleep crib / bassinet & firm mattress",
      notes = "Follow safe-sleep guidelines: firm flat surface, fitted sheet only, no loose blankets.",
      dueTarget = "Month 6–7"
    ),
    PreBirthChecklistItem(
      id = "pb_c5",
      phase = PreBirthPhase.MID_PREP_SETUP,
      title = "Install & inspect rear-facing infant car seat",
      notes = "Check proper latch angle and test base fit in primary family vehicle.",
      dueTarget = "Month 7–8"
    ),
    PreBirthChecklistItem(
      id = "pb_c6",
      phase = PreBirthPhase.MID_PREP_SETUP,
      title = "Set up diaper changing station & feeding corner",
      notes = "Stock newborn & size-1 diapers, unscented wipes, burp cloths, and gentle balm.",
      dueTarget = "Month 7"
    ),
    PreBirthChecklistItem(
      id = "pb_c7",
      phase = PreBirthPhase.MID_PREP_SETUP,
      title = "Wash baby clothes, swaddles & linens with gentle detergent",
      notes = "Organize newborn and 0–3 month outfits in easy-reach drawers.",
      dueTarget = "Month 8"
    ),
    PreBirthChecklistItem(
      id = "pb_c8",
      phase = PreBirthPhase.LEGAL_MEDICAL,
      title = "Choose pediatrician & confirm newborn first-week checkup",
      notes = "Save clinic phone number and after-hours nurse line in Safety & Readiness Hub.",
      dueTarget = "Month 7"
    ),
    PreBirthChecklistItem(
      id = "pb_c9",
      phase = PreBirthPhase.LEGAL_MEDICAL,
      title = "Confirm health insurance enrollment window & birth registration",
      notes = "Prepare required parent IDs, marriage/guardian documents, and 30-day enrollment steps.",
      dueTarget = "Month 7–8"
    ),
    PreBirthChecklistItem(
      id = "pb_c10",
      phase = PreBirthPhase.LEGAL_MEDICAL,
      title = "Review life insurance, emergency contacts & guardianship will",
      notes = "Document trusted backup caregivers and update household emergency contacts.",
      dueTarget = "Month 8"
    ),
    PreBirthChecklistItem(
      id = "pb_c11",
      phase = PreBirthPhase.FINAL_PREP_HOSPITAL,
      title = "Pack hospital / birth bag (mother, partner & baby)",
      notes = "IDs, insurance card, comfortable clothes, chargers, going-home outfit, snacks.",
      dueTarget = "Week 35–36"
    ),
    PreBirthChecklistItem(
      id = "pb_c12",
      phase = PreBirthPhase.FINAL_PREP_HOSPITAL,
      title = "Complete infant CPR, safe sleep & newborn care refresher",
      notes = "Both parents/guardians practice choking response and newborn soothing basics.",
      dueTarget = "Week 34–36"
    ),
    PreBirthChecklistItem(
      id = "pb_c13",
      phase = PreBirthPhase.FINAL_PREP_HOSPITAL,
      title = "Stock freezer meals & household essentials for 2 weeks",
      notes = "Prep nourishing reheat-ready meals so parents focus on rest and bonding.",
      dueTarget = "Week 36–37"
    ),
    PreBirthChecklistItem(
      id = "pb_c14",
      phase = PreBirthPhase.FIRST_30_DAYS,
      title = "Assign night-shift & visitor boundary plan",
      notes = "Protect mother's recovery, protect sleep shifts, and set calm visiting guidelines.",
      dueTarget = "Week 38"
    ),
    PreBirthChecklistItem(
      id = "pb_c15",
      phase = PreBirthPhase.FIRST_30_DAYS,
      title = "Prepare postpartum recovery & feeding support kit",
      notes = "Hydration bottle, comfort supplies, lactation/formula essentials, thermometer.",
      dueTarget = "Week 36"
    )
  )

  fun starterPreBirthBudget(): List<PreBirthBudgetItem> = listOf(
    PreBirthBudgetItem(
      id = "pb_b1",
      category = BabyBudgetCategory.MEDICAL_BIRTH,
      title = "Prenatal Visits, Delivery & Hospital Co-Pay Reserve",
      estimatedCents = 150_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Adjust to match your national healthcare or insurance out-of-pocket max."
    ),
    PreBirthBudgetItem(
      id = "pb_b2",
      category = BabyBudgetCategory.MEDICAL_BIRTH,
      title = "Newborn Pediatric & Postpartum Care Supplies",
      estimatedCents = 25_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Digital thermometer, infant first-aid kit, postpartum recovery items."
    ),
    PreBirthBudgetItem(
      id = "pb_b3",
      category = BabyBudgetCategory.NURSERY_SLEEP,
      title = "Crib / Bassinet, Firm Mattress & Fitted Sheets",
      estimatedCents = 45_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Safe-sleep certified crib/bassinet plus waterproof mattress protectors."
    ),
    PreBirthBudgetItem(
      id = "pb_b4",
      category = BabyBudgetCategory.NURSERY_SLEEP,
      title = "Changing Pad, Monitor & Soft Nursery Lamp",
      estimatedCents = 25_000L,
      savedCents = 0L,
      priorityLabel = "Important",
      notes = "Warm low-light lamp for calm night feeds and audio/video baby monitor."
    ),
    PreBirthBudgetItem(
      id = "pb_b5",
      category = BabyBudgetCategory.GEAR_TRAVEL,
      title = "Rear-Facing Infant Car Seat & Base",
      estimatedCents = 30_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Always buy new/unexpired car seat with verified safety certification."
    ),
    PreBirthBudgetItem(
      id = "pb_b6",
      category = BabyBudgetCategory.GEAR_TRAVEL,
      title = "Stroller, Baby Carrier & Diaper Bag",
      estimatedCents = 40_000L,
      savedCents = 0L,
      priorityLabel = "Important",
      notes = "Ergonomic carrier + everyday stroller for walks and errands."
    ),
    PreBirthBudgetItem(
      id = "pb_b7",
      category = BabyBudgetCategory.CLOTHING_CARE,
      title = "Newborn & 0–6 Month Clothing, Swaddles & Towels",
      estimatedCents = 25_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Zippered sleepers, breathable onesies, hats, swaddle wraps."
    ),
    PreBirthBudgetItem(
      id = "pb_b8",
      category = BabyBudgetCategory.CLOTHING_CARE,
      title = "First 3 Months Diapers, Wipes & Feeding Gear",
      estimatedCents = 45_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Diapers, wipes, bottles/breastfeeding supplies, burp cloths, gentle wash."
    ),
    PreBirthBudgetItem(
      id = "pb_b9",
      category = BabyBudgetCategory.LEGAL_INSURANCE,
      title = "Birth Certificates, Will / Guardianship & Insurance Update",
      estimatedCents = 20_000L,
      savedCents = 0L,
      priorityLabel = "Important",
      notes = "Legal paperwork, certified copies, and family protection updates."
    ),
    PreBirthBudgetItem(
      id = "pb_b10",
      category = BabyBudgetCategory.POSTPARTUM_BUFFER,
      title = "First 60 Days Postpartum & Unplanned Expenses Buffer",
      estimatedCents = 100_000L,
      savedCents = 0L,
      priorityLabel = "Essential",
      notes = "Cushion for groceries, extra leave days, or surprise newborn needs."
    )
  )

  fun starterCoreValues(): List<FamilyCoreValue> = listOf(
    FamilyCoreValue(
      id = "val_honesty",
      title = "Honesty & Integrity",
      tagline = "We tell the truth kindly and keep our word even when no one is watching.",
      whyItMatters = "Trust is the foundation of a safe family and strong lifelong character.",
      howParentsModel = "Admit our own mistakes openly, apologize quickly, and keep promises we make to our children.",
      teachingPrompts = "Ask: 'What does it look like to be brave and tell the truth right now?' Praise honesty even when a mistake happened.",
      characterFruit = "A child who owns mistakes without hiding and earns deep trust.",
      iconKey = "verified"
    ),
    FamilyCoreValue(
      id = "val_respect",
      title = "Respect, Kindness & Empathy",
      tagline = "We speak with gentle strength and honor the dignity of every person.",
      whyItMatters = "Children learn how to treat the world by watching how Husband, Wife, and Guardians speak to one another.",
      howParentsModel = "Use warm tone, listen without interrupting, say 'please' and 'thank you', and resolve disagreements calmly.",
      teachingPrompts = "Practice noticing feelings: 'How do you think your brother felt when that happened? How can we help?'",
      characterFruit = "A child who shows warmth, self-awareness, and respect for elders and peers.",
      iconKey = "heart"
    ),
    FamilyCoreValue(
      id = "val_responsibility",
      title = "Responsibility & Diligence",
      tagline = "We finish what we start and care for our home, belongings, and gifts.",
      whyItMatters = "Age-appropriate duties build confidence, competence, and a servant-hearted work ethic.",
      howParentsModel = "Work cheerfully alongside children before expecting them to work alone; celebrate effort over perfection.",
      teachingPrompts = "Use 'When-Then' coaching: 'When toys are tucked away, then we read our story together.'",
      characterFruit = "A capable young adult who takes initiative without needing constant reminders.",
      iconKey = "work"
    ),
    FamilyCoreValue(
      id = "val_self_control",
      title = "Self-Control & Emotional Calm",
      tagline = "Big feelings are welcome, and we choose calm, safe actions.",
      whyItMatters = "Emotional regulation protects relationships and gives children mastery over impulses.",
      howParentsModel = "Pause and take a slow breath before correcting; narrate calm recovery out loud.",
      teachingPrompts = "Practice 'Stop, Breathe, Name the Feeling, Choose the Next Wise Step' during peaceful moments.",
      characterFruit = "A child who can pause under frustration and express needs with words.",
      iconKey = "spa"
    ),
    FamilyCoreValue(
      id = "val_gratitude",
      title = "Gratitude & Generosity",
      tagline = "We notice daily blessings and share gladly with those in need.",
      whyItMatters = "Gratitude guards the heart from entitlement and nurtures contentment.",
      howParentsModel = "Share three specific things we are grateful for at dinner and involve kids in giving/helping neighbors.",
      teachingPrompts = "Include kids in choosing a gift or meal for someone going through a hard week.",
      characterFruit = "A joyful, grounded child who values people over possessions.",
      iconKey = "volunteer"
    ),
    FamilyCoreValue(
      id = "val_courage",
      title = "Courage, Wisdom & Purpose",
      tagline = "We stand for what is right, ask wise questions, and keep learning.",
      whyItMatters = "Prepares children to resist peer pressure and make principled choices independently.",
      howParentsModel = "Think aloud through tough decisions, read together, and encourage curiosity without ridicule.",
      teachingPrompts = "Ask at dinner: 'What was something hard you tried today? What did it teach you?'",
      characterFruit = "A resilient, thoughtful leader anchored in conviction.",
      iconKey = "star"
    )
  )

  fun starterDisciplinePlaybook(): List<DisciplinePlaybookEntry> = listOf(
    DisciplinePlaybookEntry(
      id = "disc_1",
      stage = DisciplineStage.ALL_AGES,
      boundaryTitle = "Calm Parent First — No Shouting, Shaming, or Harshness",
      calmScript = "I love you too much to let you hurt someone or ignore a rule. I'm taking one breath so we can handle this calmly.",
      logicalConsequence = "Pause the activity until both parent and child are calm enough to listen and learn.",
      repairAndRestoreStep = "After correction, reconnect at eye level: hug/affirm love, name what to do next time, and move forward cleanly.",
      parentAligned = true,
      notes = "Discipline means teaching and training—never venting frustration."
    ),
    DisciplinePlaybookEntry(
      id = "disc_2",
      stage = DisciplineStage.TODDLER,
      boundaryTitle = "Gentle Hands & Hitting / Throwing Toys",
      calmScript = "Hands are for helping, not hitting. I will hold your hands gently to keep everyone safe.",
      logicalConsequence = "If a toy is thrown, the toy takes a rest on the high shelf until the next play session.",
      repairAndRestoreStep = "Practice gentle touch together ('soft hands') and check on anyone who was hurt.",
      parentAligned = true,
      notes = "Short, calm, immediate redirection works best for ages 1–3."
    ),
    DisciplinePlaybookEntry(
      id = "disc_3",
      stage = DisciplineStage.EARLY_CHILDHOOD,
      boundaryTitle = "Refusing Instructions or Tantrums During Transitions",
      calmScript = "I see you're upset that playtime is ending. You may put away the blocks yourself, or I will help your hands do it.",
      logicalConsequence = "Offer two calm choices that both lead to obedience; follow through kindly without arguing.",
      repairAndRestoreStep = "Once calm, practice a quick 'try-again' with polite words and praise cooperation immediately.",
      parentAligned = true,
      notes = "Give a 5-minute warning before transitions whenever possible."
    ),
    DisciplinePlaybookEntry(
      id = "disc_4",
      stage = DisciplineStage.SCHOOL_AGE,
      boundaryTitle = "Disrespectful Tone or Sibling Conflict",
      calmScript = "In our home we speak respectfully even when we disagree. Let's pause and try that sentence again with a respectful voice.",
      logicalConsequence = "Pause shared privileges/screens until the sibling makes an honest apology and practical repair.",
      repairAndRestoreStep = "Each child states what happened, owns their part, asks 'How can I make this right?', and restores peace.",
      parentAligned = true,
      notes = "Coach respectful disagreement so children learn healthy advocacy."
    ),
    DisciplinePlaybookEntry(
      id = "disc_5",
      stage = DisciplineStage.SCHOOL_AGE,
      boundaryTitle = "Dishonesty or Hiding Mistakes",
      calmScript = "I'm glad we're talking. Mistakes can always be fixed, and telling the truth keeps trust strong in our family.",
      logicalConsequence = "Child helps fix the mistake (clean up, replace, or earn back trust through small verifiable steps).",
      repairAndRestoreStep = "Acknowledge the courage to come clean, clarify why truth matters, and rebuild trust step by step.",
      parentAligned = true,
      notes = "Avoid explosive reactions so children feel safe confessing mistakes."
    ),
    DisciplinePlaybookEntry(
      id = "disc_6",
      stage = DisciplineStage.TEEN,
      boundaryTitle = "Broken Trust Around Curfew, Devices, or Commitments",
      calmScript = "Freedom grows alongside proven responsibility. Because the agreement was broken, we're stepping back to rebuild trust.",
      logicalConsequence = "Temporary reset of the specific privilege (device hours, outing curfew) tied to a clear timeline to earn it back.",
      repairAndRestoreStep = "Hold a respectful problem-solving conversation: hear their perspective, restate the non-negotiable, and map the path back.",
      parentAligned = true,
      notes = "Keep relationship warm while holding firm, predictable boundaries."
    )
  )

  fun starterTrainingMilestones(): List<ChildTrainingMilestone> = listOf(
    // Infant (0-1)
    ChildTrainingMilestone(
      id = "m_inf_1",
      stage = ChildDevelopmentStage.INFANT_0_1,
      focusArea = DevelopmentFocusArea.EMOTIONAL_HEALTH,
      title = "Build secure attachment through responsive, calm soothing",
      coachingTip = "Respond warmly to cries with eye contact, gentle voice, and predictable feeding/sleep cues."
    ),
    ChildTrainingMilestone(
      id = "m_inf_2",
      stage = ChildDevelopmentStage.INFANT_0_1,
      focusArea = DevelopmentFocusArea.LEARNING,
      title = "Daily tummy time, reading aloud & narrating the day",
      coachingTip = "Even 10 minutes of colorful picture books and warm speech builds early language pathways."
    ),
    ChildTrainingMilestone(
      id = "m_inf_3",
      stage = ChildDevelopmentStage.INFANT_0_1,
      focusArea = DevelopmentFocusArea.LIFE_SKILLS,
      title = "Establish gentle daytime/bedtime wind-down rhythm",
      coachingTip = "Bath, dim lights, lullaby/story, and safe crib placement signal peaceful rest."
    ),
    // Toddler (1-3)
    ChildTrainingMilestone(
      id = "m_tod_1",
      stage = ChildDevelopmentStage.TODDLER_1_3,
      focusArea = DevelopmentFocusArea.CHARACTER,
      title = "Practice 'Please', 'Thank You' & gentle hands",
      coachingTip = "Model every day and celebrate tiny efforts with warm smiles."
    ),
    ChildTrainingMilestone(
      id = "m_tod_2",
      stage = ChildDevelopmentStage.TODDLER_1_3,
      focusArea = DevelopmentFocusArea.HOUSEHOLD_CONTRIBUTION,
      title = "Put toys in basket & wipe small spills together",
      coachingTip = "Turn cleanup into a cheerful 2-minute song done side-by-side."
    ),
    ChildTrainingMilestone(
      id = "m_tod_3",
      stage = ChildDevelopmentStage.TODDLER_1_3,
      focusArea = DevelopmentFocusArea.EMOTIONAL_HEALTH,
      title = "Name basic feelings (happy, mad, sad, tired) & take 'smell the flower' breaths",
      coachingTip = "Practice breathing games when calm so they remember during meltdowns."
    ),
    // Early Childhood (3-6)
    ChildTrainingMilestone(
      id = "m_ec_1",
      stage = ChildDevelopmentStage.EARLY_CHILDHOOD_3_6,
      focusArea = DevelopmentFocusArea.LIFE_SKILLS,
      title = "Dress self, brush teeth & wash hands independently",
      coachingTip = "Use a visual morning/bedtime checklist they can check off proudly."
    ),
    ChildTrainingMilestone(
      id = "m_ec_2",
      stage = ChildDevelopmentStage.EARLY_CHILDHOOD_3_6,
      focusArea = DevelopmentFocusArea.CHARACTER,
      title = "First-time listening, sharing turns & honest apologies",
      coachingTip = "Coach apologies with 3 parts: 'I'm sorry for ___, next time I will ___, how can I help?'"
    ),
    ChildTrainingMilestone(
      id = "m_ec_3",
      stage = ChildDevelopmentStage.EARLY_CHILDHOOD_3_6,
      focusArea = DevelopmentFocusArea.HOUSEHOLD_CONTRIBUTION,
      title = "Set napkins/utensils, clear own plate & help sort laundry",
      coachingTip = "Praise faithfulness and helpfulness, not just neatness."
    ),
    ChildTrainingMilestone(
      id = "m_ec_4",
      stage = ChildDevelopmentStage.EARLY_CHILDHOOD_3_6,
      focusArea = DevelopmentFocusArea.LEARNING,
      title = "Daily storytime, curiosity questions & basic safety info",
      coachingTip = "Help them memorize parents' full names, home address, and emergency number."
    ),
    // Middle Childhood (6-12)
    ChildTrainingMilestone(
      id = "m_mc_1",
      stage = ChildDevelopmentStage.MIDDLE_CHILDHOOD_6_12,
      focusArea = DevelopmentFocusArea.HOUSEHOLD_CONTRIBUTION,
      title = "Manage own bedroom, weekly chores & simple meal prep",
      coachingTip = "Teach step-by-step (I do -> We do -> You do) for sweeping, eggs/sandwiches, and laundry."
    ),
    ChildTrainingMilestone(
      id = "m_mc_2",
      stage = ChildDevelopmentStage.MIDDLE_CHILDHOOD_6_12,
      focusArea = DevelopmentFocusArea.LIFE_SKILLS,
      title = "Spend / Save / Give money jars & goal patience",
      coachingTip = "Connect allowance or chore rewards to FamilyOS Home Bank jars."
    ),
    ChildTrainingMilestone(
      id = "m_mc_3",
      stage = ChildDevelopmentStage.MIDDLE_CHILDHOOD_6_12,
      focusArea = DevelopmentFocusArea.LEARNING,
      title = "Independent study routine, reading habit & time management",
      coachingTip = "Create a calm study desk and review homework plan before screens."
    ),
    ChildTrainingMilestone(
      id = "m_mc_4",
      stage = ChildDevelopmentStage.MIDDLE_CHILDHOOD_6_12,
      focusArea = DevelopmentFocusArea.CHARACTER,
      title = "Respectful conflict resolution & standing up for kindness",
      coachingTip = "Role-play how to respond to teasing, peer pressure, or feeling left out."
    ),
    // Teen & Launch (13-18)
    ChildTrainingMilestone(
      id = "m_tn_1",
      stage = ChildDevelopmentStage.TEEN_LAUNCH_13_18,
      focusArea = DevelopmentFocusArea.LIFE_SKILLS,
      title = "Cook 5 family dinners, manage personal laundry & basic home/car care",
      coachingTip = "Give them full ownership of one family dinner night each week."
    ),
    ChildTrainingMilestone(
      id = "m_tn_2",
      stage = ChildDevelopmentStage.TEEN_LAUNCH_13_18,
      focusArea = DevelopmentFocusArea.LIFE_SKILLS,
      title = "Personal budgeting, saving, avoiding debt & wise digital citizenship",
      coachingTip = "Walk through real household bills, bank basics, and online privacy/character."
    ),
    ChildTrainingMilestone(
      id = "m_tn_3",
      stage = ChildDevelopmentStage.TEEN_LAUNCH_13_18,
      focusArea = DevelopmentFocusArea.EMOTIONAL_HEALTH,
      title = "Healthy stress management, boundaries & respectful adult communication",
      coachingTip = "Shift from manager to trusted mentor—ask thoughtful questions before lecturing."
    ),
    ChildTrainingMilestone(
      id = "m_tn_4",
      stage = ChildDevelopmentStage.TEEN_LAUNCH_13_18,
      focusArea = DevelopmentFocusArea.CHARACTER,
      title = "Personal mission, vocation readiness & servant leadership",
      coachingTip = "Help them articulate their core convictions, career/study path, and community service."
    )
  )

  fun computeSummary(
    snapshot: RolesAndParentingSnapshot,
    members: List<FamilyMember>
  ): RolesAndParentingSummary {
    val activeMemberIds = members.map { it.id }.toSet()
    val relevantCharters = if (activeMemberIds.isEmpty()) {
      snapshot.charters
    } else {
      snapshot.charters.filter { it.memberId in activeMemberIds }
    }
    return RolesAndParentingSummary(
      membersWithRolesCount = relevantCharters.count { it.roles.isNotEmpty() },
      totalMembersCount = members.size.coerceAtLeast(relevantCharters.size),
      totalResponsibilitiesCount = relevantCharters.sumOf { it.totalResponsibilitiesCount },
      parentingMembersCount = relevantCharters.count { it.hasParentingTitle },
      preBirthCompletedCount = snapshot.preBirthChecklist.count { it.completed },
      preBirthTotalCount = snapshot.preBirthChecklist.size,
      budgetEstimatedCents = snapshot.preBirthBudget.sumOf { it.estimatedCents },
      budgetSavedCents = snapshot.preBirthBudget.sumOf { it.savedCents },
      budgetSpentCents = snapshot.preBirthBudget.sumOf { it.spentCents },
      valuesCount = snapshot.coreValues.size,
      alignedDisciplineCount = snapshot.disciplinePlaybook.count { it.parentAligned },
      totalDisciplineCount = snapshot.disciplinePlaybook.size,
      masteredMilestonesCount = snapshot.trainingMilestones.count { it.mastered },
      totalMilestonesCount = snapshot.trainingMilestones.size
    )
  }
}

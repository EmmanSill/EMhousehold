package com.example.familyos.domain

import com.example.familyos.model.*

/**
 * Offline-first curriculum, Ethical Social Psychology deck, daily articulation drills,
 * rhetoric flashcards, roleplay presets, and family table-talk engine.
 *
 * Every psychological technique is framed around ethical, respect-building social psychology
 * paired with a "Spotting Misuse" defense guardrail.
 */
object CommunicationMasteryEngine {

  fun createStarterSnapshot(members: List<FamilyMember>): CommunicationMasterySnapshot {
    val progress = members.map { member ->
      val tier = inferAgeTierFromRole(member.role)
      MemberCommunicationProgress(
        memberId = member.id,
        memberName = member.name,
        preferredAgeTier = tier
      )
    }
    return CommunicationMasterySnapshot(
      memberProgress = progress,
      toughPlans = listOf(
        ToughConversationPlan(
          id = "talk_starter_boundary",
          contactName = "Example: Busy Week Boundaries",
          contactSource = "CUSTOM",
          contactContextSummary = "Practice template — link any real person from Relationships",
          goalTitle = "Protect family dinner time kindly & firmly",
          groundedIntent = "Keep the relationship warm while making our schedule limit unmistakable.",
          respectfulOpening = "I really value working with you and want to make sure this gets my best focus.",
          clearTruth = "Our family protects 6:30–8:00 PM as unplugged dinner time.",
          boundaryOrProposal = "I can send you a clear update by 5:30 PM today or first thing at 8:30 AM tomorrow—which works better?",
          deEscalationLine = "I hear this deadline feels urgent; let's lock in the exact deliverable you need first thing tomorrow.",
          notes = "Keep voice warm, low-paced, and pause 2 seconds after offering the two choices."
        )
      ),
      updatedAtMillis = System.currentTimeMillis()
    )
  }

  fun inferAgeTierFromRole(role: String): CommunicationAgeTier {
    val r = role.lowercase()
    return when {
      "kid" in r || "child" in r || "toddler" in r || "young" in r -> CommunicationAgeTier.EXPLORERS
      "teen" in r || "student" in r || "youth" in r -> CommunicationAgeTier.AMBASSADORS
      else -> CommunicationAgeTier.LEADERS_ADULTS
    }
  }

  fun rankTitleForXp(xp: Int): String = when {
    xp >= 900 -> "Trusted Leader"
    xp >= 550 -> "Master Orator"
    xp >= 300 -> "Poised Diplomat"
    xp >= 120 -> "Clear Communicator"
    else -> "Observant Listener"
  }

  fun computeMasteryOverview(
    snapshot: CommunicationMasterySnapshot,
    allLessonsCount: Int = builtInLessons().size,
    allPsychCount: Int = builtInPsychologyDeck().size
  ): CommunicationMasteryOverview {
    val totalLessons = snapshot.memberProgress.sumOf { it.completedLessonIds.size }
    val uniqueLessons = snapshot.memberProgress.flatMap { it.completedLessonIds }.distinct().size
    val totalDrills = snapshot.memberProgress.sumOf { it.completedDrillIds.size }
    val uniquePsych = snapshot.memberProgress.flatMap { it.masteredPsychCardIds }.distinct().size
    val totalPsych = snapshot.memberProgress.sumOf { it.masteredPsychCardIds.size }
    val totalRoleplays = snapshot.roleplayHistory.size
    val completedTalks = snapshot.toughPlans.count { it.isCompleted }
    val maxStreak = snapshot.memberProgress.maxOfOrNull { it.streakDays } ?: 0
    val top = snapshot.memberProgress.maxByOrNull { it.xpPoints }

    val lessonRatio = (uniqueLessons.toFloat() / allLessonsCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val psychRatio = (uniquePsych.toFloat() / allPsychCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    val drillRatio = (totalDrills.toFloat() / 12f).coerceIn(0f, 1f)
    val practiceRatio = ((totalRoleplays + completedTalks + snapshot.tableTalkHistory.size).toFloat() / 8f).coerceIn(0f, 1f)

    val percent = ((lessonRatio * 35f + psychRatio * 30f + drillRatio * 20f + practiceRatio * 15f).toInt()).coerceIn(0, 100)
    val tier = when {
      percent >= 85 -> "Household of Trusted Leaders"
      percent >= 65 -> "Eloquent Diplomats"
      percent >= 40 -> "Rising Orators"
      percent >= 15 -> "Mindful Communicators"
      else -> "Observant Listeners"
    }

    return CommunicationMasteryOverview(
      householdMasteryPercent = percent,
      tierLabel = tier,
      totalLessonsCompleted = totalLessons,
      totalDrillsCompleted = totalDrills,
      totalPsychMastered = totalPsych,
      totalRoleplays = totalRoleplays,
      completedToughTalks = completedTalks,
      activeStreakDays = maxStreak,
      topMemberName = top?.memberName.orEmpty(),
      topMemberXp = top?.xpPoints ?: 0
    )
  }

  fun todayDrillForTier(tier: CommunicationAgeTier, epochDay: Long): ArticulationDrill {
    val tierDrills = builtInArticulationDrills().filter { it.ageTier == tier }
    val pool = tierDrills.ifEmpty { builtInArticulationDrills() }
    val index = ((epochDay % pool.size) + pool.size).toInt() % pool.size
    return pool[index]
  }

  // =========================================================================
  // 18 ETHICAL SOCIAL PSYCHOLOGY TECHNIQUE CARDS
  // =========================================================================
  fun builtInPsychologyDeck(): List<PsychologyTechniqueCard> = listOf(
    PsychologyTechniqueCard(
      id = "psych_tactical_empathy",
      title = "Tactical Empathy & Labeling",
      principleName = "Affect Labeling (Neuroscience of Emotional Naming)",
      category = PsychologyCategory.DE_ESCALATION,
      summary = "Name the other person's unspoken emotion gently using 'It seems like...' or 'It sounds like...' before presenting your point.",
      whyBrainResponds = "Brain imaging shows that hearing an emotion accurately labeled lowers amygdala threat activity and shifts the person from defensive fight-or-flight into rational problem solving.",
      exactPhrasing = "\"It sounds like you put a lot of effort into this and feel frustrated that the timeline shifted.\"",
      microChallenge = "In one conversation today, start your reply with 'It seems like...' or 'It sounds like...' and pause 3 seconds to let them expand.",
      ethicalGuardrail = "Use labeling to genuinely understand—not to mock or diagnose. Spot misuse when someone weaponizes fake empathy ('You're just being overly sensitive') to dismiss valid concerns."
    ),
    PsychologyTechniqueCard(
      id = "psych_mirroring",
      title = "The Last-3-Words Mirror",
      principleName = "Isopraxism & Conversational Mirroring",
      category = PsychologyCategory.RAPPORT_WARMTH,
      summary = "Repeat the last 1–3 key words someone just said with a curious upward tone, then stay silent.",
      whyBrainResponds = "Humans feel deeply understood when their exact wording is echoed back; the gentle pause invites them to reveal the real story beneath the surface without feeling interrogated.",
      exactPhrasing = "Them: \"Work has been completely unsustainable this month.\" -> You: \"Completely unsustainable?\" (pause warmly)",
      microChallenge = "Use one 2–3 word gentle mirror at dinner or in a chat today instead of immediately giving advice.",
      ethicalGuardrail = "Keep curiosity genuine and warm. Spot misuse when someone mimics tone sarcastically to rattle your confidence."
    ),
    PsychologyTechniqueCard(
      id = "psych_ben_franklin",
      title = "The Ben Franklin Effect",
      principleName = "Cognitive Dissonance & Prosocial Consistency",
      category = PsychologyCategory.RAPPORT_WARMTH,
      summary = "Invite someone to do a small, thoughtful favor—like sharing a recommendation or brief advice—to warm a cool or formal relationship.",
      whyBrainResponds = "When someone helps you in a small way, their brain subconsciously concludes, 'I help people I like and respect,' turning indifference into goodwill.",
      exactPhrasing = "\"You have great judgment on local spots—could you recommend a quiet cafe or book you've loved lately?\"",
      microChallenge = "Ask a colleague, neighbor, or classmate for one small piece of advice or a recommendation, and thank them warmly afterward.",
      ethicalGuardrail = "Keep asks genuinely small, respectful of their time, and reciprocate generously. Spot misuse when someone repeatedly extracts large unpaid favors under the guise of flattery."
    ),
    PsychologyTechniqueCard(
      id = "psych_acr",
      title = "Active Constructive Responding",
      principleName = "Capitalization Theory (Positive Psychology)",
      category = PsychologyCategory.RAPPORT_WARMTH,
      summary = "When someone shares good news, celebrate enthusiastically and ask them to relive the best detail—don't pivot to yourself or highlight risks.",
      whyBrainResponds = "Research shows how we respond to good news predicts relationship trust even more strongly than how we handle crises. Celebrating others makes you magnetic.",
      exactPhrasing = "\"That is huge! I'm genuinely thrilled for you—what was the exact moment you realized it worked?\"",
      microChallenge = "The next time a family member or friend shares a small win, ask 2 curious follow-up questions before changing the topic.",
      ethicalGuardrail = "Keep celebration sincere. Watch out for passive-destructive habits like saying 'Nice, wait till I tell you what happened to me!'"
    ),
    PsychologyTechniqueCard(
      id = "psych_strategic_silence",
      title = "The 2-Second Power Pause",
      principleName = "Status Composure & Processing Space",
      category = PsychologyCategory.CALM_AUTHORITY,
      summary = "Pause for two calm breaths before answering a tough question or right after stating a clear boundary.",
      whyBrainResponds = "Rushed speech signals nervousness or plea for approval. A deliberate pause signals self-command, gives your words gravity, and encourages the other person to think.",
      exactPhrasing = "\"I'm not able to take that on this week.\" (Smile calmly. Breathe in for 2 seconds. Do not over-apologize or fill the silence.)",
      microChallenge = "Today, count 'one-thousand-one, one-thousand-two' silently before answering one important question.",
      ethicalGuardrail = "Calm silence is poise; cold stonewalling or silent treatment to punish loved ones is unhealthy. Keep your facial expression warm and open."
    ),
    PsychologyTechniqueCard(
      id = "psych_autonomy_ask",
      title = "Autonomy-Preserving Asks",
      principleName = "BYAF ('But You Are Free') Reactance Reduction",
      category = PsychologyCategory.ETHICAL_INFLUENCE,
      summary = "When making a request or offering advice, explicitly affirm the other person's freedom to choose.",
      whyBrainResponds = "Across 40+ psychology studies, reaffirming autonomy removes psychological reactance (the urge to resist feeling controlled) and nearly doubles voluntary agreement.",
      exactPhrasing = "\"Would you be open to leading the opening slide? Totally up to you—no pressure either way.\"",
      microChallenge = "End one persuasive request today with a calm autonomy phrase like 'Of course, it's completely your call.'",
      ethicalGuardrail = "Only say 'your choice' when you truly respect a 'no.' Spot misuse when manipulative people say 'no pressure' and then guilt-trip you if you decline."
    ),
    PsychologyTechniqueCard(
      id = "psych_steelman",
      title = "Steelmanning Before Disagreeing",
      principleName = "Intellectual Charity & Epistemic Trust",
      category = PsychologyCategory.DE_ESCALATION,
      summary = "Summarize the strongest, fairest version of the other person's argument until they say 'Yes, that's right' before sharing your view.",
      whyBrainResponds = "Once a person knows you truly grasped their smartest point, their ego drops its guard and they become far more willing to weigh your perspective fairly.",
      exactPhrasing = "\"If I'm hearing you right, you want to make sure we don't sacrifice quality just to move fast—did I capture that fairly?\"",
      microChallenge = "In the next disagreement, restate the other person's view better than they did before saying 'Here is one piece I'd love to add.'",
      ethicalGuardrail = "Never twist their words into a caricature ('strawmanning'). Spot misuse when someone summarizes you unfairly to make you look foolish."
    ),
    PsychologyTechniqueCard(
      id = "psych_calibrated_questions",
      title = "Calibrated 'How' & 'What' Questions",
      principleName = "Collaborative Agency Framing",
      category = PsychologyCategory.DE_ESCALATION,
      summary = "Replace accusatory 'Why did you...?' questions with calm problem-solving 'How' and 'What' questions.",
      whyBrainResponds = "'Why' sounds like a courtroom cross-examination and triggers excuses. 'How' and 'What' recruit the other person's creativity to solve the problem beside you.",
      exactPhrasing = "\"What would it take for us to get this wrapped up smoothly by Friday?\" or \"How am I supposed to make that timeline work?\"",
      microChallenge = "Catch yourself before asking 'Why didn't you...?' once today and rewrite it into a calm 'What' or 'How' question.",
      ethicalGuardrail = "Deliver with a genuinely curious, calm voice—not a sarcastic sneer. Spot misuse when 'How' questions are used rhetorically to belittle."
    ),
    PsychologyTechniqueCard(
      id = "psych_name_anchor",
      title = "The Warm Name Anchor",
      principleName = "Cocktail Party Effect & Identity Recognition",
      category = PsychologyCategory.RAPPORT_WARMTH,
      summary = "Learn, remember, and use a person's name warmly at the beginning and end of an interaction—never excessively in the middle.",
      whyBrainResponds = "Hearing one's own name activates unique self-relevance brain networks, instantly signaling attention, dignity, and personal respect.",
      exactPhrasing = "\"It was genuinely great talking with you, Maya—good luck with Thursday's presentation.\"",
      microChallenge = "Remember the name of one service worker, neighbor, or new acquaintance today and use it warmly when thanking them.",
      ethicalGuardrail = "Use names once or twice naturally; overusing someone's name in every sentence feels like a pushy sales script."
    ),
    PsychologyTechniqueCard(
      id = "psych_because_framing",
      title = "The 'Because' Clarity Principle",
      principleName = "Langer's Reason-Giving Compliance Heuristic",
      category = PsychologyCategory.ETHICAL_INFLUENCE,
      summary = "Pair requests, boundaries, or rules with a crisp, honest 1-sentence reason starting with 'because' or 'so that'.",
      whyBrainResponds = "People resist arbitrary commands, even small ones, yet readily cooperate when their brain sees a coherent purpose behind a request.",
      exactPhrasing = "\"Could we switch our shoes to the rack right as we walk in, so the hallway stays safe and effortless to clean?\"",
      microChallenge = "Give one clear, respectful 'so that...' purpose when asking a child, partner, or teammate to do something today.",
      ethicalGuardrail = "Always give truthful, meaningful reasons—never fabricate excuses. Spot misuse when someone uses hollow urgency ('because I said so / act now') to rush you."
    ),
    PsychologyTechniqueCard(
      id = "psych_vocal_downregulation",
      title = "Lower, Slower Voice Anchor",
      principleName = "Emotional Contagion & Co-Regulation",
      category = PsychologyCategory.CALM_AUTHORITY,
      summary = "When someone else speeds up or raises their voice, deliberately drop your volume 10% and slow your cadence 15%.",
      whyBrainResponds = "Mirror neurons pull people toward the steadiest nervous system in the room. Staying composed while others spike instantly marks you as the adult leader in the room.",
      exactPhrasing = "Drop shoulders, exhale gently, speak at a steady unhurried pace: \"Let's pause for ten seconds so I can make sure I hear every piece of this.\"",
      microChallenge = "Notice one tense moment today and consciously lower your pitch and slow your pace by 15%.",
      ethicalGuardrail = "Calmness builds safety; never use artificially quiet speech to condescend or taunt an upset person."
    ),
    PsychologyTechniqueCard(
      id = "psych_pratfall_humility",
      title = "The Authentic Humility Effect",
      principleName = "Pratfall Effect (Competence + Warmth)",
      category = PsychologyCategory.CALM_AUTHORITY,
      summary = "Own small mistakes quickly, cleanly, and without drama or self-bashing—then state the fix.",
      whyBrainResponds = "Highly capable people who openly admit minor missteps become significantly more trusted and likable than people who pretend to be flawless or blame others.",
      exactPhrasing = "\"Good catch—I missed that detail in my earlier email. I'm updating it right now and will resend by 2 PM.\"",
      microChallenge = "Next time you make a small slip, skip excuses completely: own it in one sentence and offer the fix.",
      ethicalGuardrail = "Own errors cleanly without groveling or fishing for reassurance. Spot misuse when someone fakes false humility to evade real accountability."
    ),
    PsychologyTechniqueCard(
      id = "psych_positive_no",
      title = "The Positive-No Frame (Yes–No–Yes)",
      principleName = "William Ury's Principled Boundary Framework",
      category = PsychologyCategory.CALM_AUTHORITY,
      summary = "Protect your boundaries without burning bridges: affirm a core value (Yes), state the clear limit (No), and offer a respectful alternative (Yes).",
      whyBrainResponds = "Leading with shared values prevents the other person from feeling personally rejected, making your firm 'no' easier to respect.",
      exactPhrasing = "\"I care deeply about helping this team succeed (Yes). I can't take on the Saturday shift this week (No). I can review the checklist Friday afternoon so it's ready to roll (Yes).\"",
      microChallenge = "Draft or deliver one clear Yes–No–Yes boundary this week instead of saying a resentful 'maybe.'",
      ethicalGuardrail = "Keep the middle 'No' unmistakably clear—don't blur it into a vague maybe."
    ),
    PsychologyTechniqueCard(
      id = "psych_reciprocity_value",
      title = "Generous Value First",
      principleName = "Ethical Reciprocity & Social Capital",
      category = PsychologyCategory.ETHICAL_INFLUENCE,
      summary = "Offer specific appreciation, a helpful introduction, or useful insight with zero strings attached long before you ever need anything.",
      whyBrainResponds = "Humans naturally keep an emotional ledger of goodwill. Being known as a giver makes people eager to advocate for you when it counts.",
      exactPhrasing = "\"I read this short guide and immediately thought of the project you mentioned—sharing in case it saves you an hour.\"",
      microChallenge = "Send one thoughtful, zero-strings-attached note of appreciation or a helpful resource to someone in your Relationships list today.",
      ethicalGuardrail = "Give because you genuinely want them to win—never as a hidden debt trap. Spot misuse when someone gives unsolicited gifts to demand unfair favors."
    ),
    PsychologyTechniqueCard(
      id = "psych_spotlight_shift",
      title = "High-Status Spotlight Shifting",
      principleName = "Generous Status Signaling & Attribution",
      category = PsychologyCategory.CALM_AUTHORITY,
      summary = "Give public credit loudly and specifically to others, while handling critiques privately and constructively.",
      whyBrainResponds = "Insecure people hoard credit; true leaders elevate others. Sharing the spotlight paradoxically increases *your* perceived authority and earns fierce loyalty.",
      exactPhrasing = "\"Before we wrap up, I want to highlight that Jordan spotted the root issue early and saved us hours.\"",
      microChallenge = "Publicly praise one family member or teammate for a specific effort—not just the result—within the next 24 hours.",
      ethicalGuardrail = "Keep praise concrete and truthful; vague flattery rings hollow."
    ),
    PsychologyTechniqueCard(
      id = "psych_future_pacing",
      title = "Shared Future-Pacing",
      principleName = "Prospective Mental Simulation",
      category = PsychologyCategory.ETHICAL_INFLUENCE,
      summary = "Help listeners vividly picture the positive outcome you are building together before diving into logistics.",
      whyBrainResponds = "When people mentally simulate a desirable future, motivation rises naturally and small obstacles feel worth solving together.",
      exactPhrasing = "\"Imagine walking downstairs on Monday morning with every backpack packed and zero rushing—here's the 10-minute Sunday habit that gets us there.\"",
      microChallenge = "Start one family or work proposal by painting a clear 1-sentence picture of the shared win.",
      ethicalGuardrail = "Paint realistic, honest outcomes—never exaggerate promises to lure people in."
    ),
    PsychologyTechniqueCard(
      id = "psych_fair_options",
      title = "Two Fair Options (Choice Architecture)",
      principleName = "Bounded Autonomy & Decision Ease",
      category = PsychologyCategory.ETHICAL_INFLUENCE,
      summary = "Instead of issuing a command or leaving an open-ended void, offer two genuinely respectful options that both move things forward.",
      whyBrainResponds = "Choice turns resistance into ownership—especially with kids, teens, and busy colleagues—while preventing decision fatigue.",
      exactPhrasing = "\"Would you rather tackle math right after a 15-minute snack, or right after dinner while I sit nearby?\"",
      microChallenge = "Replace one command today with two clear, fair options you are both happy with.",
      ethicalGuardrail = "Both options must be genuinely respectful and acceptable—avoid fake traps where one option is a punishment."
    ),
    PsychologyTechniqueCard(
      id = "psych_precommitment",
      title = "The Shared Standard Agreement",
      principleName = "Consistency & Principled Commitment",
      category = PsychologyCategory.DE_ESCALATION,
      summary = "Establish shared values during calm moments ('In our home we speak respectfully even when upset') so tough talks appeal to the shared standard, not personal blame.",
      whyBrainResponds = "People resist feeling attacked personally, but strongly desire to live up to standards they helped co-author.",
      exactPhrasing = "\"We both agreed we want honest, respectful talks even when we disagree—can we reset for 30 seconds and come back to that?\"",
      microChallenge = "Co-create one short family communication rule at dinner this week that everyone—parents included—agrees to follow.",
      ethicalGuardrail = "Hold yourself to the exact same standard first; hypocrisy destroys trust faster than anything else."
    )
  )

  // =========================================================================
  // 18 LESSONS (6 PILLARS × 3 AGE TIERS)
  // =========================================================================
  fun builtInLessons(): List<CommunicationLessonModule> = listOf(
    // --- PILLAR 1: ARTICULATION & STORYTELLING ---
    CommunicationLessonModule(
      id = "les_art_explorers",
      pillar = CommunicationPillar.ARTICULATION_STORYTELLING,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Clear Voice, Brave Words & 3-Step Stories",
      subtitle = "Speak so everyone hears you the first time",
      estimatedMinutes = 4,
      coreConcept = "Great speakers look at their listener, finish each word clearly, and tell stories in 3 fun beats: Beginning (Who & Where), Middle (What happened!), and Ending (How it worked out).",
      keyPrinciples = listOf(
        "Eyes up, chin level, and speak loud enough to reach the person across the table.",
        "Take a calm breath instead of saying 'um, like, wait' when thinking.",
        "Use a 3-beat story: First -> Then -> Finally."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Um, like, he took the thing and it was bad.", "At recess, Leo grabbed the ball before my turn, and I felt upset.", "Specific words help adults and friends understand immediately."),
        PhrasingSwap("I dunno... maybe...", "Give me two seconds to think—I'd like to choose the blue game.", "Asking for thinking time sounds confident and grown-up.")
      ),
      scenarioPrompt = "Your teacher asks what happened during group art time, and you feel nervous.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Mumble quickly while staring at your shoes.", "Mumbling makes it hard for others to understand your great ideas.", false),
        CommunicationScenarioChoice("Take one calm breath, look up, and explain in 3 short sentences.", "Awesome! Calm breathing and eye contact make people listen right away.", true),
        CommunicationScenarioChoice("Talk super fast without pausing.", "Slowing down slightly makes your voice sound steady and clear.", false)
      ),
      tryTodayAction = "At dinner tonight, tell one 3-beat story about your day using First -> Then -> Finally.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What is the best thing to do when you forget your next word while speaking?",
          options = listOf("Say 'um, like' ten times", "Pause silently for 2 seconds and breathe", "Stop talking and run away", "Whisper so nobody hears"),
          correctIndex = 1,
          explanation = "A calm 2-second breath makes you sound thoughtful and confident."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_art_ambassadors",
      pillar = CommunicationPillar.ARTICULATION_STORYTELLING,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "The PREP Framework & Dropping Filler Words",
      subtitle = "Sound sharp in class, interviews & friend groups",
      estimatedMinutes = 5,
      coreConcept = "Articulate people organize thoughts before speaking using PREP: Point (state your main answer first), Reason (one clear why), Example (a real detail), Point (wrap crisply).",
      keyPrinciples = listOf(
        "Answer with your headline first instead of rambling toward it.",
        "Replace 'like / basically / kinda / literally' with crisp half-second pauses.",
        "Swap vague adjectives ('good, bad, weird') for vivid words ('reliable, frustrating, unexpected')."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("I kind of think maybe we should sort of pick Friday?", "Let's lock in Friday—everyone's schedule is open and we'll have time to prep.", "Dropping hedge words ('kind of, maybe, sort of') makes your voice respected."),
        PhrasingSwap("The presentation was really good.", "The presentation was clear, well-paced, and backed by solid data.", "Precise vocabulary elevates how people perceive your thinking.")
      ),
      scenarioPrompt = "A teacher or coach asks why your team chose a specific strategy.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Give a 2-minute backstory before reaching your point.", "Listeners lose the thread when the headline comes last.", false),
        CommunicationScenarioChoice("Lead with your Point, give one Reason, share one Example, and finish cleanly.", "Textbook PREP! Short, persuasive, and memorable.", true),
        CommunicationScenarioChoice("Shrug and say 'I dunno, it just felt right.'", "Even a simple clear reason builds instant credibility.", false)
      ),
      tryTodayAction = "Answer one question today using Point -> Reason -> Example in under 30 seconds with zero 'um' or 'like'.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "In the PREP speaking framework, what comes FIRST?",
          options = listOf("Long background story", "Your clear main Point", "An apology for speaking", "Every tiny detail"),
          correctIndex = 1,
          explanation = "Leading with your clear Point immediately anchors your listener's attention."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_art_adults",
      pillar = CommunicationPillar.ARTICULATION_STORYTELLING,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "Executive Clarity, Cadence & Story Arcs",
      subtitle = "Command attention with precision, rhythm & brevity",
      estimatedMinutes = 6,
      coreConcept = "Articulation is the union of structured thinking and deliberate vocal delivery. Lead with the bottom line (BLUF), use concrete verbs, pause at punctuation, and end sentences with a grounded downward inflection.",
      keyPrinciples = listOf(
        "Bottom Line Up Front (BLUF): headline first, three supporting pillars max.",
        "Downward vocal inflection at the end of statements—avoid accidental uptalk that turns decisions into questions.",
        "Storytelling Triad: Context (where we stood) -> Complication (what shifted) -> Resolution (what we did & learned)."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Sorry to bother you, I just wanted to check if maybe we could talk?", "Do you have ten minutes at 2 PM to align on the Q3 schedule?", "Respectful directness saves time and radiates calm executive poise."),
        PhrasingSwap("There were a lot of things going on so it got delayed.", "Two supplier delays pushed delivery by 48 hours; here is our recovery plan.", "Owning clear facts with a next step inspires immediate confidence.")
      ),
      scenarioPrompt = "You have 60 seconds in a leadership or community meeting to propose a new initiative.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Read every background detail off your notes without pausing.", "Information overload blurs your core recommendation.", false),
        CommunicationScenarioChoice("State the 1-sentence recommendation, 2 measurable benefits, and the exact next decision needed.", "Crisp, persuasive, and easy for busy leaders to say yes to.", true),
        CommunicationScenarioChoice("Soften every claim with 'just', 'hopefully', and 'sorry'.", "Excessive hedging weakens an otherwise strong proposal.", false)
      ),
      tryTodayAction = "Before sending your next important email or voice note, cut 25% of filler words and put the ask in sentence one.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why does ending key statements with a calm downward vocal inflection matter?",
          options = listOf("It sounds louder", "It signals conviction and clarity instead of seeking permission", "It makes you talk faster", "It hides nervousness by rushing"),
          correctIndex = 1,
          explanation = "Downward inflection communicates grounded certainty without sounding aggressive."
        )
      )
    ),

    // --- PILLAR 2: ACTIVE LISTENING & SOCIAL CUES ---
    CommunicationLessonModule(
      id = "les_list_explorers",
      pillar = CommunicationPillar.LISTENING_EMPATHY,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Whole-Body Listening & Emotion Detective",
      subtitle = "Make friends feel super heard and valued",
      estimatedMinutes = 4,
      coreConcept = "Real listening uses more than ears—it uses calm eyes, turned shoulders, quiet hands, and noticing how a friend's face and voice feel before you jump in.",
      keyPrinciples = listOf(
        "Face the speaker and let them finish their whole sentence before replying.",
        "Look for clue words and facial expressions: excited, left out, nervous, proud.",
        "Ask one caring question like 'What happened next?' or 'How did that make you feel?'"
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Oh cool—anyway look at MY toy!", "Whoa, you built that all by yourself? Which part was the hardest?", "Celebrating their moment first makes you a magnet for great friendships.")
      ),
      scenarioPrompt = "Your sibling or friend comes home looking quiet with slumped shoulders.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Say 'Stop being grumpy and play with me!'", "Pushing when someone is hurting makes them pull away.", false),
        CommunicationScenarioChoice("Sit near them gently and ask, 'You look a little tired—want to talk or just hang out?'", "Wonderful empathy! Reading body cues builds deep trust.", true)
      ),
      tryTodayAction = "Play 'Echo Back' once today: repeat one thing a family member said before adding your own thought.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What is the biggest clue that a friend wants you to just listen right now?",
          options = listOf("They sigh, look down, and speak quietly", "They laugh loudly", "They run outside", "They shout for joy"),
          correctIndex = 0,
          explanation = "Quiet voice and downcast posture are classic social cues for gentle empathy."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_list_ambassadors",
      pillar = CommunicationPillar.LISTENING_EMPATHY,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "Deep Presence, Reading the Room & Curiosity",
      subtitle = "Become the person everyone loves talking to",
      estimatedMinutes = 5,
      coreConcept = "Most people wait for their turn to speak. When you put your phone face-down, notice energy shifts, and ask open 'What/How' questions, people experience rare genuine presence.",
      keyPrinciples = listOf(
        "Phone away, open posture: undivided attention is the highest modern compliment.",
        "Read subtext: notice mismatches between words ('I'm fine') and tone/posture.",
        "Ask 'Do you want to vent, brainstorm, or be distracted right now?'"
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Don't worry about it, you'll be fine.", "That sounds genuinely stressful—do you want to vent or think through options together?", "Validating first makes your support 10x more comforting.")
      ),
      scenarioPrompt = "A friend says 'Whatever, it doesn't matter' while crossing their arms and looking away.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Take 'whatever' literally and change the subject to memes.", "Missing the emotional cue leaves them feeling unseen.", false),
        CommunicationScenarioChoice("Soften your tone: 'It seems like it actually mattered a lot to you—I'm here if you want to talk.'", "High emotional intelligence! You read the nonverbal cue respectfully.", true)
      ),
      tryTodayAction = "Put your phone completely out of sight during one 10-minute conversation today and ask 3 curious questions.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What powerful question prevents giving unwanted advice to a stressed friend?",
          options = listOf("Why did you mess up?", "Do you want to vent or problem-solve right now?", "Can I tell you my story?", "Are you overreacting?"),
          correctIndex = 1,
          explanation = "Asking what kind of support they need respects their agency and deepens trust."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_list_adults",
      pillar = CommunicationPillar.LISTENING_EMPATHY,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "Level-3 Listening, Subtext & Emotional Calibration",
      subtitle = "Hear what is said—and what isn't being said",
      estimatedMinutes = 6,
      coreConcept = "Level-1 listening focuses on yourself; Level-2 focuses on their words; Level-3 listens to tone, pacing, unspoken concerns, and core values beneath the words.",
      keyPrinciples = listOf(
        "Listen for the unspoken need (security, recognition, fairness, autonomy).",
        "Summarize back in fresher, sharper words than they used so they think 'They really get me.'",
        "Watch congruence: when words say 'yes' slowly with tension, gently invite honesty."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Great, so we're all agreed then!", "I noticed a slight hesitation when we talked about Friday—what risk are you seeing that we should address now?", "Inviting quiet objections early prevents silent resentment later.")
      ),
      scenarioPrompt = "During a family or team decision, one key person goes unusually quiet after a proposal.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Assume silence means agreement and move on quickly.", "Silent disagreement almost always resurfaces as passive resistance.", false),
        CommunicationScenarioChoice("Warmly invite them in: 'I value your read on this—what's your honest take so far?'", "Masterful leadership and social awareness.", true)
      ),
      tryTodayAction = "In one meeting or family talk today, reflect back the other person's core concern before offering your opinion.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What defines Level-3 listening?",
          options = listOf("Rehearsing your rebuttal silently", "Tracking words, tone, posture, and unspoken needs", "Finishing other people's sentences", "Taking verbatim notes without eye contact"),
          correctIndex = 1,
          explanation = "Level-3 listening reads both explicit content and emotional subtext."
        )
      )
    ),

    // --- PILLAR 3: RESPECT, BOUNDARIES & CALM AUTHORITY ---
    CommunicationLessonModule(
      id = "les_res_explorers",
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Kind & Firm: Saying No Without Being Mean",
      subtitle = "Stand up for yourself with calm superpower voice",
      estimatedMinutes = 4,
      coreConcept = "You can be super kind AND super strong at the same time. Use a calm, steady voice—no yelling and no whining—to tell people what is okay and not okay.",
      keyPrinciples = listOf(
        "Stand tall with relaxed shoulders and look at the person.",
        "Use 'I' statements: 'I don't like being teased. Please stop.'",
        "Walk away calmly to a safe adult if someone ignores your clear boundary."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("STOP IT YOU MEANIE! (yelling)", "I don't like that. Please stop so we can keep playing.", "Calm strength earns respect faster than shouting.")
      ),
      scenarioPrompt = "A classmate keeps grabbing your pencil case even though you asked them not to.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Say nothing and feel sad inside.", "Your boundaries deserve a clear, calm voice.", false),
        CommunicationScenarioChoice("Look at them calmly and say: 'That's mine—please put it back on my desk.'", "Brave, respectful, and crystal clear!", true)
      ),
      tryTodayAction = "Practice saying 'No thank you, I'd rather not' in the mirror with tall posture and a calm smile.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Which voice earns the most respect when setting a boundary?",
          options = listOf("Screaming loudly", "Whispering nervously", "Steady, calm, and clear", "Teasing them back"),
          correctIndex = 2,
          explanation = "A steady, calm voice shows self-control and confidence."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_res_ambassadors",
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "Calm Authority, Peer Pressure & Quiet Confidence",
      subtitle = "Command respect without ever needing to bully or people-please",
      estimatedMinutes = 5,
      coreConcept = "Respect is earned when your words match your actions and you never trade your standards to fit in. Calm refusal without over-explaining is one of the highest-status social skills.",
      keyPrinciples = listOf(
        "Never JADE (Justify, Argue, Defend, Explain excessively) when declining peer pressure.",
        "Keep humor light and grounded: 'Not my thing, you guys go ahead.'",
        "Self-respect shows in punctuality, keeping promises, and how you treat people who can do nothing for you."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Um sorry I can't because my parents are super strict and I'd get in trouble...", "Nah, I'm good—not really my scene. Catch you tomorrow!", "Owning your own choice radiates maturity and commands peer respect.")
      ),
      scenarioPrompt = "Friends joke around pressuring you to mock another student in a group chat.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Join in slightly so they don't think you're awkward.", "Trading integrity for approval erodes self-respect and real trust.", false),
        CommunicationScenarioChoice("Keep it calm and firm: 'Come on, let's not do that—not cool.' and pivot the chat.", "Quiet courage! One calm voice often shifts the entire group.", true)
      ),
      tryTodayAction = "Say 'no' cleanly once this week without inventing an excuse—just kind, direct honesty.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why does over-explaining a 'no' often invite more pressure?",
          options = listOf("People love long stories", "Every extra excuse gives pushy people a detail to argue against", "It sounds too formal", "It ends the talk too fast"),
          correctIndex = 1,
          explanation = "Short, warm, direct boundaries are much harder to argue with and earn more respect."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_res_adults",
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "Commanding Quiet Respect & Non-Defensive Boundaries",
      subtitle = "Warmth + Strength: the twin pillars of gravitas",
      estimatedMinutes = 6,
      coreConcept = "Social psychology shows people size up leaders on two axes: Warmth (trust/goodwill) and Competence/Strength (boundaries/composure). High warmth without boundaries invites burnout; high strength without warmth feels cold. True gravitas blends both.",
      keyPrinciples = listOf(
        "State boundaries as calm facts about what *you* will do, not threats trying to control others.",
        "Keep emotional reactivity low—whoever stays grounded sets the emotional thermostat of the room.",
        "Follow through 100% of the time: reliability is the bedrock of respect."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("You NEVER respect my time and always dump work on me!", "I'm at full capacity today; if this is priority one, which current item should we move to Thursday?", "Calm trade-off framing earns instant executive respect.")
      ),
      scenarioPrompt = "Someone makes a subtly condescending remark toward you in front of a group.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Snap back angrily and escalate the room's tension.", "Losing composure hands them control of the moment.", false),
        CommunicationScenarioChoice("Pause 2 seconds, hold steady eye contact, and ask calmly: 'What did you mean by that?'", "Extraordinary poise! Calm curiosity exposes rudeness without losing dignity.", true)
      ),
      tryTodayAction = "Practice the 2-second pause + calm eye contact whenever interrupted or challenged today.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What two qualities combine to create lasting respect and gravitas?",
          options = listOf("Volume and speed", "High warmth paired with clear strength/boundaries", "Agreeing with everyone", "Talking more than anyone else"),
          correctIndex = 1,
          explanation = "Warmth builds trust while clear boundaries build respect."
        )
      )
    ),

    // --- PILLAR 4: ETHICAL LEADERSHIP & INFLUENCE ---
    CommunicationLessonModule(
      id = "les_lead_explorers",
      pillar = CommunicationPillar.ETHICAL_LEADERSHIP,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Helper Leader: Lifting Everyone Up",
      subtitle = "Real leaders don't boss—they invite and include",
      estimatedMinutes = 4,
      coreConcept = "A bossy kid pushes others around; a true leader notices who is left out, goes first when something is hard, and cheers when teammates succeed.",
      keyPrinciples = listOf(
        "Lead by doing the right thing first—like cleaning up without being asked.",
        "Include the quiet kid: 'Hey, want to be on our team?'",
        "Share the credit when your team wins."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Do what I say because I'm the boss!", "Let's split the jobs—I'll build the base, who wants to design the roof?", "Inviting teamwork makes everyone want to follow your lead.")
      ),
      scenarioPrompt = "Your group game gets chaotic because everyone is arguing over rules.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Shout louder than everyone else.", "Shouting adds more chaos.", false),
        CommunicationScenarioChoice("Clap calmly and say: 'Let's take 10 seconds, pick two fair rules, and start fresh!'", "Natural ethical leadership!", true)
      ),
      tryTodayAction = "Notice one chore or teammate task today and jump in to help without waiting to be asked.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What makes a great kid leader different from a bossy kid?",
          options = listOf("Leaders always go first in line", "Leaders include others, help first, and stay fair", "Leaders never listen", "Leaders win every argument"),
          correctIndex = 1,
          explanation = "Ethical leaders earn trust through fairness, courage, and kindness."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_lead_ambassadors",
      pillar = CommunicationPillar.ETHICAL_LEADERSHIP,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "Inspiring Influence Without Title or Ego",
      subtitle = "Lead projects, clubs & friend circles through character",
      estimatedMinutes = 5,
      coreConcept = "You don't need a captain's badge to lead. Influence flows to whoever clarifies the goal, stays dependable under pressure, and makes everyone around them feel sharper.",
      keyPrinciples = listOf(
        "Take extreme ownership of mistakes; pass credit to teammates.",
        "Speak well of people behind their backs—gossip destroys trust instantly.",
        "Turn vague group chats into crisp action: 'I'll draft part 1 by 5 PM—Sam, good with part 2?'"
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Nobody in this group ever does anything!", "Let's divide this into 3 clean 15-minute pieces—I'll start on the intro tonight. Which piece fits your schedule best?", "Constructive clarity rallies people far better than complaining.")
      ),
      scenarioPrompt = "A school project is stalled and teammates are blaming each other.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Complain to another friend group about your lazy teammates.", "Venting behind backs damages your reputation as a leader.", false),
        CommunicationScenarioChoice("Reset focus: 'Let's drop the blame—here's the 3 things left to finish by Thursday. I'll take the toughest one.'", "Magnetic leadership! Stepping up calmly motivates the entire team.", true)
      ),
      tryTodayAction = "Give one specific, behind-the-back compliment about someone in your school, team, or family today.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "How does speaking well of people when they aren't in the room build leadership respect?",
          options = listOf("It makes you seem gullible", "Listeners immediately trust that you protect their dignity too", "It stops all conflict forever", "It has no effect"),
          correctIndex = 1,
          explanation = "Zero-gossip integrity proves you are safe, trustworthy, and high-character."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_lead_adults",
      pillar = CommunicationPillar.ETHICAL_LEADERSHIP,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "Ethical Leadership: Clarity, Dignity & Standards",
      subtitle = "Hold high standards while treating every person with deep respect",
      estimatedMinutes = 6,
      coreConcept = "Great leaders combine uncompromising standards with deep human care. They clarify the 'why', delegate ownership instead of micromanaging, and model the calm integrity they ask of their home and team.",
      keyPrinciples = listOf(
        "Clarity is kindness: vague expectations breed anxiety and disappointment.",
        "Praise in public with specificity; coach in private with curiosity.",
        "Decide transparently, listen deeply before deciding, and own the outcome cleanly."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Just do a better job next time, okay?", "Here is what worked really well, and here is the exact bar we're aiming for next time—what support do you need to hit it?", "Clear standards plus genuine support unlock peak performance.")
      ),
      scenarioPrompt = "A team member or older child missed a commitment they promised to handle.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Take it over silently while fuming with resentment.", "Rescuing silently breeds resentment and prevents growth.", false),
        CommunicationScenarioChoice("Meet privately: 'We agreed on Tuesday at 5 PM. What got in the way, and how do we rebuild a reliable plan?'", "Respectful accountability—firm on standards, dignified toward the person.", true)
      ),
      tryTodayAction = "Clarify one shared expectation in your home or work with warmth and precision before friction arises.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why is 'clarity is kindness' a core rule of ethical leadership?",
          options = listOf("It lets you talk less", "People thrive when they know exact expectations and don't have to guess", "It avoids ever giving feedback", "It removes accountability"),
          correctIndex = 1,
          explanation = "Clear, respectful expectations protect dignity and eliminate guesswork."
        )
      )
    ),

    // --- PILLAR 5: PRACTICAL SOCIAL PSYCHOLOGY ---
    CommunicationLessonModule(
      id = "les_psy_explorers",
      pillar = CommunicationPillar.SOCIAL_PSYCHOLOGY,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Kindness Superpowers: Names, Smiles & Teamwork",
      subtitle = "Fun brain tricks that help people feel happy around you",
      estimatedMinutes = 4,
      coreConcept = "Our brains love feeling noticed and respected! Remembering names, giving real compliments about effort, and asking for small teamwork help make friendships blossom fast.",
      keyPrinciples = listOf(
        "A warm smile and using someone's name lights up their brain right away.",
        "Notice effort ('You practiced so hard on that drawing!')—not just luck.",
        "Spot unfair tricks: real friends never dare you to hide things or hurt someone."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("Hey you, pass the markers.", "Hey Maya, could you hand me the green marker please? Thanks!", "Using names warmly makes everyone enjoy helping you.")
      ),
      scenarioPrompt = "A new kid joins your class or neighborhood park and looks shy.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Wait for them to walk up to you first.", "Shy people feel relieved when someone makes the warm first move.", false),
        CommunicationScenarioChoice("Smile, say your name, ask theirs, and invite them to help with a fun job.", "You just used the Name Anchor and Ben Franklin teamwork boost!", true)
      ),
      tryTodayAction = "Give two specific effort compliments today using the person's name.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why do people feel extra warm when you ask for a small friendly favor like picking a game?",
          options = listOf("It shows you value their taste and trust them", "They have to obey", "It wastes time", "It tricks them"),
          correctIndex = 0,
          explanation = "Small teamwork asks signal respect and spark natural friendship."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_psy_ambassadors",
      pillar = CommunicationPillar.SOCIAL_PSYCHOLOGY,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "Ethical Persuasion & Spotting Manipulation",
      subtitle = "Build real charisma—and never fall for toxic social traps",
      estimatedMinutes = 5,
      coreConcept = "Ethical persuasion helps people see genuine value while keeping their free choice. Manipulation uses guilt, fake urgency, or flattery to strip away choice. Learning psychology gives you both charisma and armor.",
      keyPrinciples = listOf(
        "Give people freedom ('No pressure, totally up to you')—it lowers defensiveness instantly.",
        "Celebrate others' wins genuinely (Active Constructive Responding).",
        "Manipulation Red Flags: guilt-tripping, love-bombing, manufactured urgency, or isolating you from family."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("If you were a real friend you'd come with us right now!", "We'd love to have you join us Saturday—totally your call if you need to rest.", "Real influence respects autonomy; guilt-tripping is manipulation.")
      ),
      scenarioPrompt = "Someone you barely know showers you with extreme flattery right before asking you to break a rule for them.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Agree right away because they seemed so nice.", "Sudden over-the-top flattery before a risky ask is a classic manipulation cue.", false),
        CommunicationScenarioChoice("Pause, notice the flattery-plus-ask pattern, and decline calmly without guilt.", "Sharp psychological radar! You protected your integrity with grace.", true)
      ),
      tryTodayAction = "Pick one card from the Psychology Deck today and complete its 24-hour real-world micro-challenge.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What is the biggest difference between ethical persuasion and manipulation?",
          options = listOf("Tone of voice only", "Ethical persuasion respects truth and the other person's free choice", "Persuasion uses bigger words", "There is no difference"),
          correctIndex = 1,
          explanation = "Ethical influence preserves honesty, dignity, and genuine freedom to say no."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_psy_adults",
      pillar = CommunicationPillar.SOCIAL_PSYCHOLOGY,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "High-Trust Influence: Framing, Reciprocity & Composure",
      subtitle = "Master the ethical psychology that moves hearts and decisions",
      estimatedMinutes = 6,
      coreConcept = "People decide emotionally first and justify logically second. Ethical influencers align both: warm rapport, transparent 'because' reasoning, autonomy-preserving options, and calm emotional composure.",
      keyPrinciples = listOf(
        "Pre-suasion: establish shared values and calm rapport *before* presenting a proposal.",
        "Offer two fair choices rather than a rigid ultimatum to reduce reactance.",
        "Defend against dark patterns (false scarcity, shifting goalposts, DARVO) by slowing the tempo and naming the pattern calmly."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("You have to sign off on this right now or everything breaks.", "Here are two realistic paths to hit our Friday launch—Option A protects budget, Option B accelerates delivery. Which aligns best with your goals?", "Structured options make decision-makers feel empowered and respect your leadership.")
      ),
      scenarioPrompt = "A stakeholder is skeptical of your idea because of a past disappointment.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Push harder with 20 slides of statistics while ignoring their skepticism.", "Logic alone rarely overcomes unspoken emotional caution.", false),
        CommunicationScenarioChoice("Label their caution first ('It seems like last year's rollout left real concerns'), steelman their risk, then propose a low-risk pilot.", "Master-class ethical social psychology!", true)
      ),
      tryTodayAction = "Apply Tactical Empathy + Two Fair Options in one real decision today.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why should you surface a listener's unspoken concern *before* pitching your solution?",
          options = listOf("It wastes their time", "Naming concerns lowers threat defense and proves you aren't hiding risks", "It makes your idea look weak", "It ends the conversation"),
          correctIndex = 1,
          explanation = "Acknowledging real risks upfront creates instant credibility and psychological safety."
        )
      )
    ),

    // --- PILLAR 6: CONFLICT, NEGOTIATION & TOUGH TALKS ---
    CommunicationLessonModule(
      id = "les_con_explorers",
      pillar = CommunicationPillar.CONFLICT_NEGOTIATION,
      ageTier = CommunicationAgeTier.EXPLORERS,
      title = "Cool Down, Take Turns & Fair Trades",
      subtitle = "Solve fights with friends or siblings without blowing up",
      estimatedMinutes = 4,
      coreConcept = "When anger gets hot, our thinking brain goes offline. Cool down with 3 slow belly breaths first, say what happened calmly, and look for a fair trade where both kids win.",
      keyPrinciples = listOf(
        "Step 1: Pause and take 3 slow breaths before speaking.",
        "Step 2: Use 'I feel ___ when ___ because ___' without name-calling.",
        "Step 3: Suggest a fair trade (timer turns, rock-paper-scissors, or combining games)."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("You're a hog! Give me the controller NOW!", "I feel frustrated when turns go long. Let's set a 10-minute timer so we both get fair turns.", "Fair solutions stop fights fast and earn respect from adults and siblings.")
      ),
      scenarioPrompt = "You and your sibling both want the exact same seat or game right now.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Grab it first and yell that you called it.", "Grabbing escalates into a big fight where nobody wins.", false),
        CommunicationScenarioChoice("Suggest: 'Let's flip a coin for who goes first today, and the other person automatically gets first pick tomorrow.'", "Genius win-win negotiation!", true)
      ),
      tryTodayAction = "Next time a disagreement starts, pause for 3 slow breaths and propose one fair trade.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What is Step 1 when you feel super angry during an argument?",
          options = listOf("Shout your point right away", "Take 3 slow breaths to cool down", "Blame someone else", "Throw your hands up"),
          correctIndex = 1,
          explanation = "Cooling your body down brings your smart problem-solving brain back online."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_con_ambassadors",
      pillar = CommunicationPillar.CONFLICT_NEGOTIATION,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      title = "De-Escalation & Win-Win Negotiation",
      subtitle = "Turn tense arguments with parents, teachers or peers into solutions",
      estimatedMinutes = 5,
      coreConcept = "In tough talks, attack the *problem*, never the *person*. Show you understand the other person's priority first, then propose a responsible deal that earns trust.",
      keyPrinciples = listOf(
        "Lower your voice and slow down when the other side speeds up.",
        "Acknowledge their legitimate concern first (e.g., safety, grades, fairness).",
        "Negotiate with proof and trade-offs: 'If I hit X consistently for 2 weeks, could we revisit Y?'"
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("That's so unfair, you never let me do anything!", "I understand you want to be sure I'm safe and caught up on schoolwork. If I finish my assignments by 6 PM and text when I arrive, could we try a 10 PM curfew this Friday?", "Mature negotiation wins dramatically more yeses than arguing.")
      ),
      scenarioPrompt = "You disagree with a grade or rule from a teacher or parent.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Roll your eyes and argue defensively in front of everyone.", "Public defensiveness makes people dig in harder.", false),
        CommunicationScenarioChoice("Ask for 3 minutes privately: 'Could you help me understand how you graded section 2 so I can improve—and look at one detail I think I answered?'", "Respectful, strategic, and almost always gets a fair hearing.", true)
      ),
      tryTodayAction = "Draft one upcoming request or tough talk inside the Talk Planner tab using the 5-step script.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "What makes parents, teachers, or coaches far more open to negotiating with you?",
          options = listOf("Complaining loudly", "Showing you understand their main concern and offering a trustworthy trade-off", "Comparing them to other people", "Waiting until the last minute"),
          correctIndex = 1,
          explanation = "Addressing their core concern proves maturity and invites win-win flexibility."
        )
      )
    ),
    CommunicationLessonModule(
      id = "les_con_adults",
      pillar = CommunicationPillar.CONFLICT_NEGOTIATION,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      title = "High-Stakes Tough Talks & Principled Negotiation",
      subtitle = "Navigate conflict with dignity, clarity & lasting repair",
      estimatedMinutes = 6,
      coreConcept = "Tough conversations go sideways when people confuse *intent* with *impact* or swing between silence and aggression. Use the 5-Step Diplomatic Arc: Grounded Intent -> Respectful Opening -> Objective Observation -> Clear Boundary/Proposal -> Calm De-Escalation.",
      keyPrinciples = listOf(
        "Separate the person from the problem: 'It's us versus the issue, not me versus you.'",
        "Anchor on observable facts rather than mind-reading motives ('When X happened' vs 'You don't care').",
        "If heat spikes above 7/10, call a dignified 20-minute reset with a guaranteed return time."
      ),
      phrasingSwaps = listOf(
        PhrasingSwap("You always undermine me and never listen!", "In yesterday's discussion, when the plan changed before we aligned, I felt blindsided. I want us to present a united front—can we agree to align privately before changing course?", "Fact-based, non-blaming clarity invites repair instead of trench warfare.")
      ),
      scenarioPrompt = "A tough conversation with a family member or colleague starts heating up and drifting off-topic.",
      scenarioChoices = listOf(
        CommunicationScenarioChoice("Bring up three old grievances from last year to prove your point.", "Kitchen-sinking past grievances guarantees escalation.", false),
        CommunicationScenarioChoice("Calmly anchor: 'I care too much about our relationship to let this turn into a fight. Let's stay on today's issue, or take 15 minutes to reset and come back calm.'", "Diplomatic mastery—protects both truth and relationship.", true)
      ),
      tryTodayAction = "Use the Talk Planner linked to a real contact in Relationships to prepare your next important conversation.",
      quizQuestions = listOf(
        CommunicationQuizQuestion(
          question = "Why is naming a specific return time critical when taking a timeout during heated conflict?",
          options = listOf("It proves who won", "It reassures the other person you are resetting to repair, not abandoning or stonewalling them", "It avoids solving the issue", "It sets a rigid rule"),
          correctIndex = 1,
          explanation = "A promised return time transforms a pause from stonewalling into healthy emotional regulation."
        )
      )
    )
  )

  // =========================================================================
  // 12 DAILY ARTICULATION, VOCABULARY & SPEAKING DRILLS
  // =========================================================================
  fun builtInArticulationDrills(): List<ArticulationDrill> = listOf(
    ArticulationDrill(
      id = "drill_adult_zero_filler",
      title = "Zero-Filler 45-Second Briefing",
      focusTag = "Eliminate 'Um / Like'",
      durationSeconds = 45,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      prompt = "Explain one project, goal, or idea you care about for 45 seconds. Whenever your mind searches for the next word, close your mouth and hold a 1-second silent pause instead of saying 'um', 'uh', or 'like'.",
      coachingCues = listOf("Start with your 1-sentence headline.", "Pause silently at every period.", "Land the final sentence with a calm downward tone."),
      spokenCueText = "Begin your 45 second zero-filler briefing. Lead with your headline, breathe calmly instead of saying um, and finish with steady authority.",
      wordUpgradePairs = listOf(
        PhrasingSwap("sort of / kind of", "specifically / primarily", "Precision conveys clear thinking."),
        PhrasingSwap("really big issue", "critical bottleneck", "Vivid nouns sharpen executive presence.")
      )
    ),
    ArticulationDrill(
      id = "drill_adult_bluf",
      title = "BLUF Executive 30-Second Pitch",
      focusTag = "Headline First",
      durationSeconds = 30,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      prompt = "Summarize what you want your family or team to focus on this week in exactly 30 seconds: Sentence 1 = Bottom Line, Sentences 2–3 = Why It Matters, Sentence 4 = Clear Next Step.",
      coachingCues = listOf("No preamble or throat-clearing.", "Keep sentences under 14 words.", "End with one concrete question."),
      spokenCueText = "Start your 30 second bottom-line-up-front pitch. Headline first, two key reasons, and one clear next step.",
      wordUpgradePairs = listOf(
        PhrasingSwap("I just wanted to see if maybe...", "I recommend we...", "Direct verbs signal ownership."),
        PhrasingSwap("try to get it done", "deliver by Thursday at 3 PM", "Concrete commitments inspire trust.")
      )
    ),
    ArticulationDrill(
      id = "drill_adult_calm_boundary",
      title = "Calm Authority Boundary Rep",
      focusTag = "Poise & Voice Control",
      durationSeconds = 40,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      prompt = "Practice saying a respectful Yes–No–Yes boundary out loud 3 times, slowing your speaking speed 15% on each rep and holding a calm 2-second silence at the end without apologizing.",
      coachingCues = listOf("Drop your shoulders before speaking.", "Warm eyes, steady low pitch.", "Hold 2 full seconds of quiet confidence after the period."),
      spokenCueText = "Practice your calm authority boundary three times out loud. Relax your shoulders, speak unhurriedly, and hold two seconds of calm silence at the end.",
      wordUpgradePairs = listOf(
        PhrasingSwap("I'm so sorry, I feel terrible saying no...", "I appreciate you thinking of me; I'm committed elsewhere this week.", "Gracious firmness commands respect without guilt.")
      )
    ),
    ArticulationDrill(
      id = "drill_adult_story_arc",
      title = "60-Second Memorable Story",
      focusTag = "Storytelling Rhythm",
      durationSeconds = 60,
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      prompt = "Share a real 60-second story from this month using three beats: Moment (15s) -> Turning Point (25s) -> Lesson Learned (20s). Paint one sensory detail so listeners see the scene.",
      coachingCues = listOf("Start inside the scene ('Last Tuesday morning...').", "Pause 1 second right before the turning point.", "Distill the lesson into 1 crisp sentence."),
      spokenCueText = "Begin your 60 second story drill. Open inside the moment, pause before the turning point, and close with one memorable takeaway."
    ),
    ArticulationDrill(
      id = "drill_teen_prep",
      title = "PREP 30-Second Power Answer",
      focusTag = "Structured Speaking",
      durationSeconds = 30,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      prompt = "Pick a topic you care about (a favorite book, sport, hobby, or school rule) and answer 'Why does it matter?' using Point -> Reason -> Example -> Point in 30 seconds.",
      coachingCues = listOf("State your opinion clearly in sentence 1.", "Drop 'literally' and 'like'.", "Hold eye contact with an imaginary listener."),
      spokenCueText = "Start your 30 second PREP answer. Give your Point, one clear Reason, a real Example, and restate your Point cleanly.",
      wordUpgradePairs = listOf(
        PhrasingSwap("it's super cool / mid", "it's engaging / underwhelming", "Sharper words make teachers and peers listen closer."),
        PhrasingSwap("basically like...", "(1-second silent pause)", "Silence beats filler every time.")
      )
    ),
    ArticulationDrill(
      id = "drill_teen_peer_poise",
      title = "Unshakeable Peer-Respect Drill",
      focusTag = "Confidence & Boundaries",
      durationSeconds = 40,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      prompt = "Practice declining an awkward favor or peer-pressure invite out loud in 3 different styles: Light Humor, Direct & Calm, and Suggesting a Better Alternative.",
      coachingCues = listOf("Keep posture tall and relaxed.", "No nervous giggling or fake excuses.", "Keep each refusal under 12 words."),
      spokenCueText = "Practice three poised refusals out loud in 40 seconds: light humor, direct calm, and offering a better option."
    ),
    ArticulationDrill(
      id = "drill_teen_mirror_empathy",
      title = "Empathy Label & Mirror Sprint",
      focusTag = "Instant Rapport",
      durationSeconds = 45,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      prompt = "Imagine a friend says: 'I studied all week and still didn't get picked.' Speak out loud: (1) A 3-word mirror, (2) An 'It sounds like...' empathy label, and (3) One curious open question.",
      coachingCues = listOf("Keep your voice genuinely warm.", "Avoid saying 'At least...' or fixing it too fast.", "Pause gently between each line."),
      spokenCueText = "Practice three warm empathy responses out loud: a short mirror, an emotion label, and one open curious question."
    ),
    ArticulationDrill(
      id = "drill_teen_vocab_upgrade",
      title = "Precision Vocabulary Swap",
      focusTag = "Articulate Expression",
      durationSeconds = 45,
      ageTier = CommunicationAgeTier.AMBASSADORS,
      prompt = "Describe your day out loud for 45 seconds WITHOUT using the words 'good', 'bad', 'nice', 'stuff', or 'things'. Pick vivid, exact words instead!",
      coachingCues = listOf("Slow down slightly so better words surface.", "Use vivid verbs ('tackled, sparked, untangled').", "Smile—it warms vocal resonance."),
      spokenCueText = "Describe your day for 45 seconds without using the words good, bad, nice, stuff, or things. Choose vivid, exact words instead.",
      wordUpgradePairs = listOf(
        PhrasingSwap("good friend", "dependable / thoughtful friend", "Specific praise feels twice as sincere."),
        PhrasingSwap("had to do stuff", "finished two lab reports and practiced piano", "Specifics make your stories come alive.")
      )
    ),
    ArticulationDrill(
      id = "drill_kid_brave_intro",
      title = "Brave Hello & Clear Name Drill",
      focusTag = "Poise & Eye Contact",
      durationSeconds = 30,
      ageTier = CommunicationAgeTier.EXPLORERS,
      prompt = "Stand tall like a friendly superhero, look into a family member's eyes, smile, and say clearly: 'Hi! My name is ___. Nice to meet you! What's your favorite ___?'",
      coachingCues = listOf("Stand tall with chin level.", "Speak clearly so every syllable shines.", "Wait and listen closely to their answer!"),
      spokenCueText = "Stand tall, smile warmly, and practice your brave hello and friendly question out loud!"
    ),
    ArticulationDrill(
      id = "drill_kid_three_beat",
      title = "3-Beat Storyteller Game",
      focusTag = "Clear Storytelling",
      durationSeconds = 45,
      ageTier = CommunicationAgeTier.EXPLORERS,
      prompt = "Tell a fun 3-part story about your favorite animal or best part of today using: 'First...', 'Then...', and 'Finally...'",
      coachingCues = listOf("Use big clear speaking voice.", "Take one calm breath between each part.", "Make a fun expression when the exciting part happens!"),
      spokenCueText = "Tell your three beat story out loud! Start with First, then tell what happened next, and finish with Finally."
    ),
    ArticulationDrill(
      id = "drill_kid_kind_firm",
      title = "Kind & Strong Boundary Practice",
      focusTag = "Self-Respect",
      durationSeconds = 35,
      ageTier = CommunicationAgeTier.EXPLORERS,
      prompt = "Practice saying two calm, brave sentences out loud: (1) 'Please don't grab my toy—you can have a turn when I'm done.' (2) 'No thank you, I don't want to do that.'",
      coachingCues = listOf("No yelling and no whining.", "Calm, clear superhero voice.", "Stand tall with relaxed hands."),
      spokenCueText = "Practice your kind and strong boundary voice out loud! Calm, steady, and respectful."
    ),
    ArticulationDrill(
      id = "drill_kid_word_sparkles",
      title = "Sparkle Word Upgrade",
      focusTag = "Fun Vocabulary",
      durationSeconds = 40,
      ageTier = CommunicationAgeTier.EXPLORERS,
      prompt = "Instead of saying 'happy, big, yummy, mad', make up 3 sentences using Sparkle Words: 'delighted', 'enormous', 'delicious', 'frustrated'!",
      coachingCues = listOf("Pronounce every part of the sparkle word clearly.", "Act out the feeling with your voice.", "High-five when you nail all 3!"),
      spokenCueText = "Sparkle word challenge! Make up three fun sentences out loud using delighted, enormous, delicious, or frustrated.",
      wordUpgradePairs = listOf(
        PhrasingSwap("big dog", "enormous, gentle dog", "Sparkle words paint pictures in people's minds!"),
        PhrasingSwap("very mad", "really frustrated", "Naming the exact feeling helps people help you.")
      )
    )
  )

  // =========================================================================
  // 18 RHETORIC & SOCIAL PSYCHOLOGY FLASHCARDS
  // =========================================================================
  fun builtInFlashcards(): List<RhetoricFlashcard> = listOf(
    RhetoricFlashcard("fc_1", CommunicationPillar.ARTICULATION_STORYTELLING, CommunicationAgeTier.LEADERS_ADULTS,
      "What does BLUF stand for in clear speaking?", "Bottom Line Up Front — state your main point in sentence 1 before background details.", "\"We should move the family trip to July 12—here are the two reasons why.\""),
    RhetoricFlashcard("fc_2", CommunicationPillar.ARTICULATION_STORYTELLING, CommunicationAgeTier.AMBASSADORS,
      "What are the 4 steps of the PREP speaking structure?", "Point -> Reason -> Example -> Point.", "\"Daily 15-minute walks boost focus (P) because movement clears stress (R). Last week I finished homework twice as fast after walking (E). So let's keep the walk (P).\""),
    RhetoricFlashcard("fc_3", CommunicationPillar.ARTICULATION_STORYTELLING, CommunicationAgeTier.EXPLORERS,
      "What should you do instead of saying 'um, like' when thinking?", "Pause quietly for 2 calm seconds and take a breath!", "\"My favorite part of the museum was... (2s pause) ...the giant dinosaur skeleton!\""),
    RhetoricFlashcard("fc_4", CommunicationPillar.LISTENING_EMPATHY, CommunicationAgeTier.LEADERS_ADULTS,
      "How does Affect Labeling calm an upset listener?", "Naming their emotion gently ('It seems like...') lowers amygdala stress and builds instant trust.", "\"It sounds like this sudden change caught you off guard and feels overwhelming.\""),
    RhetoricFlashcard("fc_5", CommunicationPillar.LISTENING_EMPATHY, CommunicationAgeTier.AMBASSADORS,
      "What is the Last-3-Words Mirror technique?", "Gently repeat the last 1–3 key words with a curious tone, then stay silent so they open up.", "\"Completely exhausted?\" (warm pause)"),
    RhetoricFlashcard("fc_6", CommunicationPillar.LISTENING_EMPATHY, CommunicationAgeTier.EXPLORERS,
      "What is 'Whole-Body Listening'?", "Eyes on the speaker, shoulders turned toward them, quiet hands, and waiting until they finish.", "Turning away from a tablet to look at Mom or a friend while they talk."),
    RhetoricFlashcard("fc_7", CommunicationPillar.RESPECT_BOUNDARIES, CommunicationAgeTier.LEADERS_ADULTS,
      "What is the Yes–No–Yes (Positive No) boundary formula?", "Yes to shared value -> Clear No to the request -> Yes to a respectful alternative.", "\"I value our partnership (Yes). I can't join tonight's call (No). I can send my review by 9 AM tomorrow (Yes).\""),
    RhetoricFlashcard("fc_8", CommunicationPillar.RESPECT_BOUNDARIES, CommunicationAgeTier.AMBASSADORS,
      "Why shouldn't you JADE (Justify, Argue, Defend, Explain) a healthy boundary?", "Over-explaining gives pushy people details to debate and signals insecurity.", "\"No thanks, I'm sitting this one out.\" (warm, brief, settled)"),
    RhetoricFlashcard("fc_9", CommunicationPillar.RESPECT_BOUNDARIES, CommunicationAgeTier.EXPLORERS,
      "How do you sound strong AND kind at the same time?", "Stand tall, use a calm steady voice (no shouting, no whining), and use an 'I' sentence.", "\"I don't like being pushed. Please give me space.\""),
    RhetoricFlashcard("fc_10", CommunicationPillar.ETHICAL_LEADERSHIP, CommunicationAgeTier.LEADERS_ADULTS,
      "What is the Golden Rule of Leadership Feedback?", "Praise publicly with specific details; coach privately with curiosity and clear standards.", "Highlighting a teammate's preparation in the meeting, while discussing a missed deadline 1-on-1."),
    RhetoricFlashcard("fc_11", CommunicationPillar.ETHICAL_LEADERSHIP, CommunicationAgeTier.AMBASSADORS,
      "How does 'Zero Gossip' build rapid respect?", "People realize that if you protect others' dignity behind their backs, you will protect theirs too.", "\"I wasn't there, so I don't want to guess—let's talk about something else.\""),
    RhetoricFlashcard("fc_12", CommunicationPillar.ETHICAL_LEADERSHIP, CommunicationAgeTier.EXPLORERS,
      "What is a Helper Leader's superpower?", "Noticing someone left out and inviting them in—and doing the right thing first.", "\"Hey Sam, come build this tower with us!\""),
    RhetoricFlashcard("fc_13", CommunicationPillar.SOCIAL_PSYCHOLOGY, CommunicationAgeTier.LEADERS_ADULTS,
      "What is the BYAF ('But You Are Free') persuasion principle?", "Explicitly reaffirming the other person's freedom to say no eliminates defensiveness and boosts voluntary cooperation.", "\"Would you consider leading Thursday's briefing? Completely your call either way.\""),
    RhetoricFlashcard("fc_14", CommunicationPillar.SOCIAL_PSYCHOLOGY, CommunicationAgeTier.AMBASSADORS,
      "What is the Ben Franklin Effect?", "Asking someone for a small, respectful favor or piece of advice warms their positive feelings toward you.", "\"You always pick awesome playlists—could you recommend 2 songs for studying?\""),
    RhetoricFlashcard("fc_15", CommunicationPillar.SOCIAL_PSYCHOLOGY, CommunicationAgeTier.LEADERS_ADULTS,
      "What is Active Constructive Responding?", "Enthusiastically celebrating someone's good news and asking curious questions so they relive their joy.", "\"That's awesome news! How did you feel the moment you found out?\""),
    RhetoricFlashcard("fc_16", CommunicationPillar.CONFLICT_NEGOTIATION, CommunicationAgeTier.LEADERS_ADULTS,
      "Why do 'How' and 'What' questions beat 'Why' questions in conflict?", "'Why' triggers defensiveness and excuses; 'How/What' recruits the other person into joint problem-solving.", "\"What would help make this schedule work smoothly for both of us?\""),
    RhetoricFlashcard("fc_17", CommunicationPillar.CONFLICT_NEGOTIATION, CommunicationAgeTier.AMBASSADORS,
      "What is Steelmanning?", "Summarizing the strongest, fairest version of the other person's point before sharing your counter-view.", "\"You want to protect our budget and avoid last-minute stress—am I capturing that right?\""),
    RhetoricFlashcard("fc_18", CommunicationPillar.CONFLICT_NEGOTIATION, CommunicationAgeTier.EXPLORERS,
      "What is a Win-Win Fair Trade?", "Finding a solution where both people get something fair—like timer turns or alternating first pick.", "\"You pick the movie tonight, and I pick tomorrow's game!\"")
  )

  // =========================================================================
  // 15 FAMILY TABLE-TALK GAMES, MINI-DEBATES & LISTENING RELAYS
  // =========================================================================
  fun builtInTableTalkDeck(): List<TableTalkPromptCard> = listOf(
    TableTalkPromptCard("tt_1", TableTalkMode.DINNER_SPARK, "The Unseen Kindness Award",
      "Name one specific kind or brave thing someone at this table did this week—and explain *why* you respected it.",
      "How did hearing that specific praise make you feel?", "Spotlight Shifting & Specific Praise", 90),
    TableTalkPromptCard("tt_2", TableTalkMode.DINNER_SPARK, "The Respectful 'No' Challenge",
      "Share a time this week when it was hard to say 'no'—or brainstorm how our family can say 'no' kindly without guilt.",
      "What Yes–No–Yes wording would work best next time?", "Healthy Boundaries", 90),
    TableTalkPromptCard("tt_3", TableTalkMode.DINNER_SPARK, "3-Beat Story Highlight",
      "Everyone takes 30 seconds to tell one funny or surprising moment from their week using First -> Then -> Finally—with ZERO 'ums' or 'likes'!",
      "Who painted the most vivid picture with their words?", "Articulation & Storytelling", 90),
    TableTalkPromptCard("tt_4", TableTalkMode.DINNER_SPARK, "Emotion Detective",
      "Share a moment this week when you noticed someone else's mood from their face or tone before they said a word.",
      "What is one helpful thing to say when someone seems quiet or stressed?", "Reading Social Cues", 90),
    TableTalkPromptCard("tt_5", TableTalkMode.DINNER_SPARK, "Leader We Admire",
      "Pick a real or storybook leader you respect. What 2 communication habits make people trust them?",
      "Which of those habits can our family practice tomorrow?", "Ethical Leadership", 90),
    TableTalkPromptCard("tt_6", TableTalkMode.MINI_DEBATE, "60s Persuasion: Best Family Weekend Plan",
      "Pitch your dream Saturday family outing in 60 seconds using PREP (Point, Reason, Example, Point). Bonus points if you address one concern politely!",
      "Did the speaker start with their headline and keep calm energy?", "Persuasive Speaking (PREP)", 60),
    TableTalkPromptCard("tt_7", TableTalkMode.MINI_DEBATE, "60s Steelman Challenge: Morning vs. Night",
      "Pick a side (Early Birds vs. Night Owls). Before arguing your side, spend the first 20 seconds making the *strongest possible case* for the opposite side!",
      "How well did they steelman the other view without mocking it?", "Steelmanning & Diplomacy", 60),
    TableTalkPromptCard("tt_8", TableTalkMode.MINI_DEBATE, "60s Negotiation: Chore Swap Deal",
      "Convince another family member to trade one chore with you for a day using 'Two Fair Options' and a clear 'Because' reason—zero begging allowed!",
      "Did the deal feel genuinely fair to both sides?", "Ethical Negotiation", 60),
    TableTalkPromptCard("tt_9", TableTalkMode.MINI_DEBATE, "60s Zero-Filler Pitch: Favorite Book or Movie",
      "Convince the table why everyone should read your favorite book or watch your favorite movie in 60 seconds—if you say 'um' or 'like', pause 2 seconds and keep rolling!",
      "What vivid word made their pitch memorable?", "Filler-Word Elimination", 60),
    TableTalkPromptCard("tt_10", TableTalkMode.MINI_DEBATE, "60s Calm Authority: Handling a Rude Comment",
      "Act out a calm, dignified 20-second response to someone cutting in line or making a snarky remark—warm, poised, zero anger.",
      "How did slowing their voice down change the energy?", "Calm Authority", 60),
    TableTalkPromptCard("tt_11", TableTalkMode.LISTENING_RELAY, "The Mirror & Label Relay",
      "Partner A shares a small frustration from their week for 30 seconds. Partner B may NOT give advice—only use one 3-word Mirror and one 'It sounds like...' empathy label!",
      "Partner A: On a scale of 1–10, how understood did you feel?", "Tactical Empathy & Mirroring", 90),
    TableTalkPromptCard("tt_12", TableTalkMode.LISTENING_RELAY, "Celebration Amplifier",
      "Partner A shares any small win from this week. Partner B practices Active Constructive Responding: celebrate warmly and ask 2 excited detail questions!",
      "Notice how much brighter the room feels when wins are amplified!", "Active Constructive Responding", 90),
    TableTalkPromptCard("tt_13", TableTalkMode.LISTENING_RELAY, "Summarize Before You Reply",
      "Discuss a fun family question ('Should we adopt a pet / learn a new language?'). Rule: Before giving your opinion, you MUST accurately summarize the previous speaker's main point!",
      "Did summarizing slow the talk down and make everyone feel respected?", "Active Listening", 90),
    TableTalkPromptCard("tt_14", TableTalkMode.LISTENING_RELAY, "Tone-Shift Detective",
      "Say the exact sentence 'I'm glad you brought that up' in 3 different tones: Rushed, Sarcastic, and Warm & Curious. Discuss how tone carries 80% of the message!",
      "Which tone makes people open up immediately?", "Vocal Tone & Congruence", 60),
    TableTalkPromptCard("tt_15", TableTalkMode.LISTENING_RELAY, "Two-Second Pause Circle",
      "Ask each person one thoughtful question ('What's one skill you want to master this year?'). Everyone MUST pause 2 calm silent seconds before answering.",
      "Notice how much clearer your first sentence becomes after a 2-second breath!", "Strategic Silence", 90)
  )

  // =========================================================================
  // 8 INTERACTIVE AI ROLEPLAY PRESETS
  // =========================================================================
  fun builtInRoleplayPresets(): List<RoleplayScenarioPreset> = listOf(
    RoleplayScenarioPreset(
      id = "rp_boundary_colleague",
      title = "Setting a Calm Work Boundary",
      counterpartRole = "Urgent Colleague asking for weekend overtime",
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      openingCounterpartLine = "Hey! I know it's Friday at 4:45 PM, but any chance you can take over my client deck this weekend? You're way faster at it than I am.",
      coachingGoal = "Use Yes–No–Yes and calm authority—protect your family weekend warmly without over-apologizing."
    ),
    RoleplayScenarioPreset(
      id = "rp_deescalate_upset",
      title = "De-Escalating an Upset Person",
      counterpartRole = "Frustrated Neighbor or Customer",
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      pillar = CommunicationPillar.CONFLICT_NEGOTIATION,
      openingCounterpartLine = "Honestly, I've asked about this twice already and nothing changed! It feels like nobody around here takes responsibility anymore.",
      coachingGoal = "Use Tactical Empathy ('It sounds like...'), lower vocal tempo, and pivot with a calibrated 'How/What' question."
    ),
    RoleplayScenarioPreset(
      id = "rp_negotiate_raise",
      title = "Persuading Leadership on a New Idea or Raise",
      counterpartRole = "Skeptical Manager focused on tight budgets",
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      pillar = CommunicationPillar.ETHICAL_LEADERSHIP,
      openingCounterpartLine = "I appreciate the initiative, truly, but budgets are tight this quarter. Why should we prioritize this right now?",
      coachingGoal = "Use BLUF clarity, steelman their budget priority, and present two concrete, value-first options."
    ),
    RoleplayScenarioPreset(
      id = "rp_family_repair",
      title = "Repairing a Tense Family Misunderstanding",
      counterpartRole = "Hurt Relative who felt left out of a decision",
      ageTier = CommunicationAgeTier.LEADERS_ADULTS,
      pillar = CommunicationPillar.LISTENING_EMPATHY,
      openingCounterpartLine = "I just found out you all already picked the holiday dates without even asking me. I guess my schedule doesn't really matter.",
      coachingGoal = "Avoid defensiveness—label their hurt, own your part cleanly, and co-create a warm path forward."
    ),
    RoleplayScenarioPreset(
      id = "rp_teen_peer_pressure",
      title = "Handling Peer Pressure With Quiet Confidence",
      counterpartRole = "Persistent Classmate pushing you to skip class or join gossip",
      ageTier = CommunicationAgeTier.AMBASSADORS,
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      openingCounterpartLine = "Come on, don't be so uptight! Literally everyone else is doing it—nobody's even going to notice.",
      coachingGoal = "Stay relaxed, skip JADE excuses, hold your standard with poise and light confidence."
    ),
    RoleplayScenarioPreset(
      id = "rp_teen_teacher_negotiation",
      title = "Advocating Respectfully With a Teacher or Coach",
      counterpartRole = "Busy Teacher who marked a project lower than expected",
      ageTier = CommunicationAgeTier.AMBASSADORS,
      pillar = CommunicationPillar.CONFLICT_NEGOTIATION,
      openingCounterpartLine = "I have about three minutes before next period—what did you want to ask about your project grade?",
      coachingGoal = "Use calm curiosity ('Could you help me understand...'), avoid blaming, and advocate clearly using PREP."
    ),
    RoleplayScenarioPreset(
      id = "rp_kid_standing_up",
      title = "Standing Up Kindly on the Playground",
      counterpartRole = "Bossy Classmate who won't share the ball",
      ageTier = CommunicationAgeTier.EXPLORERS,
      pillar = CommunicationPillar.RESPECT_BOUNDARIES,
      openingCounterpartLine = "No! I had the basketball first and I'm making all the rules today. You can just watch!",
      coachingGoal = "Use a calm, steady 'I' statement and propose a fair win-win turn plan without yelling."
    ),
    RoleplayScenarioPreset(
      id = "rp_kid_new_friend",
      title = "Making a Shy New Friend Feel Welcome",
      counterpartRole = "Shy New Kid sitting alone at lunch",
      ageTier = CommunicationAgeTier.EXPLORERS,
      pillar = CommunicationPillar.LISTENING_EMPATHY,
      openingCounterpartLine = "Oh... hi. Today is my first day here and I don't really know anyone yet.",
      coachingGoal = "Smile warmly, share your name, ask their name, and ask two kind curious questions!"
    )
  )
}

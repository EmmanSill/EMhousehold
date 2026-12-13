package com.example.familyos.domain

import com.example.familyos.model.*
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Deterministic financial math, sustainability calculator, mastery scorer, and curated
 * 6-pillar family curriculum engine for the Family Wealth & Sustainability Academy.
 *
 * All calculations execute locally in Kotlin (100% offline-ready, 60fps slider response)
 * and aggregate live FamilyOS Finance Hub + Food Waste records without double entry.
 */
object WealthSustainabilityEngine {

  // =========================================================================
  // 1. STARTER SNAPSHOT & 6-PILLAR MULTI-AGE CURRICULUM
  // =========================================================================

  fun createStarterSnapshot(members: List<FamilyMember> = emptyList()): WealthSustainabilitySnapshot {
    val now = System.currentTimeMillis()
    val kidMembers = members.filter {
      it.role.contains("Kid", true) || it.role.contains("Child", true) || it.role.contains("Teen", true)
    }.ifEmpty { members.take(1) }

    val starterKidProfiles = kidMembers.map { m ->
      KidFourJarProfile(
        memberId = m.id,
        memberName = m.name,
        earnSpendPercent = 40,
        savePercent = 30,
        investPercent = 20,
        givePercent = 10,
        parentInvestMatchPercent = 50,
        savingsGoalTitle = "First Milestone Goal",
        savingsGoalCents = 10_000L
      )
    }

    val starterProgress = members.map { m ->
      MemberWealthProgress(
        memberId = m.id,
        memberName = m.name
      )
    }

    return WealthSustainabilitySnapshot(
      assets = emptyList(),
      liabilities = emptyList(),
      sinkingFunds = listOf(
        WealthSinkingFund(
          id = "sf_emergency_core",
          title = "6-Month Family Peace-of-Mind Fund",
          pillar = WealthPillar.EMERGENCY_DEBT_CREDIT,
          targetAmountCents = 1_500_000L,
          savedAmountCents = 0L,
          monthlyContributionCents = 50_000L,
          targetDateLabel = "Core Safety Cushion",
          notes = "Covers housing, groceries, and utilities for 6 months."
        ),
        WealthSinkingFund(
          id = "sf_home_eco",
          title = "Home Energy & Sustainability Upgrade",
          pillar = WealthPillar.ECO_SUSTAINABILITY,
          targetAmountCents = 250_000L,
          savedAmountCents = 0L,
          monthlyContributionCents = 15_000L,
          targetDateLabel = "Next 18 Months",
          notes = "Smart thermostat, insulation, LED upgrades, or solar starter fund."
        ),
        WealthSinkingFund(
          id = "sf_future_freedom",
          title = "Family Future & Kid Opportunity Seed",
          pillar = WealthPillar.LEGACY_GIVING_FI,
          targetAmountCents = 500_000L,
          savedAmountCents = 0L,
          monthlyContributionCents = 25_000L,
          targetDateLabel = "Long-Term Horizon",
          notes = "Education, first business seed, or long-term compounding fund."
        )
      ),
      ecoEntries = listOf(
        EcoSavingsEntry(
          id = "eco_meal_prep",
          title = "Weekly Meal Plan & Leftover Night",
          category = EcoHabitCategory.FOOD_ZERO_WASTE,
          estimatedMonthlySavingsCents = 8_500L,
          estimatedMonthlyCo2Kg = 18.5,
          isActiveHabit = true,
          notes = "Uses FamilyOS Pantry & Meal Plan to prevent spoiled groceries."
        ),
        EcoSavingsEntry(
          id = "eco_thermostat",
          title = "Smart Thermostat & Off-Peak Laundry",
          category = EcoHabitCategory.ELECTRICITY_SOLAR,
          estimatedMonthlySavingsCents = 4_200L,
          estimatedMonthlyCo2Kg = 24.0,
          isActiveHabit = true,
          notes = "2°F seasonal shift + cold-water wash saves power year-round."
        ),
        EcoSavingsEntry(
          id = "eco_repair_first",
          title = "Repair, Refill & Buy-Once Mindset",
          category = EcoHabitCategory.REPAIR_REUSE,
          estimatedMonthlySavingsCents = 3_500L,
          estimatedMonthlyCo2Kg = 11.0,
          isActiveHabit = true,
          notes = "Fix or borrow before buying new disposable items."
        )
      ),
      customAiLessons = emptyList(),
      memberProgress = starterProgress,
      kidJarProfiles = starterKidProfiles,
      kidChallenges = builtInKidChallenges(),
      moneyCouncilLogs = emptyList(),
      updatedAtMillis = now
    )
  }

  fun builtInKidChallenges(): List<KidMoneyChallenge> = listOf(
    KidMoneyChallenge(
      id = "kch_earn_1",
      title = "Value-Creator Bonus Task",
      description = "Spot a helpful household task beyond daily chores and finish it with excellence.",
      jarType = KidJarType.EARN,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      rewardPoints = 25,
      suggestedValueCents = 500L
    ),
    KidMoneyChallenge(
      id = "kch_earn_2",
      title = "Mini Budget Negotiator",
      description = "Compare unit prices for 3 items on the family shopping trip and find the best value.",
      jarType = KidJarType.EARN,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      rewardPoints = 35,
      suggestedValueCents = 800L
    ),
    KidMoneyChallenge(
      id = "kch_save_1",
      title = "48-Hour Pause Challenge",
      description = "Wait 48 hours before buying an impulse toy or treat, and move the saved money to your Save Jar.",
      jarType = KidJarType.SAVE,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      rewardPoints = 30,
      suggestedValueCents = 500L
    ),
    KidMoneyChallenge(
      id = "kch_save_2",
      title = "Save 30% First Rule",
      description = "Set aside 30% of this week's allowance or earnings into Save before spending a cent.",
      jarType = KidJarType.SAVE,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      rewardPoints = 35,
      suggestedValueCents = 1_000L
    ),
    KidMoneyChallenge(
      id = "kch_invest_1",
      title = "Plant a Compounding Seed",
      description = "Move money into your Invest Jar and run the Compound Lab to see what it could grow into in 20 years.",
      jarType = KidJarType.INVEST,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      rewardPoints = 40,
      suggestedValueCents = 500L
    ),
    KidMoneyChallenge(
      id = "kch_invest_2",
      title = "Parent Match Milestone",
      description = "Hit your monthly Invest Jar deposit target to unlock the family parent-match boost.",
      jarType = KidJarType.INVEST,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      rewardPoints = 50,
      suggestedValueCents = 1_500L
    ),
    KidMoneyChallenge(
      id = "kch_give_1",
      title = "Neighborhood Kindness Jar",
      description = "Pick one person, animal shelter, or local cause to bless from your Give Jar this month.",
      jarType = KidJarType.GIVE,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      rewardPoints = 30,
      suggestedValueCents = 300L
    ),
    KidMoneyChallenge(
      id = "kch_give_2",
      title = "Zero-Waste Eco Steward",
      description = "Lead a home energy & lights audit for one week and donate half of the family eco bonus to charity.",
      jarType = KidJarType.GIVE,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      rewardPoints = 40,
      suggestedValueCents = 500L
    )
  )

  fun builtInCurriculum(): List<WealthLessonModule> = listOf(
    // PILLAR 1: BUDGETING & CASH FLOW
    WealthLessonModule(
      id = "les_budget_gap",
      pillar = WealthPillar.BUDGETING_CASH_FLOW,
      ageTier = WealthAgeTier.STEWARDS_ADULTS,
      title = "Build the Wealth Gap First",
      subtitle = "Why living below your means beats a bigger paycheck",
      estimatedMinutes = 4,
      storySummary = "Wealth is never what you earn—it is the gap between what flows into your home and what flows out. Families who automate savings on payday protect their future before lifestyle creep absorbs raises.",
      keyTakeaways = listOf(
        "Pay your family's future first: automate transfers to Emergency & Invest accounts within 24 hours of payday.",
        "Use a simple 50 / 30 / 20 baseline (Needs / Joy / Future) and tighten Needs toward 45% as income grows.",
        "Track recurring subscriptions quarterly—small $15 leaks quietly cost $1,800+ per decade."
      ),
      scenarioPrompt = "Your household gets a $300/month raise. What builds lasting wealth fastest without feeling deprived?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Upgrade car payment by $280/month right away",
          outcomeFeedback = "Lifestyle inflation locks in a higher monthly obligation and shrinks your emergency runway.",
          isRecommended = false
        ),
        WealthScenarioChoice(
          label = "Auto-route $225/mo to investments/sinking funds & enjoy $75/mo guilt-free",
          outcomeFeedback = "Spot on! Splitting raises 75/25 celebrates your hard work today while compounding tomorrow's freedom.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Leave it unallocated in checking and hope it remains at month-end",
          outcomeFeedback = "Unassigned dollars quietly disappear into convenience spending. Giving every dollar a job keeps you in charge.",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Audit 3 recurring bills in Finance Hub and route any savings into a named Sinking Fund.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_bg_1",
          question = "What is the single most reliable driver of family wealth over 10+ years?",
          options = listOf(
            "Timing stock market headlines",
            "A consistent gap between income and spending invested regularly",
            "Keeping all money in a 0% checking account",
            "Waiting until kids graduate to start saving"
          ),
          correctIndex = 1,
          explanation = "Your savings rate creates the fuel that compounding multiplies over decades."
        ),
        WealthQuizQuestion(
          id = "q_bg_2",
          question = "What is a Sinking Fund used for?",
          options = listOf(
            "Day-trading speculative coins",
            "Setting aside small monthly amounts for predictable irregular expenses (car repair, holidays, home upkeep)",
            "Paying credit card late fees",
            "Hiding cash from your monthly budget"
          ),
          correctIndex = 1,
          explanation = "Sinking funds turn stressful surprise bills into calm, pre-funded milestones."
        ),
        WealthQuizQuestion(
          id = "q_bg_3",
          question = "How much does cutting $50/month of unused subscriptions save over 10 years if invested at 7%?",
          options = listOf("About $600", "About $3,000", "About $8,650", "About $1,200"),
          correctIndex = 2,
          explanation = "$50/mo is $6,000 contributed plus ~$2,650 in compound growth—over $8,650!"
        )
      )
    ),
    WealthLessonModule(
      id = "les_budget_needs_wants",
      pillar = WealthPillar.BUDGETING_CASH_FLOW,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      title = "Needs, Wants & Super-Goals",
      subtitle = "How smart money detectives choose where coins go",
      estimatedMinutes = 3,
      storySummary = "Every coin is a little helper! Some coins pay for Needs (food, home, warm coats), some pay for fun Wants (ice cream, stickers), and the strongest coins team up to reach a Super-Goal like a bike or camp.",
      keyTakeaways = listOf(
        "Needs keep our family healthy and safe first.",
        "Saying 'not today' to a small Want says 'YES!' to a bigger Super-Goal later.",
        "Waiting 48 hours helps our brain check if we truly still want something."
      ),
      scenarioPrompt = "You have $12 saved toward a $30 LEGO set, and you spot a $6 candy pack at the checkout lane. What does a Money Explorer do?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Buy the candy now and start saving over later",
          outcomeFeedback = "Candy lasts 10 minutes, while your Super-Goal moves twice as far away!",
          isRecommended = false
        ),
        WealthScenarioChoice(
          label = "Take a deep breath, skip the checkout treat, and keep your $12 marching toward the $30 goal",
          outcomeFeedback = "Hero move! You just proved you are the boss of your coins, not the store display.",
          isRecommended = true
        )
      ),
      tryThisWeekAction = "Pick one family Super-Goal and draw a thermometer chart on the fridge.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_nw_1",
          question = "Which of these is a household NEED?",
          options = listOf("Video game skin", "Groceries and safe drinking water", "New collectible toy", "Movie theater popcorn"),
          correctIndex = 1,
          explanation = "Healthy food and clean water are essential needs every family prioritizes first."
        ),
        WealthQuizQuestion(
          id = "q_nw_2",
          question = "Why is the 48-Hour Pause Rule a superpower?",
          options = listOf("It makes stores close", "It stops impulse buys so your money goes to things you truly love", "It doubles the price", "It erases allowance"),
          correctIndex = 1,
          explanation = "Waiting two days lets excitement cool down so you only spend on what genuinely matters."
        )
      )
    ),

    // PILLAR 2: EMERGENCY FUND, DEBT & CREDIT
    WealthLessonModule(
      id = "les_debt_shield",
      pillar = WealthPillar.EMERGENCY_DEBT_CREDIT,
      ageTier = WealthAgeTier.STEWARDS_ADULTS,
      title = "Runway Shield & Debt Freedom",
      subtitle = "Avalanche vs. Snowball and mastering credit utilization",
      estimatedMinutes = 5,
      storySummary = "High-interest consumer debt is compounding working *against* your family. Building a starter emergency cushion ($1,000–$2,000) stops new debt from forming, while a focused payoff plan frees hundreds in monthly cash flow.",
      keyTakeaways = listOf(
        "Emergency Fund stages: Stage 1 = 1 month of bare-bones needs; Stage 2 = 3–6 months in a High-Yield Savings Account.",
        "Debt Avalanche attacks highest APR first (saves the most interest); Debt Snowball attacks smallest balance first (fastest motivation).",
        "Credit mastery: pay statements on time every single month and keep credit utilization under 10–30%."
      ),
      scenarioPrompt = "You have $250 extra this month, a $1,200 card at 24% APR, and a $4,000 car loan at 6% APR. Both minimums are paid. Where should the $250 go?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Send all $250 extra to the 24% APR credit card",
          outcomeFeedback = "Excellent! Paying off a 24% card earns a guaranteed, tax-free 24% return AND gives a fast Snowball win.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Split it equally across every account",
          outcomeFeedback = "Spreading extra payments dilutes momentum and leaves the expensive 24% APR balance draining interest longer.",
          isRecommended = false
        ),
        WealthScenarioChoice(
          label = "Skip the car minimum to pay the card faster",
          outcomeFeedback = "Never skip minimums—a single late payment hurts credit history for years and triggers penalty fees.",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Open the Simulators tab → Debt Freedom Comparator to test adding $100/mo extra.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_dc_1",
          question = "Which debt payoff method mathematically saves the most money in total interest?",
          options = listOf("Debt Avalanche (highest APR first)", "Paying only minimums", "Opening new store cards", "Ignoring smaller bills"),
          correctIndex = 0,
          explanation = "Eliminating the highest interest rate balance first stops the fastest-growing interest charges."
        ),
        WealthQuizQuestion(
          id = "q_dc_2",
          question = "Where does a household emergency fund belong?",
          options = listOf("Volatile crypto tokens", "Liquid, FDIC/NCUA-insured High-Yield Savings Account", "Locked 10-year real estate partnership", "Gift cards"),
          correctIndex = 1,
          explanation = "Emergency cash must be safe, accessible within 1–2 days, and earning steady interest without market risk."
        ),
        WealthQuizQuestion(
          id = "q_dc_3",
          question = "What are the two biggest factors in a strong credit score?",
          options = listOf("Favorite bank color and card weight", "On-time payment history and low credit utilization", "Carrying a monthly balance on purpose", "Closing your oldest no-fee card"),
          correctIndex = 1,
          explanation = "Paying 100% on time and keeping balances low relative to credit limits drive the majority of credit health."
        )
      )
    ),
    WealthLessonModule(
      id = "les_teen_credit",
      pillar = WealthPillar.EMERGENCY_DEBT_CREDIT,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      title = "Credit Cards: Tool or Trap?",
      subtitle = "Understanding APR, minimum payments & future trust",
      estimatedMinutes = 4,
      storySummary = "A credit card isn't free money—it is a short-term loan. Used like a debit card (paid in full every month), it builds trust and protections. Used to buy things you cannot afford today, 24% interest can double the cost of a jacket.",
      keyTakeaways = listOf(
        "Rule #1: Never swipe a credit card unless the cash is already sitting in your bank account.",
        "Minimum payments are designed to stretch a $1,000 purchase across years of interest.",
        "A strong credit reputation saves tens of thousands on future apartment leases and home mortgages."
      ),
      scenarioPrompt = "A store offers 15% off today if you open a 29% APR store credit card for a $200 pair of sneakers you don't have cash for yet.",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Open the card for the $30 discount and pay the minimum over a year",
          outcomeFeedback = "Careful! Carrying the balance at 29% APR plus any missed fee quickly wipes out the discount.",
          isRecommended = false
        ),
        WealthScenarioChoice(
          label = "Pass on the store card and save $200 in your Spend/Save jar first",
          outcomeFeedback = "Smart Builder! Buying with cash you already saved keeps you debt-free and calm.",
          isRecommended = true
        )
      ),
      tryThisWeekAction = "Look at a sample credit card statement together with a parent to spot the 'Minimum Payment Warning' box.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_tc_1",
          question = "When do you pay $0 in credit card interest?",
          options = listOf("When you pay the full statement balance on or before the due date", "When you pay only the minimum", "When you ignore the statement", "Never"),
          correctIndex = 0,
          explanation = "Paying the full statement balance on time preserves the grace period and costs zero interest."
        ),
        WealthQuizQuestion(
          id = "q_tc_2",
          question = "What does APR stand for?",
          options = listOf("Automatic Profit Return", "Annual Percentage Rate (yearly borrowing cost)", "Account Protection Reserve", "Allowance Payment Ratio"),
          correctIndex = 1,
          explanation = "APR shows how much borrowing costs per year if you carry a balance."
        )
      )
    ),

    // PILLAR 3: COMPOUNDING & INVESTING BASICS
    WealthLessonModule(
      id = "les_compound_magic",
      pillar = WealthPillar.COMPOUNDING_INVESTING,
      ageTier = WealthAgeTier.STEWARDS_ADULTS,
      title = "The Compounding Snowball & Index Basics",
      subtitle = "Why time, low fees, and diversification beat guessing",
      estimatedMinutes = 5,
      storySummary = "Compound growth happens when your money earns returns, and then those returns earn returns of their own. Low-cost, broadly diversified index funds let ordinary families own a slice of hundreds of productive businesses without picking winners.",
      keyTakeaways = listOf(
        "The Rule of 72: divide 72 by your annual return (e.g., 72 ÷ 8% ≈ 9 years) to estimate how fast money doubles.",
        "Time beats timing: investing steadily every month (dollar-cost averaging) removes emotional guesswork.",
        "Watch expense ratios—a 1% extra annual fee can quietly consume ~20–25% of a 30-year portfolio."
      ),
      scenarioPrompt = "Markets drop 15% during a noisy news cycle. Your family's investing horizon is 15+ years. What should you do?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Sell everything in panic until headlines look cheerful",
          outcomeFeedback = "Selling during dips locks in temporary declines and often misses the strongest recovery days.",
          isRecommended = false
        ),
        WealthScenarioChoice(
          label = "Stay calm, keep automatic monthly contributions running, and remember your long horizon",
          outcomeFeedback = "Disciplined wealth building! Regular contributions buy more shares when prices are temporarily on sale.",
          isRecommended = true
        )
      ),
      tryThisWeekAction = "Run the Compound Growth Lab with your family's current monthly surplus and inspect the 20-year curve.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_ci_1",
          question = "Using the Rule of 72, roughly how many years does it take an investment earning 8% per year to double?",
          options = listOf("3 years", "9 years", "25 years", "72 years"),
          correctIndex = 1,
          explanation = "72 divided by 8 equals 9 years per doubling."
        ),
        WealthQuizQuestion(
          id = "q_ci_2",
          question = "Why do long-term family investors favor broad, low-cost index funds?",
          options = listOf("Instant diversification across many companies with minimal annual fees", "Guaranteed daily profits with zero risk", "They require watching charts 6 hours a day", "They charge the highest commissions"),
          correctIndex = 0,
          explanation = "Broad index funds spread risk across hundreds of companies while letting you keep more of your return."
        ),
        WealthQuizQuestion(
          id = "q_ci_3",
          question = "What is dollar-cost averaging?",
          options = listOf("Waiting for the exact market bottom", "Investing a fixed dollar amount on a regular schedule regardless of market swings", "Only investing in one single company", "Borrowing on credit cards to invest"),
          correctIndex = 1,
          explanation = "Steady scheduled investing builds discipline and smooths out purchase prices over time."
        )
      )
    ),
    WealthLessonModule(
      id = "les_teen_compound_race",
      pillar = WealthPillar.COMPOUNDING_INVESTING,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      title = "The Teen Superpower: Starting Early",
      subtitle = "How $50/month at age 15 can beat $200/month at age 35",
      estimatedMinutes = 4,
      storySummary = "Teens possess the rarest asset in finance: decades of runway. Even tiny amounts invested from summer jobs or birthday gifts have 40+ years to double again and again.",
      keyTakeaways = listOf(
        "Every 7–10 years of extra time gives your money another full doubling cycle.",
        "Saving money protects value; investing money puts it to work building businesses and innovation.",
        "Start small—building the habit at age 14 matters more than the dollar amount."
      ),
      scenarioPrompt = "Alex starts investing $50/mo at age 15; Jordan waits until age 30 and invests $100/mo. Who often ends up ahead at age 55 (at 8% avg return)?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Alex—starting 15 years earlier lets compounding do the heavy lifting",
          outcomeFeedback = "Yes! Alex contributes less out of pocket yet finishes ahead thanks to 40 years of compounding.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Jordan—starting later is always better",
          outcomeFeedback = "Time is the exponent in the compound formula—starting early gives an extraordinary head start!",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Tap 'Teen Early Start' preset inside the Compound Growth Lab to see your future snowball.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_tc2_1",
          question = "Why is starting to invest in your teens such a huge advantage?",
          options = listOf("More compounding years allow extra doubling cycles", "Teens pay zero taxes on everything", "Stocks never go down for teens", "Banks give free houses"),
          correctIndex = 0,
          explanation = "Compounding grows exponentially—the last 10 years of a 40-year journey generate the biggest surge."
        ),
        WealthQuizQuestion(
          id = "q_tc2_2",
          question = "What is the main difference between saving and investing?",
          options = listOf("They are identical", "Saving is for short-term safety; investing is for long-term growth with ups and downs", "Investing is only for billionaires", "Saving always beats inflation"),
          correctIndex = 1,
          explanation = "Keep short-term cash safe in savings, and invest long-term money so it outpaces inflation."
        )
      )
    ),

    // PILLAR 4: AGE-BASED KIDS & TEENS MONEY LESSONS
    WealthLessonModule(
      id = "les_kids_four_jars",
      pillar = WealthPillar.KIDS_TEENS_MONEY,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      title = "The 4 Magic Money Jars",
      subtitle = "Earn, Save, Invest & Give—a team of four habits",
      estimatedMinutes = 3,
      storySummary = "Instead of throwing all allowance in one pocket, our family splits every dollar across 4 Jars: Spend (today's fun), Save (medium goals), Invest (future seed tree), and Give (helping others smile).",
      keyTakeaways = listOf(
        "Spend Jar (40%): guilt-free treats and small wants.",
        "Save Jar (30%): bigger goals like a skateboard, guitar, or special trip.",
        "Invest Jar (20%): money planted to grow—parents can even add a match!",
        "Give Jar (10%): practicing kindness and generosity from day one."
      ),
      scenarioPrompt = "You earned $10 from helping wash the car and mowing. How do you split it with the 40 / 30 / 20 / 10 Family Jar plan?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "$4 Spend, $3 Save, $2 Invest, $1 Give",
          outcomeFeedback = "Gold star! Every single jar grows together so you enjoy today, build tomorrow, and bless others.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Put all $10 in Spend and save next year",
          outcomeFeedback = "When Spend takes 100%, the Save, Invest, and Give muscles never get practice!",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Print your Kid 4-Jar Wall Chart in the Coach & Print tab and tape it above your jars!",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_kj_1",
          question = "What is the Invest Jar's special job?",
          options = listOf("Buying candy immediately", "Planting money seeds that grow over many years", "Paying for lost pencils", "Hiding under the bed forever"),
          correctIndex = 1,
          explanation = "The Invest Jar teaches kids that money can work and grow into a strong tree over time."
        ),
        WealthQuizQuestion(
          id = "q_kj_2",
          question = "Why do we include a Give Jar even when kids earn small amounts?",
          options = listOf("To practice generosity and gratitude as a lifelong family value", "Because the jar is too small", "To lose money", "Only grown-ups can help others"),
          correctIndex = 0,
          explanation = "Generosity is a joy muscle—kids light up when they choose how to help their community."
        )
      )
    ),
    WealthLessonModule(
      id = "les_teen_first_income",
      pillar = WealthPillar.KIDS_TEENS_MONEY,
      ageTier = WealthAgeTier.BUILDERS_12_17,
      title = "First Earnings, Skills & Entrepreneurship",
      subtitle = "Turning curiosity and reliability into real value",
      estimatedMinutes = 4,
      storySummary = "Income grows when you solve real problems reliably—tutoring younger kids, pet-sitting, lawn care, graphic design, or yard organization. Learning to price fairly, track expenses, and save a slice builds lifelong confidence.",
      keyTakeaways = listOf(
        "Gross revenue minus supplies = real profit. Always set aside supply costs first!",
        "Reliability (showing up on time, clear communication) is worth more than fancy ads.",
        "Keep a simple ledger in FamilyOS Home Bank so you see your real hourly earnings."
      ),
      scenarioPrompt = "You start a neighborhood dog-walking service earning $60/week, and spend $10/week on treats and bags. What is your weekly profit?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "$50 real profit (split across your 4 Jars!)",
          outcomeFeedback = "Exactly right! Profit = Revenue ($60) minus Expenses ($10). Now you know what you truly earned.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "$70 profit",
          outcomeFeedback = "Expenses reduce revenue—we subtract supply costs so our numbers stay honest.",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Brainstorm 3 helpful skills you could offer neighbors or family and log a Kid Earn Challenge.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_tf_1",
          question = "How do you calculate business profit?",
          options = listOf("Revenue + Expenses", "Revenue minus Expenses", "Hours worked × 100", "Allowance divided by 2"),
          correctIndex = 1,
          explanation = "Profit is what stays after subtracting the cost of supplies and materials."
        ),
        WealthQuizQuestion(
          id = "q_tf_2",
          question = "What builds repeat customers fastest for a teen side-hustle?",
          options = listOf("Being punctual, polite, and doing thorough work", "Forgetting appointments", "Never stating prices upfront", "Spending all revenue before buying supplies"),
          correctIndex = 0,
          explanation = "Trust and consistency turn one neighbor into five referrals."
        )
      )
    ),

    // PILLAR 5: ECO-LIVING, LOW-WASTE & SUSTAINABILITY
    WealthLessonModule(
      id = "les_eco_wealth_loop",
      pillar = WealthPillar.ECO_SUSTAINABILITY,
      ageTier = WealthAgeTier.STEWARDS_ADULTS,
      title = "The Green-Wealth Multiplier",
      subtitle = "How cutting food, energy & stuff waste accelerates financial freedom",
      estimatedMinutes = 4,
      storySummary = "Sustainability and wealth building are twin superpowers. The average family loses $1,500–$2,500/year to spoiled food, standby power, thermostat waste, and disposable replacements. Redirecting those eco-savings into investments compounds for both planet and family.",
      keyTakeaways = listOf(
        "Kitchen First: planning 1 'Eat-What-We-Have' night per week cuts food waste dramatically.",
        "Home Energy: LED bulbs, cold-water laundry, weather-stripping, and smart thermostats pay back fast.",
        "Cost-Per-Use Thinking: buying one durable repairable item often costs less than 4 cheap replacements."
      ),
      scenarioPrompt = "Your family reduces food waste and utility bills by $120/month and invests that savings at 7% annually for 15 years. What happens?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "You shrink household waste AND build roughly $38,000 in extra family wealth",
          outcomeFeedback = "Remarkable! Eco-living isn't sacrifice—it is turning invisible leaks into generational wealth.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "It only saves about $1,000 total",
          outcomeFeedback = "Even without investing, $120/mo is $21,600 over 15 years—and compounding adds ~$16,400 more!",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Log one new Eco-Savings Habit in the Dashboard tab and check your live Food Waste tracker.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_ec_1",
          question = "Which kitchen habit saves the most money and food waste simultaneously?",
          options = listOf("Shopping without checking the fridge", "Checking inventory first & scheduling a weekly leftover/pantry meal", "Buying double of every perishable", "Throwing away bruised fruit"),
          correctIndex = 1,
          explanation = "Cooking what is already in your fridge prevents both wasted groceries and wasted emissions."
        ),
        WealthQuizQuestion(
          id = "q_ec_2",
          question = "What does 'Cost-Per-Use' help a family evaluate?",
          options = listOf("Whether a durable, repairable item is cheaper over 5 years than a flimsy bargain", "How shiny the box looks", "How fast an item breaks", "Whether to buy 10 duplicates"),
          correctIndex = 0,
          explanation = "A $90 pair of boots worn 300 times ($0.30/use) beats three $40 pairs that fall apart."
        )
      )
    ),
    WealthLessonModule(
      id = "les_eco_planet_protectors",
      pillar = WealthPillar.ECO_SUSTAINABILITY,
      ageTier = WealthAgeTier.EXPLORERS_6_11,
      title = "Home Energy & Zero-Waste Heroes",
      subtitle = "Small daily habits that protect Earth and our family budget",
      estimatedMinutes = 3,
      storySummary = "Lights left glowing in empty rooms, running faucets while brushing teeth, and forgotten leftovers quietly drain energy and family money. Kids can be official Home Energy Captains!",
      keyTakeaways = listOf(
        "Turn off lights and unplug chargers when leaving a room.",
        "Take only what you can eat first—you can always get seconds!",
        "Fix, donate, or craft with old items before tossing them in the trash."
      ),
      scenarioPrompt = "You finish watching a show and head outside to play. The TV and bedroom lamp are still on. What does an Eco Hero do?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Click them off in 3 seconds—saving electricity and money for family adventures!",
          outcomeFeedback = "Awesome! Tiny 3-second habits add up to big savings every month.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Leave them running until bedtime",
          outcomeFeedback = "Empty rooms don't need lights—turning them off helps both Earth and the utility bill!",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Do a 5-minute 'Energy Detective Walk' tonight and turn off idle lights & power strips.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_ep_1",
          question = "How can kids help cut kitchen food waste at dinner?",
          options = listOf("Start with right-sized scoops and go back for seconds if still hungry", "Pile the plate sky-high", "Hide vegetables", "Leave milk on the counter"),
          correctIndex = 0,
          explanation = "Right-sized first helpings keep untouched food fresh for tomorrow's lunch."
        ),
        WealthQuizQuestion(
          id = "q_ep_2",
          question = "Which order of the 3 R's helps the planet and wallet MOST?",
          options = listOf("Reduce first, Reuse second, Recycle third", "Buy more, toss fast", "Recycle without reducing", "None matter"),
          correctIndex = 0,
          explanation = "Reducing what we don't need and reusing what we own saves 100% of production energy and cost."
        )
      )
    ),

    // PILLAR 6: FAMILY LEGACY, GIVING & FINANCIAL INDEPENDENCE
    WealthLessonModule(
      id = "les_legacy_fi_plan",
      pillar = WealthPillar.LEGACY_GIVING_FI,
      ageTier = WealthAgeTier.STEWARDS_ADULTS,
      title = "Designing Your Family Independence & Legacy",
      subtitle = "Your Freedom Number, Coast-FI & passing down wisdom—not just assets",
      estimatedMinutes = 5,
      storySummary = "Financial Independence (FI) means your invested assets can cover core family living expenses—giving you freedom over your time, career, and generosity. True generational wealth passes down values, skills, and calm habits alongside savings.",
      keyTakeaways = listOf(
        "Core FI Formula: Annual Living Expenses × 25 (based on a sustainable ~4% long-term withdrawal guideline).",
        "Lowering annual waste by $3,000/yr lowers your needed Freedom Number by $75,000!",
        "Hold a 20-minute Monthly Family Money Council so money is transparent, hopeful, and values-driven—never taboo."
      ),
      scenarioPrompt = "What lowers a family's Financial Independence target by $75,000 immediately?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Sustainably lowering recurring annual expenses by $3,000/yr ($250/mo)",
          outcomeFeedback = "Powerful insight! Because FI is 25× annual spending, every $1/yr trimmed lowers your target by $25 AND boosts savings!",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Buying a larger luxury SUV on a 7-year loan",
          outcomeFeedback = "Higher fixed monthly payments push your Freedom Number further away.",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Schedule your first Monthly Family Money Council in the Kids & Council tab and write your 1-sentence Legacy Statement.",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_lg_1",
          question = "Using the classic 25× rule, what is the Core FI estimate for a family spending $4,000/month ($48,000/year)?",
          options = listOf("$240,000", "$600,000", "$1,200,000", "$48,000"),
          correctIndex = 2,
          explanation = "$48,000 × 25 = $1,200,000. Lowering annual expenses shrinks this number dramatically."
        ),
        WealthQuizQuestion(
          id = "q_lg_2",
          question = "Why do families hold a Monthly Family Money Council?",
          options = listOf("To celebrate wins, align on goals, teach kids calmly, and course-correct early", "To argue over receipts", "To keep finances completely secret", "Only when an emergency happens"),
          correctIndex = 0,
          explanation = "Consistent, calm family check-ins turn financial stress into shared teamwork."
        )
      )
    ),
    WealthLessonModule(
      id = "les_legacy_generosity",
      pillar = WealthPillar.LEGACY_GIVING_FI,
      ageTier = WealthAgeTier.ALL_FAMILY,
      title = "The Generous Family Blueprint",
      subtitle = "Why giving together creates abundance, gratitude & purpose",
      estimatedMinutes = 3,
      storySummary = "Generosity breaks the myth of scarcity. When parents and kids decide together how to share time, skills, and a portion of their Give Jar or giving fund, everyone experiences money as a tool for good.",
      keyTakeaways = listOf(
        "Let every family member nominate one local cause or neighbor to support each quarter.",
        "Giving isn't only cash—mentoring, donating outgrown clothes, and sharing meals multiply impact.",
        "Track your family's Giving & Eco commitments right on your Printable Family Wealth Roadmap."
      ),
      scenarioPrompt = "Your family sets aside $50 in a Quarterly Giving Fund. How can you make it most meaningful for kids and teens?",
      scenarioChoices = listOf(
        WealthScenarioChoice(
          label = "Vote together at the Monthly Money Council and deliver or send the gift as a family",
          outcomeFeedback = "Beautiful! Shared decision-making makes generosity unforgettable for every age.",
          isRecommended = true
        ),
        WealthScenarioChoice(
          label = "Donate silently without ever talking about family values",
          outcomeFeedback = "Quiet kindness is wonderful, and inviting kids into the 'why' teaches them stewardship for life.",
          isRecommended = false
        )
      ),
      tryThisWeekAction = "Ask everyone at dinner: 'If our family had $25 to bless someone this week, who would we pick?'",
      quizQuestions = listOf(
        WealthQuizQuestion(
          id = "q_gn_1",
          question = "How does intentional giving strengthen a family's relationship with money?",
          options = listOf("It builds gratitude, purpose, and intentionality around spending", "It forces you into debt", "It replaces budgeting", "It only works for retirees"),
          correctIndex = 0,
          explanation = "Planned generosity keeps money aligned with your deepest family values."
        )
      )
    )
  )

  fun allLessons(snapshot: WealthSustainabilitySnapshot): List<WealthLessonModule> {
    return builtInCurriculum() + snapshot.customAiLessons
  }

  // =========================================================================
  // 2. LIVE HOUSEHOLD NET WORTH & ECO-SAVINGS AGGREGATORS
  // =========================================================================

  fun computeNetWorthReport(
    cashFlowSummary: CashFlowSummary,
    snapshot: WealthSustainabilitySnapshot,
    coupleMilestones: List<CoupleMilestone>
  ): HouseholdNetWorthReport {
    val liquidCash = cashFlowSummary.totalLiquidCashCents.coerceAtLeast(0L)
    val financeTrackedInvestments = cashFlowSummary.totalInvestmentsCents.coerceAtLeast(0L)
    val longTermAssets = snapshot.assets.sumOf { it.currentValueCents.coerceAtLeast(0L) }
    val totalAssets = liquidCash + financeTrackedInvestments + longTermAssets

    val creditCardDebt = cashFlowSummary.totalCreditCardDebtCents.coerceAtLeast(0L)
    val longTermLiabilities = snapshot.liabilities.sumOf { it.balanceCents.coerceAtLeast(0L) }
    val totalLiabilities = creditCardDebt + longTermLiabilities

    val netWorth = totalAssets - totalLiabilities
    val monthlyIncome = cashFlowSummary.monthlyExpectedIncomeCents.coerceAtLeast(0L)
    val monthlySurplus = cashFlowSummary.estimatedMonthlySurplusCents
    val savingsRate = if (monthlyIncome > 0L) {
      ((monthlySurplus.toDouble() / monthlyIncome.toDouble()) * 100.0).roundToInt().coerceIn(-100, 100)
    } else 0

    val debtToAsset = if (totalAssets > 0L) {
      ((totalLiabilities.toDouble() / totalAssets.toDouble()) * 100.0).roundToInt().coerceIn(0, 999)
    } else if (totalLiabilities > 0L) 100 else 0

    val sinkingSaved = snapshot.sinkingFunds.sumOf { it.savedAmountCents.coerceAtLeast(0L) } +
      coupleMilestones.sumOf { it.savedSoFarCents.coerceAtLeast(0L) }
    val sinkingTarget = snapshot.sinkingFunds.sumOf { it.targetAmountCents.coerceAtLeast(0L) } +
      coupleMilestones.sumOf { it.targetAmountCents.coerceAtLeast(0L) }

    return HouseholdNetWorthReport(
      liquidCashCents = liquidCash,
      financeTrackedInvestmentsCents = financeTrackedInvestments,
      longTermAssetsCents = longTermAssets,
      totalAssetsCents = totalAssets,
      creditCardDebtCents = creditCardDebt,
      longTermLiabilitiesCents = longTermLiabilities,
      totalLiabilitiesCents = totalLiabilities,
      netWorthCents = netWorth,
      emergencyRunwayMonths = cashFlowSummary.emergencyRunwayMonths,
      monthlySavingsRatePercent = savingsRate,
      debtToAssetPercent = debtToAsset,
      totalSinkingFundsSavedCents = sinkingSaved,
      totalSinkingFundsTargetCents = sinkingTarget
    )
  }

  fun computeEcoSavingsSummary(
    snapshot: WealthSustainabilitySnapshot,
    foodWasteRecords: List<FoodWasteRecord>
  ): EcoSavingsSummary {
    val activeHabits = snapshot.ecoEntries.filter { it.isActiveHabit }
    val monthlyHabitSavings = activeHabits.sumOf { it.estimatedMonthlySavingsCents.coerceAtLeast(0L) }
    val annualHabitSavings = monthlyHabitSavings * 12L
    val annualCo2 = activeHabits.sumOf { it.estimatedMonthlyCo2Kg.coerceAtLeast(0.0) } * 12.0

    val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L
    val recentWaste = foodWasteRecords.filter { it.timestampMillis >= thirtyDaysAgo }
    val recentLoss = recentWaste.sumOf { it.estimatedLossCents.toLong().coerceAtLeast(0L) }

    // Value of investing the household's monthly eco-savings at 7% annually for 10 years
    val tenYearCompounded = simulateCompoundGrowth(
      startingCents = 0L,
      monthlyContributionCents = monthlyHabitSavings,
      annualReturnPercent = 7.0,
      years = 10
    ).finalBalanceCents

    return EcoSavingsSummary(
      activeHabitsCount = activeHabits.size,
      monthlyEcoHabitSavingsCents = monthlyHabitSavings,
      annualizedEcoHabitSavingsCents = annualHabitSavings,
      recentFoodWasteLossCents = recentLoss,
      foodWasteEventsCount = recentWaste.size,
      estimatedAnnualCo2ReducedKg = annualCo2,
      tenYearInvestedEcoValueCents = tenYearCompounded
    )
  }

  // =========================================================================
  // 3. REAL DETERMINISTIC FINANCIAL SIMULATORS
  // =========================================================================

  fun simulateCompoundGrowth(
    startingCents: Long,
    monthlyContributionCents: Long,
    annualReturnPercent: Double,
    years: Int
  ): CompoundGrowthResult {
    val safeYears = years.coerceIn(1, 45)
    val start = startingCents.coerceAtLeast(0L).toDouble()
    val monthly = monthlyContributionCents.coerceAtLeast(0L).toDouble()
    val monthlyRate = (annualReturnPercent.coerceIn(0.0, 20.0) / 100.0) / 12.0

    val points = mutableListOf<CompoundYearPoint>()
    var balance = start
    var contributed = start
    points.add(
      CompoundYearPoint(
        year = 0,
        totalContributedCents = contributed.roundToLong(),
        compoundGrowthCents = 0L,
        totalBalanceCents = balance.roundToLong()
      )
    )

    for (y in 1..safeYears) {
      for (m in 1..12) {
        balance = balance * (1.0 + monthlyRate) + monthly
        contributed += monthly
      }
      val balLong = balance.roundToLong()
      val conLong = contributed.roundToLong()
      points.add(
        CompoundYearPoint(
          year = y,
          totalContributedCents = conLong,
          compoundGrowthCents = (balLong - conLong).coerceAtLeast(0L),
          totalBalanceCents = balLong
        )
      )
    }

    val last = points.last()
    val mult = if (last.totalContributedCents > 0L) {
      last.totalBalanceCents.toDouble() / last.totalContributedCents.toDouble()
    } else 1.0

    return CompoundGrowthResult(
      points = points,
      finalBalanceCents = last.totalBalanceCents,
      totalContributedCents = last.totalContributedCents,
      totalGrowthEarnedCents = last.compoundGrowthCents,
      growthMultiplier = mult
    )
  }

  fun buildCombinedDebtInputs(
    creditCards: List<CreditCardAccount>,
    liabilities: List<WealthLiabilityItem>
  ): List<DebtItemInput> {
    val cardDebts = creditCards
      .filter { it.statementBalanceCents > 0L }
      .map { card ->
        val minPay = card.minimumPaymentCents
          .takeIf { it > 0L }
          ?: max(2_500L, (card.statementBalanceCents * 0.025).roundToLong())
        DebtItemInput(
          id = "cc_${card.id}",
          name = card.nickname.ifBlank { "Credit Card" },
          balanceCents = card.statementBalanceCents,
          aprPercent = card.aprPercent.takeIf { it > 0.0 } ?: 21.9,
          minimumMonthlyCents = minPay
        )
      }

    val otherDebts = liabilities
      .filter { it.balanceCents > 0L }
      .map { item ->
        val minPay = item.minimumMonthlyPaymentCents
          .takeIf { it > 0L }
          ?: max(5_000L, (item.balanceCents * 0.015).roundToLong())
        DebtItemInput(
          id = "liab_${item.id}",
          name = item.name.ifBlank { item.category.label },
          balanceCents = item.balanceCents,
          aprPercent = item.aprPercent.coerceIn(0.0, 40.0),
          minimumMonthlyCents = minPay
        )
      }

    val combined = cardDebts + otherDebts
    // If the family hasn't added any debts yet, provide a clearly labeled educational sandbox example
    return combined.ifEmpty {
      listOf(
        DebtItemInput("sample_cc", "Sample Store Card (24% APR)", 180_000L, 24.0, 5_500L),
        DebtItemInput("sample_auto", "Sample Auto Loan (6.5% APR)", 850_000L, 6.5, 22_000L),
        DebtItemInput("sample_small", "Sample Medical Plan (0% APR)", 90_000L, 0.0, 4_500L)
      )
    }
  }

  fun compareDebtPayoff(
    debts: List<DebtItemInput>,
    extraMonthlyCents: Long
  ): DebtPayoffComparison {
    val validDebts = debts.filter { it.balanceCents > 0L }
    val totalDebt = validDebts.sumOf { it.balanceCents }
    val baseMin = validDebts.sumOf { it.minimumMonthlyCents }
    val safeExtra = extraMonthlyCents.coerceAtLeast(0L)

    val baseline = simulateDebtStrategy(validDebts, 0L, avalanche = true, label = "Minimums Only")
    val avalanche = simulateDebtStrategy(validDebts, safeExtra, avalanche = true, label = "Debt Avalanche")
    val snowball = simulateDebtStrategy(validDebts, safeExtra, avalanche = false, label = "Debt Snowball")

    return DebtPayoffComparison(
      totalDebtCents = totalDebt,
      baseMinimumMonthlyCents = baseMin,
      extraMonthlyCents = safeExtra,
      avalanche = avalanche,
      snowball = snowball,
      baselineMinimumOnlyMonths = baseline.monthsToDebtFree,
      baselineMinimumInterestCents = baseline.totalInterestPaidCents
    )
  }

  private fun simulateDebtStrategy(
    debts: List<DebtItemInput>,
    extraMonthlyCents: Long,
    avalanche: Boolean,
    label: String
  ): DebtStrategyOutcome {
    if (debts.isEmpty()) {
      return DebtStrategyOutcome(label, 0, 0L, 0, emptyList())
    }
    data class MutableDebt(
      val name: String,
      var balance: Double,
      val monthlyRate: Double,
      val minPayment: Double
    )

    val active = debts.map {
      MutableDebt(
        name = it.name,
        balance = it.balanceCents.toDouble(),
        monthlyRate = (it.aprPercent.coerceIn(0.0, 45.0) / 100.0) / 12.0,
        minPayment = it.minimumMonthlyCents.coerceAtLeast(500L).toDouble()
      )
    }.toMutableList()

    val baseMonthlyBudget = active.sumOf { it.minPayment } + extraMonthlyCents.toDouble()
    var months = 0
    var totalInterest = 0.0
    var firstPaidMonth = 0
    val paidOrder = mutableListOf<String>()

    while (active.any { it.balance > 0.5 } && months < 480) {
      months++
      // 1. Accrue monthly interest
      for (d in active) {
        if (d.balance > 0.5) {
          val interest = d.balance * d.monthlyRate
          d.balance += interest
          totalInterest += interest
        }
      }

      // 2. Pay minimums first
      var remainingBudget = baseMonthlyBudget
      for (d in active) {
        if (d.balance > 0.5) {
          val pay = minOf(d.balance, d.minPayment, remainingBudget)
          d.balance -= pay
          remainingBudget -= pay
          if (d.balance <= 0.5 && d.name !in paidOrder) {
            d.balance = 0.0
            paidOrder.add(d.name)
            if (firstPaidMonth == 0) firstPaidMonth = months
          }
        }
      }

      // 3. Apply remaining snowball/avalanche surplus to priority debt
      while (remainingBudget > 1.0 && active.any { it.balance > 0.5 }) {
        val target = if (avalanche) {
          active.filter { it.balance > 0.5 }.maxByOrNull { it.monthlyRate }
        } else {
          active.filter { it.balance > 0.5 }.minByOrNull { it.balance }
        } ?: break

        val pay = minOf(target.balance, remainingBudget)
        target.balance -= pay
        remainingBudget -= pay
        if (target.balance <= 0.5 && target.name !in paidOrder) {
          target.balance = 0.0
          paidOrder.add(target.name)
          if (firstPaidMonth == 0) firstPaidMonth = months
        }
      }
    }

    return DebtStrategyOutcome(
      strategyName = label,
      monthsToDebtFree = months,
      totalInterestPaidCents = totalInterest.roundToLong(),
      firstDebtPaidMonths = firstPaidMonth,
      payoffOrderNames = paidOrder
    )
  }

  fun simulateFinancialIndependence(
    monthlyExpensesCents: Long,
    currentInvestableCents: Long,
    monthlyInvestmentCents: Long,
    annualReturnPercent: Double,
    monthlyEcoSavingsRedirectCents: Long
  ): FiFreedomProjection {
    val safeMonthlyExp = monthlyExpensesCents.coerceAtLeast(100_000L)
    val annualExp = safeMonthlyExp * 12L
    val coreFi = annualExp * 25L
    val leanFi = (coreFi * 0.80).roundToLong()
    val abundantFi = (coreFi * 1.25).roundToLong()
    val current = currentInvestableCents.coerceAtLeast(0L)
    val pct = if (coreFi > 0L) ((current.toDouble() / coreFi.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) else 0

    val baseYears = solveYearsToTarget(
      startCents = current,
      monthlyAddCents = monthlyInvestmentCents.coerceAtLeast(0L),
      annualReturnPercent = annualReturnPercent,
      targetCents = coreFi
    )

    // Redirecting monthly eco savings both lowers required FI target AND increases monthly investment
    val reducedMonthlyExp = (safeMonthlyExp - monthlyEcoSavingsRedirectCents).coerceAtLeast(50_000L)
    val reducedCoreFi = reducedMonthlyExp * 12L * 25L
    val ecoBoostYears = solveYearsToTarget(
      startCents = current,
      monthlyAddCents = (monthlyInvestmentCents + monthlyEcoSavingsRedirectCents).coerceAtLeast(0L),
      annualReturnPercent = annualReturnPercent,
      targetCents = reducedCoreFi
    )

    return FiFreedomProjection(
      monthlyExpensesCents = safeMonthlyExp,
      leanFiTargetCents = leanFi,
      coreFiTargetCents = coreFi,
      abundantFiTargetCents = abundantFi,
      currentInvestableCents = current,
      percentToCoreFi = pct,
      estimatedYearsToCoreFi = baseYears,
      yearsSavedWithEcoRedirect = (baseYears - ecoBoostYears).coerceAtLeast(0.0)
    )
  }

  private fun solveYearsToTarget(
    startCents: Long,
    monthlyAddCents: Long,
    annualReturnPercent: Double,
    targetCents: Long
  ): Double {
    if (startCents >= targetCents) return 0.0
    if (monthlyAddCents <= 0L && startCents <= 0L) return 45.0
    val monthlyRate = (annualReturnPercent.coerceIn(1.0, 15.0) / 100.0) / 12.0
    var balance = startCents.toDouble()
    val add = monthlyAddCents.toDouble()
    val target = targetCents.toDouble()
    var months = 0
    while (balance < target && months < 540) {
      balance = balance * (1.0 + monthlyRate) + add
      months++
    }
    return months / 12.0
  }

  // =========================================================================
  // 4. HOUSEHOLD MASTERY SCORING & FORMATTERS
  // =========================================================================

  fun computeMasteryOverview(snapshot: WealthSustainabilitySnapshot): WealthMasteryOverview {
    val lessons = allLessons(snapshot)
    val householdCompletedIds = snapshot.memberProgress
      .flatMap { it.completedLessonIds }
      .toSet()

    val completedCount = lessons.count { it.id in householdCompletedIds }
    val totalLessons = lessons.size.coerceAtLeast(1)
    val lessonPct = (completedCount.toDouble() / totalLessons.toDouble()) * 70.0
    val councilBonus = (snapshot.moneyCouncilLogs.size.coerceAtMost(6) * 5.0)
    val masteryPct = (lessonPct + councilBonus).roundToInt().coerceIn(0, 100)

    val perPillar = WealthPillar.entries.associateWith { pillar ->
      val pillarLessons = lessons.filter { it.pillar == pillar }
      if (pillarLessons.isEmpty()) 0
      else {
        val done = pillarLessons.count { it.id in householdCompletedIds }
        ((done.toDouble() / pillarLessons.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
      }
    }

    val tier = when {
      masteryPct >= 85 -> "Generational Architect"
      masteryPct >= 60 -> "Prosperity Builder"
      masteryPct >= 30 -> "Steady Steward"
      else -> "Rising Seedling"
    }

    val totalXp = snapshot.memberProgress.sumOf { it.xpPoints } + snapshot.moneyCouncilLogs.size * 100

    return WealthMasteryOverview(
      totalLessons = lessons.size,
      completedLessonsHousehold = completedCount,
      householdMasteryPercent = masteryPct,
      tierLabel = tier,
      totalXp = totalXp,
      councilsCompletedCount = snapshot.moneyCouncilLogs.size,
      perPillarCompletionPercent = perPillar
    )
  }

  fun formatCompactCurrency(cents: Long, currencyCode: String = "USD"): String {
    val absDollars = kotlin.math.abs(cents) / 100.0
    val sign = if (cents < 0L) "-" else ""
    val symbol = when (currencyCode.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "JPY" -> "¥"
      else -> "$"
    }
    return when {
      absDollars >= 1_000_000.0 -> String.format(Locale.US, "%s%s%.2fM", sign, symbol, absDollars / 1_000_000.0)
      absDollars >= 10_000.0 -> String.format(Locale.US, "%s%s%.1fk", sign, symbol, absDollars / 1_000.0)
      else -> FinanceCalculationEngine.formatCurrencyCents(cents, currencyCode)
    }
  }

  fun formatMonthsAsYearsMonths(totalMonths: Int): String {
    if (totalMonths <= 0) return "Debt-free!"
    val years = totalMonths / 12
    val months = totalMonths % 12
    return when {
      years == 0 -> "$months mo"
      months == 0 -> "${years}y"
      else -> "${years}y ${months}m"
    }
  }
}

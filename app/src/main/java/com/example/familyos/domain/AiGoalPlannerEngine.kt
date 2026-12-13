package com.example.familyos.domain

import android.util.Log
import com.example.familyos.model.ChecklistCategory
import com.example.familyos.model.ChecklistItem
import com.example.familyos.model.ChecklistLinkedSpace
import com.example.familyos.model.ChecklistRecurrence
import com.example.familyos.model.ChecklistSection
import com.example.familyos.model.GoalAiPlanDraft
import com.example.familyos.model.GoalCategory
import com.example.familyos.model.GoalMilestone
import com.example.familyos.model.GoalProject
import com.example.familyos.model.GoalStatus
import com.example.familyos.model.HouseholdChecklist
import com.example.familyos.model.HouseholdGoal
import com.example.familyos.model.ProjectStatus
import com.example.familyos.model.ProjectTask
import com.example.familyos.model.TaskPriority
import com.example.familyos.model.TaskStatus
import com.example.familyos.model.TaskSubItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

/**
 * Gemini-powered AI Goal-to-Project-and-Task Planner using Firebase AI Logic (`Firebase.ai`).
 * Streams a strict JSON schema blueprint breaking a user's objective into a Goal with Milestones,
 * actionable Projects with estimated budgets, sequenced Tasks with dependencies & subtasks,
 * and connected recurring Habit or Prep Checklists.
 */
object AiGoalPlannerEngine {
  private const val TAG = "AiGoalPlannerEngine"
  private const val PRIMARY_TIMEOUT_MS = 25_000L
  private const val FALLBACK_TIMEOUT_MS = 35_000L

  private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
  private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
  private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
  )

  private val goalPlanSchema = Schema.obj(
    properties = mapOf(
      "goalTitle" to Schema.string(description = "Clear, inspiring goal title (max 80 chars)"),
      "goalDescription" to Schema.string(description = "Brief 1-2 sentence objective summary"),
      "category" to Schema.enumeration(
        values = GoalCategory.entries.map { it.name },
        description = "Best fitting goal category"
      ),
      "targetDaysFromNow" to Schema.integer(description = "Suggested days from today to finish (7 to 365)"),
      "milestones" to Schema.array(
        description = "2 to 5 clear goal milestones",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Milestone title"),
            "daysFromNow" to Schema.integer(description = "Target days from today")
          ),
          optionalProperties = listOf("daysFromNow")
        )
      ),
      "projects" to Schema.array(
        description = "1 to 3 focused projects executing this goal",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Project title"),
            "description" to Schema.string(description = "Short project scope"),
            "priority" to Schema.enumeration(
              values = TaskPriority.entries.map { it.name },
              description = "Project priority"
            ),
            "estimatedBudget" to Schema.double(description = "Estimated budget cost (0 if free)"),
            "tasks" to Schema.array(
              description = "3 to 6 concrete tasks ordered chronologically",
              items = Schema.obj(
                properties = mapOf(
                  "title" to Schema.string(description = "Actionable task title"),
                  "notes" to Schema.string(description = "Short execution tip or detail"),
                  "priority" to Schema.enumeration(
                    values = TaskPriority.entries.map { it.name },
                    description = "Task priority"
                  ),
                  "estimatedMinutes" to Schema.integer(description = "Estimated effort in minutes"),
                  "dueDaysFromNow" to Schema.integer(description = "Suggested due offset in days"),
                  "dependsOnTaskIndex" to Schema.integer(
                    description = "Optional 0-based index of an earlier task in this same project that blocks this task (-1 if none)"
                  ),
                  "subTasks" to Schema.array(
                    items = Schema.string(description = "Short subtask step"),
                    description = "0 to 3 subtasks"
                  )
                ),
                optionalProperties = listOf("notes", "estimatedMinutes", "dueDaysFromNow", "dependsOnTaskIndex", "subTasks")
              )
            )
          ),
          optionalProperties = listOf("description", "estimatedBudget")
        )
      ),
      "suggestedChecklists" to Schema.array(
        description = "1 to 2 connected checklists (e.g., a recurring habit checklist for the goal or a prep checklist for the first project)",
        items = Schema.obj(
          properties = mapOf(
            "title" to Schema.string(description = "Checklist title"),
            "attachTarget" to Schema.enumeration(
              values = listOf("GOAL", "FIRST_PROJECT"),
              description = "Attach to GOAL (for recurring habits) or FIRST_PROJECT (for prep/packing)"
            ),
            "recurrence" to Schema.enumeration(
              values = ChecklistRecurrence.entries.map { it.name },
              description = "Reset cycle (DAILY/WEEKLY for habit, ONE_TIME for prep)"
            ),
            "items" to Schema.array(
              items = Schema.string(description = "Actionable checklist item"),
              description = "3 to 6 concise checklist items"
            )
          )
        )
      )
    ),
    optionalProperties = listOf("goalDescription", "targetDaysFromNow", "suggestedChecklists")
  )

  private fun buildConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = goalPlanSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW)
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL)
    )
  }

  private fun isTransientFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
      return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  suspend fun generateGoalPlan(
    userPrompt: String,
    targetBudget: Double? = null,
    targetDateEpochDay: Long? = null,
    currencySymbol: String = "$",
    householdMemberNames: List<String> = emptyList(),
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false
  ): Result<GoalAiPlanDraft> = withContext(Dispatchers.IO) {
    val cleanPrompt = userPrompt.trim()
    if (cleanPrompt.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Describe the goal you want to plan first."))
    }

    val prompt = buildString {
      appendLine("You are the FamilyOS Goal & Project Strategist.")
      appendLine("Break down the user's objective into a realistic, motivating Goal with Milestones, 1 to 3 actionable Projects (with budgets), ordered Tasks (with dependencies & subtasks), and 1 to 2 connected Checklists (including a recurring habit checklist if helpful).")
      appendLine("Goal request: $cleanPrompt")
      if (targetBudget != null && targetBudget > 0.0) {
        appendLine("Total target budget ceiling: $currencySymbol${"%.0f".format(targetBudget)} (distribute reasonably across projects without exceeding this cap).")
      }
      if (targetDateEpochDay != null) {
        val targetDate = LocalDate.ofEpochDay(targetDateEpochDay)
        val days = (targetDateEpochDay - LocalDate.now().toEpochDay()).coerceIn(7L, 730L)
        appendLine("Target completion date: $targetDate ($days days from today).")
      }
      if (householdMemberNames.isNotEmpty() && !privateItem) {
        appendLine("Household members involved: ${householdMemberNames.joinToString(", ")}.")
      }
      appendLine("Keep task titles crisp, practical, and family-friendly.")
    }

    try {
      val jsonText = runWithFallback { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) sb.append(delta)
        }
        sb.toString()
      }
      if (jsonText.isBlank()) {
        return@withContext Result.failure(IllegalStateException("AI returned an empty goal plan. Please try again."))
      }
      val draft = parseGoalPlanJson(
        rawJson = jsonText,
        fallbackBudget = targetBudget,
        overrideTargetDateEpochDay = targetDateEpochDay,
        ownerMemberId = ownerMemberId,
        ownerMemberName = ownerMemberName,
        ownerUid = ownerUid,
        privateItem = privateItem,
        sourceSummary = cleanPrompt.take(120)
      )
      Result.success(draft)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Goal AI generation timed out after fallback", e)
      Result.failure(IllegalStateException("AI planner timed out. Check your connection and try again."))
    } catch (e: com.google.firebase.ai.type.ResponseStoppedException) {
      Log.w(TAG, "Goal AI generation stopped early", e)
      Result.failure(IllegalStateException("AI paused generation for safety or content limits. Try rephrasing your goal."))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Goal AI generation failed", e)
      Result.failure(IllegalStateException(e.localizedMessage ?: "Failed to generate goal plan with AI."))
    }
  }

  private fun extractJsonObject(raw: String): String {
    val cleaned = raw.trim()
      .removePrefix("```json")
      .removePrefix("```JSON")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()
    val start = cleaned.indexOf('{')
    val end = cleaned.lastIndexOf('}')
    return if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
  }

  fun parseGoalPlanJson(
    rawJson: String,
    fallbackBudget: Double? = null,
    overrideTargetDateEpochDay: Long? = null,
    ownerMemberId: String = "",
    ownerMemberName: String = "",
    ownerUid: String = "",
    privateItem: Boolean = false,
    sourceSummary: String = ""
  ): GoalAiPlanDraft {
    val root = JSONObject(extractJsonObject(rawJson))
    val today = LocalDate.now().toEpochDay()
    val now = System.currentTimeMillis()
    val goalId = "goal_${UUID.randomUUID().toString().take(10)}"

    val goalTitle = root.optString("goalTitle").trim().ifBlank { "Family Goal Plan" }.take(100)
    val goalDescription = root.optString("goalDescription").trim().take(500)
    val category = GoalCategory.fromNameOrDefault(root.optString("category"))
    val targetDays = root.optInt("targetDaysFromNow", 60).coerceIn(7, 730)
    val goalTargetDay = overrideTargetDateEpochDay ?: (today + targetDays)

    val milestones = mutableListOf<GoalMilestone>()
    val msArr = root.optJSONArray("milestones")
    if (msArr != null) {
      for (i in 0 until msArr.length()) {
        val obj = msArr.optJSONObject(i) ?: continue
        val msTitle = obj.optString("title").trim().take(100)
        if (msTitle.isBlank()) continue
        val offset = obj.optInt("daysFromNow", ((i + 1) * targetDays / (msArr.length().coerceAtLeast(1)))).coerceIn(1, 730)
        milestones += GoalMilestone(
          id = "ms_${UUID.randomUUID().toString().take(8)}",
          title = msTitle,
          targetDateEpochDay = today + offset,
          completed = false
        )
      }
    }

    val projects = mutableListOf<GoalProject>()
    val allTasks = mutableListOf<ProjectTask>()
    val projArr = root.optJSONArray("projects")
    if (projArr != null) {
      for (pIdx in 0 until projArr.length()) {
        val pObj = projArr.optJSONObject(pIdx) ?: continue
        val pTitle = pObj.optString("title").trim().ifBlank { "Project ${pIdx + 1}" }.take(100)
        val pDesc = pObj.optString("description").trim().take(400)
        val pPriority = TaskPriority.fromNameOrDefault(pObj.optString("priority"))
        val pBudget = pObj.optDouble("estimatedBudget", 0.0).coerceAtLeast(0.0)
        val projectId = "proj_${UUID.randomUUID().toString().take(10)}"

        val tasksArr = pObj.optJSONArray("tasks")
        val projTaskIds = mutableListOf<String>()
        val projTasks = mutableListOf<ProjectTask>()
        if (tasksArr != null) {
          for (tIdx in 0 until tasksArr.length()) {
            projTaskIds += "ptask_${UUID.randomUUID().toString().take(10)}"
          }
          for (tIdx in 0 until tasksArr.length()) {
            val tObj = tasksArr.optJSONObject(tIdx) ?: continue
            val tTitle = tObj.optString("title").trim().take(120)
            if (tTitle.isBlank()) continue
            val depIdx = tObj.optInt("dependsOnTaskIndex", -1)
            val deps = if (depIdx in 0 until tIdx) listOf(projTaskIds[depIdx]) else emptyList()
            val subArr = tObj.optJSONArray("subTasks")
            val subs = buildList {
              if (subArr != null) {
                for (sIdx in 0 until subArr.length()) {
                  val st = subArr.optString(sIdx).trim().take(100)
                  if (st.isNotBlank()) add(TaskSubItem(title = st))
                }
              }
            }
            val dueOffset = tObj.optInt("dueDaysFromNow", ((tIdx + 1) * 7)).coerceIn(1, 730)
            projTasks += ProjectTask(
              id = projTaskIds[tIdx],
              projectId = projectId,
              goalId = goalId,
              title = tTitle,
              notes = tObj.optString("notes").trim().take(300),
              status = TaskStatus.TODO,
              priority = TaskPriority.fromNameOrDefault(tObj.optString("priority")),
              assignedMemberId = ownerMemberId,
              assignedMemberName = ownerMemberName,
              dueDateEpochDay = today + dueOffset,
              estimatedMinutes = tObj.optInt("estimatedMinutes", 30).coerceIn(5, 600),
              dependsOnTaskIds = deps,
              subTasks = subs,
              sortOrder = tIdx,
              ownerUid = ownerUid,
              privateItem = privateItem,
              updatedAtMillis = now
            )
          }
        }

        val resolvedBudget = if (pBudget == 0.0 && pIdx == 0 && (fallbackBudget ?: 0.0) > 0.0) {
          fallbackBudget ?: 0.0
        } else {
          pBudget
        }

        projects += GoalProject(
          id = projectId,
          goalId = goalId,
          title = pTitle,
          description = pDesc,
          status = ProjectStatus.ACTIVE,
          priority = pPriority,
          startDateEpochDay = today,
          targetDateEpochDay = goalTargetDay,
          leadMemberId = ownerMemberId,
          leadMemberName = ownerMemberName,
          ownerUid = ownerUid,
          privateItem = privateItem,
          budgetAllocated = resolvedBudget,
          updatedAtMillis = now
        )
        allTasks += projTasks
      }
    }

    // Parse suggested connected checklists and wire IDs to Goal / First Project
    val checklists = mutableListOf<HouseholdChecklist>()
    val goalLinkedChecklistIds = mutableListOf<String>()
    val firstProjLinkedChecklistIds = mutableListOf<String>()
    val chkArr = root.optJSONArray("suggestedChecklists")
    if (chkArr != null) {
      for (cIdx in 0 until chkArr.length()) {
        val cObj = chkArr.optJSONObject(cIdx) ?: continue
        val cTitle = cObj.optString("title").trim().take(100)
        if (cTitle.isBlank()) continue
        val target = cObj.optString("attachTarget", "GOAL").trim().uppercase()
        val recurrence = ChecklistRecurrence.fromNameOrDefault(cObj.optString("recurrence"))
        val secId = "sec_ai_${cIdx}"
        val itemsArr = cObj.optJSONArray("items")
        val chkItems = buildList {
          if (itemsArr != null) {
            for (iIdx in 0 until itemsArr.length()) {
              val text = itemsArr.optString(iIdx).trim().take(120)
              if (text.isNotBlank()) {
                add(
                  ChecklistItem(
                    sectionId = secId,
                    title = text,
                    sortOrder = iIdx
                  )
                )
              }
            }
          }
        }
        if (chkItems.isEmpty()) continue
        val chk = HouseholdChecklist(
          id = "chk_${UUID.randomUUID().toString().take(10)}",
          title = cTitle,
          description = "Connected to goal \"$goalTitle\"",
          category = if (recurrence != ChecklistRecurrence.ONE_TIME) ChecklistCategory.ROUTINE else ChecklistCategory.PERSONAL_GOAL,
          linkedSpace = ChecklistLinkedSpace.GOALS_PROJECTS,
          privateItem = privateItem,
          ownerMemberId = ownerMemberId,
          ownerMemberName = ownerMemberName,
          ownerUid = ownerUid,
          createdByMemberId = ownerMemberId,
          createdByName = ownerMemberName,
          recurrence = recurrence,
          gamificationEnabled = recurrence != ChecklistRecurrence.ONE_TIME,
          pointsReward = if (recurrence != ChecklistRecurrence.ONE_TIME) 20 else 15,
          sections = listOf(ChecklistSection(id = secId, title = cTitle)),
          items = chkItems,
          updatedAtMillis = now
        )
        checklists += chk
        if (target == "FIRST_PROJECT" && projects.isNotEmpty()) {
          firstProjLinkedChecklistIds += chk.id
        } else {
          goalLinkedChecklistIds += chk.id
        }
      }
    }

    val updatedProjects = if (projects.isNotEmpty() && firstProjLinkedChecklistIds.isNotEmpty()) {
      projects.mapIndexed { idx, p ->
        if (idx == 0) p.copy(linkedChecklistIds = (p.linkedChecklistIds + firstProjLinkedChecklistIds).distinct()) else p
      }
    } else {
      projects
    }

    val goal = HouseholdGoal(
      id = goalId,
      title = goalTitle,
      description = goalDescription,
      category = category,
      status = GoalStatus.ACTIVE,
      targetDateEpochDay = goalTargetDay,
      ownerMemberId = ownerMemberId,
      ownerMemberName = ownerMemberName,
      ownerUid = ownerUid,
      privateItem = privateItem,
      milestones = milestones,
      linkedChecklistIds = goalLinkedChecklistIds.distinct(),
      updatedAtMillis = now
    )

    return GoalAiPlanDraft(
      goal = goal,
      projects = updatedProjects,
      tasks = allTasks,
      suggestedChecklists = checklists,
      sourceSummary = sourceSummary
    )
  }
}

package com.example.familyos.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

enum class GovernanceSpaceGroup(val displayName: String, val shortLabel: String) {
  CORE_HOME("Core Home & Daily Living", "Core Home"),
  LIFESTYLE_CARE("Lifestyle, Care & Growth", "Lifestyle & Care"),
  PLANNING_FINANCE("Planning, Finance & Connections", "Planning & Finance")
}

enum class GovernanceSpace(
  val displayName: String,
  val shortLabel: String,
  val cloudKeyPrefix: String,
  val group: GovernanceSpaceGroup,
  val subtitle: String
) {
  KITCHEN(
    displayName = "Kitchen & Meals",
    shortLabel = "Kitchen",
    cloudKeyPrefix = "kitchen",
    group = GovernanceSpaceGroup.CORE_HOME,
    subtitle = "Recipes, meal planner, pantry inventory, shopping list & waste logs"
  ),
  CHORES(
    displayName = "Chores & Rewards",
    shortLabel = "Chores",
    cloudKeyPrefix = "chores",
    group = GovernanceSpaceGroup.CORE_HOME,
    subtitle = "Tasks, points ledger, rewards & cleaning supplies"
  ),
  WARDROBE(
    displayName = "Wardrobe & Outfits",
    shortLabel = "Wardrobe",
    cloudKeyPrefix = "wardrobe",
    group = GovernanceSpaceGroup.LIFESTYLE_CARE,
    subtitle = "Closet garments, outfit canvas & packing capsules"
  ),
  BODY_CARE(
    displayName = "Body Care & Shelf",
    shortLabel = "Body Care",
    cloudKeyPrefix = "bodyCare",
    group = GovernanceSpaceGroup.LIFESTYLE_CARE,
    subtitle = "AM/PM routines, shelf products & skin ritual logs"
  ),
  LIBRARY_GROWTH(
    displayName = "Library & Growth",
    shortLabel = "Library",
    cloudKeyPrefix = "libraryGrowth",
    group = GovernanceSpaceGroup.LIFESTYLE_CARE,
    subtitle = "Home library catalog, study areas, focus timer & reflection notes"
  ),
  WISHLISTS(
    displayName = "Space Wishlists",
    shortLabel = "Wishlists",
    cloudKeyPrefix = "wishlists",
    group = GovernanceSpaceGroup.LIFESTYLE_CARE,
    subtitle = "Saved & AI-curated wishlist items across household spaces"
  ),
  FINANCE(
    displayName = "Finance & Home Bank",
    shortLabel = "Finance",
    cloudKeyPrefix = "finance",
    group = GovernanceSpaceGroup.PLANNING_FINANCE,
    subtitle = "Cash flow, accounts, bills, cards, foresight & Home Bank jars"
  ),
  CALENDAR_NOTES(
    displayName = "Calendar & Notes",
    shortLabel = "Calendar",
    cloudKeyPrefix = "calendarNotes",
    group = GovernanceSpaceGroup.PLANNING_FINANCE,
    subtitle = "Shared family calendar events, reminders & household notes"
  ),
  HOME_MAINTENANCE(
    displayName = "Home Maintenance",
    shortLabel = "Maintenance",
    cloudKeyPrefix = "homeMaintenance",
    group = GovernanceSpaceGroup.CORE_HOME,
    subtitle = "Seasonal upkeep tasks, home systems & service history logs"
  ),
  RELATIONSHIPS(
    displayName = "Relationships & Care",
    shortLabel = "Relationships",
    cloudKeyPrefix = "relationships",
    group = GovernanceSpaceGroup.PLANNING_FINANCE,
    subtitle = "Family tree, loved ones, check-ins, milestones & gift budgets"
  ),
  GOALS_PROJECTS(
    displayName = "Goals & Projects",
    shortLabel = "Goals",
    cloudKeyPrefix = "goalsProjects",
    group = GovernanceSpaceGroup.PLANNING_FINANCE,
    subtitle = "Household goals, project roadmaps, budgets & task boards"
  ),
  CHECKLISTS_ROUTINES(
    displayName = "Checklists & Routines",
    shortLabel = "Checklists",
    cloudKeyPrefix = "checklistsRoutines",
    group = GovernanceSpaceGroup.CORE_HOME,
    subtitle = "Reusable household checklists & orchestrated daily routines"
  );

  companion object {
    fun forSpaceWorkspace(workspace: SpaceWorkspace): GovernanceSpace = when (workspace) {
      SpaceWorkspace.KITCHEN -> KITCHEN
      SpaceWorkspace.CHORES -> CHORES
      SpaceWorkspace.WARDROBE -> WARDROBE
      SpaceWorkspace.BODY_CARE -> BODY_CARE
      SpaceWorkspace.LIBRARY_GROWTH -> LIBRARY_GROWTH
      SpaceWorkspace.FINANCE -> FINANCE
    }
  }
}

enum class RecordMutationScope(
  val displayName: String,
  val shortLabel: String,
  val cloudCode: String,
  val description: String
) {
  NONE(
    displayName = "None (Locked)",
    shortLabel = "None",
    cloudCode = "NONE",
    description = "Cannot modify any items in this space"
  ),
  OWN_ONLY(
    displayName = "Own Items Only",
    shortLabel = "Own Only",
    cloudCode = "OWN_ONLY",
    description = "Can only modify items they created themselves"
  ),
  ANY(
    displayName = "Any Household Item",
    shortLabel = "Any",
    cloudCode = "ANY",
    description = "Can modify any shared item in this space"
  )
}

enum class ResettableSpace(val displayName: String, val subtitle: String) {
  KITCHEN("Kitchen", "Recipes, meal plans, pantry inventory, movements, shopping list & waste logs"),
  CHORES("Chores", "Chores, checklists, cleaning supplies, rewards & points ledger"),
  WARDROBE("Wardrobe", "Garments, outfit plans & packing capsules"),
  BODY_CARE("Body Care", "Routines, shelf products & ritual logs"),
  LIBRARY_GROWTH("Library & Growth", "Home library catalog, study areas, growth goals, focus sessions & study notes"),
  WISHLISTS("Wishlists", "Saved & AI-suggested wishlist items across all spaces"),
  RELATIONSHIPS("Relationships", "Family tree, profiles, check-ins, milestones & external contacts"),
  HOME_MAINTENANCE("Home Maintenance", "Maintenance tasks, seasonal checklists & service logs"),
  FAMILY_CALENDAR_NOTES("Calendar & Notes", "Family calendar events & shared household notes"),
  FINANCE("Finance & Home Bank", "Cash flow, accounts, bills, credit cards, goals & Home Bank jars")
}

enum class HouseholdRolePreset(
  val displayName: String,
  val shortLabel: String,
  val badgeLabel: String,
  val description: String
) {
  CO_ADMIN(
    displayName = "Co-Admin",
    shortLabel = "Co-Admin",
    badgeLabel = "CO-ADMIN",
    description = "Full access across all 12 spaces, edit/delete any item, manage permissions & reset data"
  ),
  ADULT(
    displayName = "Adult / Partner",
    shortLabel = "Adult",
    badgeLabel = "ADULT",
    description = "View, create, check off, edit & delete across shared spaces; approve chores & Home Bank"
  ),
  TEEN(
    displayName = "Teen",
    shortLabel = "Teen",
    badgeLabel = "TEEN",
    description = "Create & check off across spaces; edit/delete own items only; masked real bank balances"
  ),
  CHILD(
    displayName = "Child / Junior",
    shortLabel = "Child",
    badgeLabel = "CHILD",
    description = "Check off chores, routines & wishlists; edit own items only; no delete; Home Bank jars only"
  ),
  READ_ONLY(
    displayName = "Read-Only / Guest",
    shortLabel = "Read-Only",
    badgeLabel = "VIEW ONLY",
    description = "View allowed shared spaces only; cannot create, check off, edit, or delete"
  );

  companion object {
    fun defaultForMemberRole(role: String, isCreator: Boolean = false, isCoAdmin: Boolean = false): HouseholdRolePreset {
      if (isCreator || isCoAdmin || role.equals("Co-Admin", ignoreCase = true) || role.equals("Admin", ignoreCase = true)) {
        return CO_ADMIN
      }
      return when {
        role.equals("Creator", ignoreCase = true) ||
          role.equals("Parent", ignoreCase = true) ||
          role.equals("Partner", ignoreCase = true) ||
          role.equals("Household Admin", ignoreCase = true) ||
          role.equals("Adult", ignoreCase = true) -> ADULT
        role.equals("Teen", ignoreCase = true) -> TEEN
        role.equals("Child", ignoreCase = true) || role.equals("Kid", ignoreCase = true) -> CHILD
        role.equals("Guest", ignoreCase = true) || role.equals("Read-Only", ignoreCase = true) -> READ_ONLY
        else -> ADULT
      }
    }
  }
}

data class SpacePermission(
  val canView: Boolean = true,
  val canCreate: Boolean = true,
  val canCheckOff: Boolean = true,
  val editScope: RecordMutationScope = RecordMutationScope.OWN_ONLY,
  val deleteScope: RecordMutationScope = RecordMutationScope.OWN_ONLY
) {
  val canEditAny: Boolean
    get() = canView && editScope == RecordMutationScope.ANY

  val canDeleteAny: Boolean
    get() = canView && deleteScope == RecordMutationScope.ANY
}

enum class RolesVisibilityMode(
  val displayName: String,
  val shortLabel: String,
  val description: String
) {
  ALL_ROLES(
    displayName = "All Household Roles",
    shortLabel = "All Roles",
    description = "Can view every household member's roles and stated responsibilities"
  ),
  OWN_ONLY(
    displayName = "Own Role Only",
    shortLabel = "Own Only",
    description = "Can only view their own assigned roles and responsibilities"
  ),
  HIDDEN(
    displayName = "Hidden",
    shortLabel = "Hidden",
    description = "Cannot view the Household Roles & Responsibilities charter"
  )
}

data class MemberPermissionProfile(
  val memberId: String,
  val memberUid: String = "",
  val displayName: String = "",
  val rolePreset: HouseholdRolePreset = HouseholdRolePreset.ADULT,
  val isCoAdmin: Boolean = false,
  val spacePermissions: Map<GovernanceSpace, SpacePermission> = defaultSpaceMapFor(rolePreset),
  val canApproveChores: Boolean = true,
  val canApproveHomeBankTransfers: Boolean = true,
  val canManageBudgetsAndSettings: Boolean = true,
  val canUseAiAssistant: Boolean = true,
  val canExportAndPrint: Boolean = true,
  // Household Roles & Parenting Preparedness Governance Controls
  val rolesVisibilityMode: RolesVisibilityMode = RolesVisibilityMode.ALL_ROLES,
  val parentingHubAccessOverride: Boolean? = null,
  // Unified Finance & Home Bank Governance Controls
  val hideHouseholdBankBalances: Boolean = false,
  val canViewHouseholdOverview: Boolean = true,
  val canViewBudgetAndBills: Boolean = true,
  val canEditBudgetAndBills: Boolean = true,
  val canViewMilestonesAndWishlist: Boolean = true,
  val canEditMilestonesAndWishlist: Boolean = true,
  val canViewAccountsAndCashFlow: Boolean = true,
  val canEditAccountsAndCashFlow: Boolean = true,
  val lockSaveAndGiveJars: Boolean = false,
  val allowancePaused: Boolean = false,
  val maxTransferRequestCents: Long = 25_000L
) {
  fun forSpace(space: GovernanceSpace): SpacePermission =
    spacePermissions[space] ?: defaultPermissionForSpace(rolePreset, space)

  fun toFinanceAccessMember(isHouseholdCreator: Boolean = false): FinanceAccessMember {
    val finPerm = forSpace(GovernanceSpace.FINANCE)
    val effectiveAdmin = isHouseholdCreator || isCoAdmin || rolePreset == HouseholdRolePreset.CO_ADMIN
    val financeRole = when {
      effectiveAdmin -> FinanceAccessRole.ADMIN
      rolePreset == HouseholdRolePreset.ADULT -> FinanceAccessRole.PARTNER
      rolePreset == HouseholdRolePreset.TEEN -> FinanceAccessRole.TEEN
      rolePreset == HouseholdRolePreset.CHILD -> FinanceAccessRole.JUNIOR
      else -> FinanceAccessRole.VIEWER
    }
    val canEditFinance = effectiveAdmin || (finPerm.canView && finPerm.editScope != RecordMutationScope.NONE)
    return FinanceAccessMember(
      id = memberUid.ifBlank { memberId.ifBlank { "member" } },
      memberUid = memberUid,
      familyMemberId = memberId,
      displayName = displayName.ifBlank { "Family Member" },
      role = financeRole,
      isHouseholdCreator = isHouseholdCreator,
      canViewHouseholdOverview = effectiveAdmin || (finPerm.canView && canViewHouseholdOverview),
      canViewBudgetAndBills = effectiveAdmin || (finPerm.canView && canViewBudgetAndBills),
      canEditBudgetAndBills = effectiveAdmin || (canEditFinance && canEditBudgetAndBills),
      canViewMilestonesAndWishlist = effectiveAdmin || (finPerm.canView && canViewMilestonesAndWishlist),
      canEditMilestonesAndWishlist = effectiveAdmin || (canEditFinance && canEditMilestonesAndWishlist),
      canViewAccountsAndCashFlow = effectiveAdmin || (finPerm.canView && canViewAccountsAndCashFlow),
      canEditAccountsAndCashFlow = effectiveAdmin || (canEditFinance && canEditAccountsAndCashFlow),
      canManageHomeBank = effectiveAdmin || canApproveHomeBankTransfers,
      canApproveTransfers = effectiveAdmin || canApproveHomeBankTransfers,
      canManageFamilyAndRoles = effectiveAdmin,
      canUseAiAdvisor = effectiveAdmin || canUseAiAssistant,
      hideHouseholdBankBalances = !effectiveAdmin && hideHouseholdBankBalances,
      lockSaveAndGiveJars = !effectiveAdmin && lockSaveAndGiveJars,
      allowancePaused = allowancePaused,
      maxTransferRequestCents = maxTransferRequestCents
    )
  }

  fun withFinanceAccessMember(access: FinanceAccessMember): MemberPermissionProfile {
    return copy(
      canApproveHomeBankTransfers = access.canApproveTransfers || access.canManageHomeBank,
      canUseAiAssistant = access.canUseAiAdvisor,
      hideHouseholdBankBalances = access.hideHouseholdBankBalances,
      canViewHouseholdOverview = access.canViewHouseholdOverview,
      canViewBudgetAndBills = access.canViewBudgetAndBills,
      canEditBudgetAndBills = access.canEditBudgetAndBills,
      canViewMilestonesAndWishlist = access.canViewMilestonesAndWishlist,
      canEditMilestonesAndWishlist = access.canEditMilestonesAndWishlist,
      canViewAccountsAndCashFlow = access.canViewAccountsAndCashFlow,
      canEditAccountsAndCashFlow = access.canEditAccountsAndCashFlow,
      lockSaveAndGiveJars = access.lockSaveAndGiveJars,
      allowancePaused = access.allowancePaused,
      maxTransferRequestCents = access.maxTransferRequestCents
    )
  }

  companion object {
    fun defaultPermissionForSpace(preset: HouseholdRolePreset, space: GovernanceSpace): SpacePermission {
      return when (preset) {
        HouseholdRolePreset.CO_ADMIN,
        HouseholdRolePreset.ADULT -> SpacePermission(
          canView = true,
          canCreate = true,
          canCheckOff = true,
          editScope = RecordMutationScope.ANY,
          deleteScope = RecordMutationScope.ANY
        )
        HouseholdRolePreset.TEEN -> SpacePermission(
          canView = true,
          canCreate = true,
          canCheckOff = true,
          editScope = RecordMutationScope.OWN_ONLY,
          deleteScope = RecordMutationScope.OWN_ONLY
        )
        HouseholdRolePreset.CHILD -> when (space) {
          GovernanceSpace.KITCHEN,
          GovernanceSpace.CHORES,
          GovernanceSpace.BODY_CARE,
          GovernanceSpace.FINANCE,
          GovernanceSpace.HOME_MAINTENANCE,
          GovernanceSpace.RELATIONSHIPS -> SpacePermission(
            canView = true,
            canCreate = false,
            canCheckOff = true,
            editScope = RecordMutationScope.OWN_ONLY,
            deleteScope = RecordMutationScope.NONE
          )
          GovernanceSpace.WARDROBE,
          GovernanceSpace.LIBRARY_GROWTH,
          GovernanceSpace.WISHLISTS,
          GovernanceSpace.CALENDAR_NOTES,
          GovernanceSpace.GOALS_PROJECTS,
          GovernanceSpace.CHECKLISTS_ROUTINES -> SpacePermission(
            canView = true,
            canCreate = true,
            canCheckOff = true,
            editScope = RecordMutationScope.OWN_ONLY,
            deleteScope = RecordMutationScope.NONE
          )
        }
        HouseholdRolePreset.READ_ONLY -> SpacePermission(
          canView = true,
          canCreate = false,
          canCheckOff = false,
          editScope = RecordMutationScope.NONE,
          deleteScope = RecordMutationScope.NONE
        )
      }
    }

    fun defaultSpaceMapFor(preset: HouseholdRolePreset): Map<GovernanceSpace, SpacePermission> {
      return GovernanceSpace.entries.associateWith { space ->
        defaultPermissionForSpace(preset, space)
      }
    }

    fun fromPreset(
      preset: HouseholdRolePreset,
      memberId: String,
      memberUid: String = "",
      displayName: String = ""
    ): MemberPermissionProfile {
      val isFullAdultOrAdmin = preset == HouseholdRolePreset.CO_ADMIN || preset == HouseholdRolePreset.ADULT
      val isTeen = preset == HouseholdRolePreset.TEEN
      val isChild = preset == HouseholdRolePreset.CHILD
      return MemberPermissionProfile(
        memberId = memberId,
        memberUid = memberUid,
        displayName = displayName,
        rolePreset = preset,
        isCoAdmin = preset == HouseholdRolePreset.CO_ADMIN,
        spacePermissions = defaultSpaceMapFor(preset),
        canApproveChores = isFullAdultOrAdmin,
        canApproveHomeBankTransfers = isFullAdultOrAdmin,
        canManageBudgetsAndSettings = isFullAdultOrAdmin,
        canUseAiAssistant = isFullAdultOrAdmin || isTeen,
        canExportAndPrint = isFullAdultOrAdmin || isTeen,
        rolesVisibilityMode = when (preset) {
          HouseholdRolePreset.CO_ADMIN,
          HouseholdRolePreset.ADULT,
          HouseholdRolePreset.TEEN -> RolesVisibilityMode.ALL_ROLES
          HouseholdRolePreset.CHILD -> RolesVisibilityMode.OWN_ONLY
          HouseholdRolePreset.READ_ONLY -> RolesVisibilityMode.HIDDEN
        },
        parentingHubAccessOverride = null,
        hideHouseholdBankBalances = isTeen || isChild || preset == HouseholdRolePreset.READ_ONLY,
        canViewHouseholdOverview = !isChild,
        canViewBudgetAndBills = isFullAdultOrAdmin || isTeen,
        canEditBudgetAndBills = isFullAdultOrAdmin,
        canViewMilestonesAndWishlist = true,
        canEditMilestonesAndWishlist = isFullAdultOrAdmin || isTeen,
        canViewAccountsAndCashFlow = isFullAdultOrAdmin,
        canEditAccountsAndCashFlow = isFullAdultOrAdmin,
        lockSaveAndGiveJars = isChild,
        allowancePaused = false,
        maxTransferRequestCents = when (preset) {
          HouseholdRolePreset.CO_ADMIN, HouseholdRolePreset.ADULT -> 100_000L
          HouseholdRolePreset.TEEN -> 10_000L
          HouseholdRolePreset.CHILD -> 2_500L
          HouseholdRolePreset.READ_ONLY -> 0L
        }
      )
    }
  }
}

enum class AppLogoMode(val displayName: String, val shortLabel: String) {
  PRESET_ICON("Built-In Emblem", "Emblem"),
  CUSTOM_PHOTO("Uploaded Photo", "Photo"),
  MONOGRAM_BADGE("App Monogram", "Monogram")
}

enum class AppLogoPreset(val displayName: String, val shortLabel: String) {
  BOTANICAL_SPA("Botanical Leaf", "Botanical"),
  SUNLIT_HEARTH("Sunlit Hearth", "Hearth"),
  KITCHEN_CULINARY("Chef Sanctuary", "Culinary"),
  SPARK_WISH("Starlight Spark", "Starlight"),
  COASTAL_HORIZON("Coastal Horizon", "Horizon"),
  SHIELD_CREST("Family Crest", "Crest")
}

enum class LauncherIconPreset(
  val displayName: String,
  val shortLabel: String,
  val tagline: String,
  val aliasSimpleName: String,
  val previewBgArgb: Long,
  val previewFgArgb: Long
) {
  DEFAULT_BOTANICAL(
    displayName = "Royal Indigo Gold",
    shortLabel = "Royal Indigo",
    tagline = "Deep royal indigo with warm gold sanctuary crest",
    aliasSimpleName = "com.example.MainActivityDefaultLauncher",
    previewBgArgb = 0xFF1E1B4B,
    previewFgArgb = 0xFFF59E0B
  ),
  COASTAL_BREEZE(
    displayName = "Coastal Breeze",
    shortLabel = "Coastal",
    tagline = "Ocean slate with golden sun & horizon wave",
    aliasSimpleName = "com.example.MainActivityCoastalLauncher",
    previewBgArgb = 0xFF133447,
    previewFgArgb = 0xFF7DD3FC
  ),
  WARM_TERRACOTTA(
    displayName = "Warm Terracotta",
    shortLabel = "Terracotta",
    tagline = "Baked clay arch with soft apricot hearth",
    aliasSimpleName = "com.example.MainActivityTerracottaLauncher",
    previewBgArgb = 0xFF4A2018,
    previewFgArgb = 0xFFFDBA74
  ),
  SOFT_LAVENDER(
    displayName = "Soft Lavender",
    shortLabel = "Lavender",
    tagline = "Twilight plum with blooming lotus petals",
    aliasSimpleName = "com.example.MainActivityLavenderLauncher",
    previewBgArgb = 0xFF2E1E4A,
    previewFgArgb = 0xFFC4B5FD
  ),
  ESPRESSO_GOLD(
    displayName = "Espresso Gold",
    shortLabel = "Espresso",
    tagline = "Roasted espresso with warm brass compass star",
    aliasSimpleName = "com.example.MainActivityEspressoLauncher",
    previewBgArgb = 0xFF241913,
    previewFgArgb = 0xFFE7C07B
  ),
  EMERALD_HEARTH(
    displayName = "Emerald Hearth",
    shortLabel = "Emerald",
    tagline = "Deep forest emerald with golden botanical home",
    aliasSimpleName = "com.example.MainActivityEmeraldLauncher",
    previewBgArgb = 0xFF103F2F,
    previewFgArgb = 0xFFF5C26B
  ),
  SUNRISE_CORAL(
    displayName = "Sunrise Coral",
    shortLabel = "Sunrise",
    tagline = "Warm sunlit coral roof with golden morning sun",
    aliasSimpleName = "com.example.MainActivitySunriseLauncher",
    previewBgArgb = 0xFFC13F0D,
    previewFgArgb = 0xFFFDE68A
  ),
  MIDNIGHT_AURORA(
    displayName = "Midnight Aurora",
    shortLabel = "Midnight",
    tagline = "Sleek OLED midnight with glowing aurora prism",
    aliasSimpleName = "com.example.MainActivityMidnightLauncher",
    previewBgArgb = 0xFF0F1729,
    previewFgArgb = 0xFF5EEAD4
  )
}

enum class LauncherIconSource(val displayName: String, val shortLabel: String) {
  BUILT_IN_PRESET("Built-In Presets", "Presets"),
  SHARED_LOGO_PHOTO("Use App Logo Photo", "App Logo"),
  CUSTOM_LAUNCHER_PHOTO("Upload Separate Icon", "Custom Photo")
}

enum class LauncherPhotoFrameStyle(
  val displayName: String,
  val shortLabel: String,
  val description: String
) {
  ADAPTIVE_FULL_BLEED(
    displayName = "Full-Bleed Adaptive",
    shortLabel = "Full-Bleed",
    description = "Photo fills the entire launcher shape cleanly"
  ),
  ADAPTIVE_FRAMED_DARK(
    displayName = "Framed Sanctuary Dark",
    shortLabel = "Dark Frame",
    description = "Centered inside safe zone on deep dark backdrop"
  ),
  ADAPTIVE_FRAMED_LIGHT(
    displayName = "Framed Porcelain Light",
    shortLabel = "Light Frame",
    description = "Centered inside safe zone on warm ivory backdrop"
  ),
  ADAPTIVE_FRAMED_MOOD(
    displayName = "Framed Mood Accent",
    shortLabel = "Mood Frame",
    description = "Centered inside safe zone matching your household mood"
  )
}

data class AppBrandingConfig(
  val appName: String = DEFAULT_APP_NAME,
  val appTagline: String = DEFAULT_APP_TAGLINE,
  val logoMode: AppLogoMode = AppLogoMode.PRESET_ICON,
  val logoPreset: AppLogoPreset = AppLogoPreset.BOTANICAL_SPA,
  val logoPhotoBase64: String = "",
  val launcherIconPreset: LauncherIconPreset = LauncherIconPreset.DEFAULT_BOTANICAL,
  val launcherIconSource: LauncherIconSource = LauncherIconSource.BUILT_IN_PRESET,
  val launcherPhotoBase64: String = "",
  val launcherPhotoFrameStyle: LauncherPhotoFrameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FULL_BLEED,
  val launcherIconRevision: Long = 0L,
  val updatedByName: String = "",
  val updatedAtMillis: Long = 0L
) {
  val effectiveAppName: String
    get() = sanitizeAppName(appName).ifBlank { DEFAULT_APP_NAME }

  val effectiveTagline: String
    get() = sanitizeTagline(appTagline).ifBlank { DEFAULT_APP_TAGLINE }

  val hasCustomPhoto: Boolean
    get() = logoMode == AppLogoMode.CUSTOM_PHOTO && logoPhotoBase64.isNotBlank()

  val effectiveLauncherPhotoBase64: String
    get() = when (launcherIconSource) {
      LauncherIconSource.BUILT_IN_PRESET -> ""
      LauncherIconSource.SHARED_LOGO_PHOTO -> logoPhotoBase64.trim()
      LauncherIconSource.CUSTOM_LAUNCHER_PHOTO -> launcherPhotoBase64.trim()
    }

  val hasCustomLauncherPhoto: Boolean
    get() = launcherIconSource != LauncherIconSource.BUILT_IN_PRESET &&
      effectiveLauncherPhotoBase64.isNotBlank()

  val monogramInitials: String
    get() {
      val words = effectiveAppName
        .split(Regex("\\s+"))
        .map { word -> word.filter { it.isLetterOrDigit() } }
        .filter { it.isNotBlank() }
      return when {
        words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        words.size == 1 && words[0].length >= 2 -> "${words[0][0].uppercaseChar()}${words[0][1].uppercaseChar()}"
        words.size == 1 -> words[0].first().uppercaseChar().toString()
        else -> "FO"
      }
    }

  fun sanitized(): AppBrandingConfig {
    val rawName = sanitizeAppName(appName)
    val cleanName = if (rawName.isBlank() || rawName.equals(LEGACY_DEFAULT_APP_NAME, ignoreCase = true)) {
      DEFAULT_APP_NAME
    } else {
      rawName
    }
    val cleanTagline = sanitizeTagline(appTagline).ifBlank { DEFAULT_APP_TAGLINE }
    val rawLogoPhoto = logoPhotoBase64.trim().take(MAX_LOGO_BASE64_CHARS)
    val rawLegacyLauncherPhoto = launcherPhotoBase64.trim().take(MAX_LAUNCHER_ICON_BASE64_CHARS)
    val unifiedPhoto = when {
      rawLogoPhoto.isNotBlank() -> rawLogoPhoto
      logoMode == AppLogoMode.CUSTOM_PHOTO && rawLegacyLauncherPhoto.isNotBlank() -> rawLegacyLauncherPhoto
      launcherIconSource == LauncherIconSource.CUSTOM_LAUNCHER_PHOTO && rawLegacyLauncherPhoto.isNotBlank() ->
        rawLegacyLauncherPhoto
      else -> ""
    }
    val resolvedMode = when {
      logoMode == AppLogoMode.CUSTOM_PHOTO && unifiedPhoto.isBlank() -> AppLogoMode.PRESET_ICON
      launcherIconSource == LauncherIconSource.CUSTOM_LAUNCHER_PHOTO &&
        rawLogoPhoto.isBlank() &&
        rawLegacyLauncherPhoto.isNotBlank() -> AppLogoMode.CUSTOM_PHOTO
      else -> logoMode
    }
    val resolvedLauncherSource = if (resolvedMode == AppLogoMode.CUSTOM_PHOTO && unifiedPhoto.isNotBlank()) {
      LauncherIconSource.SHARED_LOGO_PHOTO
    } else {
      LauncherIconSource.BUILT_IN_PRESET
    }
    return copy(
      appName = cleanName,
      appTagline = cleanTagline,
      logoMode = resolvedMode,
      logoPhotoBase64 = unifiedPhoto,
      launcherIconSource = resolvedLauncherSource,
      launcherPhotoBase64 = "",
      launcherIconRevision = launcherIconRevision.coerceAtLeast(0L),
      updatedByName = updatedByName.trim().take(60),
      updatedAtMillis = updatedAtMillis.coerceAtLeast(0L)
    )
  }

  companion object {
    const val LEGACY_DEFAULT_APP_NAME = "FamilyOS Meal"
    const val DEFAULT_APP_NAME = "FamilyOS"
    const val DEFAULT_APP_TAGLINE = "Household Sanctuary"
    const val MAX_APP_NAME_CHARS = 24
    const val MAX_TAGLINE_CHARS = 48
    const val MAX_LOGO_BASE64_CHARS = 18000
    const val MAX_LAUNCHER_ICON_BASE64_CHARS = 18000

    fun sanitizeAppName(raw: String): String {
      return raw
        .replace(Regex("[\\r\\n\\t]+"), " ")
        .trim()
        .take(MAX_APP_NAME_CHARS)
    }

    fun sanitizeTagline(raw: String): String {
      return raw
        .replace(Regex("[\\r\\n\\t]+"), " ")
        .trim()
        .take(MAX_TAGLINE_CHARS)
    }
  }
}

data class HouseholdQuietHoursConfig(
  val enabled: Boolean = false,
  val startTime: String = "22:00",
  val endTime: String = "07:00",
  val allowUrgentOnly: Boolean = true
)

enum class HouseRuleCategory(val displayName: String, val shortLabel: String) {
  GENERAL("General Home", "General"),
  KITCHEN("Kitchen & Meals", "Kitchen"),
  CHORES("Chores & Cleanup", "Chores"),
  STUDY_QUIET("Study & Quiet Time", "Study"),
  SCREEN_ROUTINE("Screens & Bedtime", "Routines"),
  SHARED_SPACES("Shared Spaces", "Shared")
}

data class HouseholdRule(
  val id: String = "",
  val title: String = "",
  val description: String = "",
  val category: HouseRuleCategory = HouseRuleCategory.GENERAL,
  val pinned: Boolean = false,
  val updatedByName: String = "",
  val updatedAtMillis: Long = 0L
)

enum class AdminAuditCategory(val displayName: String, val shortLabel: String) {
  ACCESS_ROLES("Access & Roles", "Roles"),
  MEMBERS("Members & Invites", "Members"),
  RULES_SPACES("Rules & Spaces", "Rules"),
  RESETS_SYNC("Resets & Sync", "Resets"),
  BRANDING("Branding", "Branding")
}

enum class AdminAuditAction(val displayName: String, val defaultCategory: AdminAuditCategory) {
  ROLE_UPDATED("Role & Permissions Updated", AdminAuditCategory.ACCESS_ROLES),
  CO_ADMIN_CHANGED("Co-Admin Delegation Updated", AdminAuditCategory.ACCESS_ROLES),
  OWNERSHIP_TRANSFERRED("Ownership Transferred", AdminAuditCategory.ACCESS_ROLES),
  MEMBER_APPROVED("Member Join Approved", AdminAuditCategory.MEMBERS),
  MEMBER_DECLINED("Member Join Declined", AdminAuditCategory.MEMBERS),
  MEMBER_REMOVED("Member Removed", AdminAuditCategory.MEMBERS),
  INVITE_CODE_ROTATED("Family Code Rotated", AdminAuditCategory.MEMBERS),
  INVITE_LOCK_TOGGLED("Invite Lock Changed", AdminAuditCategory.MEMBERS),
  HOUSEHOLD_RENAMED("Household Renamed", AdminAuditCategory.RULES_SPACES),
  SPACE_VISIBILITY_CHANGED("Space Visibility Updated", AdminAuditCategory.RULES_SPACES),
  HOUSE_RULES_UPDATED("House Rules Updated", AdminAuditCategory.RULES_SPACES),
  QUIET_HOURS_UPDATED("Quiet Hours Updated", AdminAuditCategory.RULES_SPACES),
  CLEAN_SLATE_RESET("Clean-Slate Space Reset", AdminAuditCategory.RESETS_SYNC),
  BRANDING_UPDATED("App Branding Updated", AdminAuditCategory.BRANDING)
}

data class AdminAuditLogEntry(
  val id: String = "",
  val action: AdminAuditAction = AdminAuditAction.ROLE_UPDATED,
  val category: AdminAuditCategory = action.defaultCategory,
  val actorUid: String = "",
  val actorName: String = "Household Admin",
  val actorRoleBadge: String = "ADMIN",
  val targetLabel: String = "",
  val summary: String = "",
  val timestampMillis: Long = System.currentTimeMillis()
)

data class HouseholdPermissionsPolicy(
  val profilesByMemberId: Map<String, MemberPermissionProfile> = emptyMap(),
  val adminUids: List<String> = emptyList(),
  val lastResetEpochMillis: Long = 0L,
  val lastResetSpaces: List<String> = emptyList(),
  val lastResetByName: String = "",
  val appBranding: AppBrandingConfig = AppBrandingConfig(),
  val enabledSpaces: List<GovernanceSpace> = GovernanceSpace.entries,
  val quietHours: HouseholdQuietHoursConfig = HouseholdQuietHoursConfig(),
  val houseRules: List<HouseholdRule> = emptyList(),
  val invitesLocked: Boolean = false
) {
  fun isSpaceEnabled(space: GovernanceSpace): Boolean =
    enabledSpaces.isEmpty() || space in enabledSpaces

  fun effectiveEnabledSpaces(): Set<GovernanceSpace> =
    if (enabledSpaces.isEmpty()) GovernanceSpace.entries.toSet() else enabledSpaces.toSet()

  fun resolveProfile(
    member: FamilyMember?,
    memberUid: String,
    isFoundingCreator: Boolean
  ): MemberPermissionProfile {
    val memberId = member?.id.orEmpty()
    val byId = if (memberId.isNotBlank()) profilesByMemberId[memberId] else null
    val byUid = if (memberUid.isNotBlank()) {
      profilesByMemberId.values.firstOrNull { it.memberUid == memberUid }
    } else null
    val existing = byId ?: byUid
    val isCoAdmin = isFoundingCreator ||
      (memberUid.isNotBlank() && memberUid in adminUids) ||
      (existing?.isCoAdmin == true)
    if (isFoundingCreator) {
      return MemberPermissionProfile.fromPreset(
        preset = HouseholdRolePreset.CO_ADMIN,
        memberId = memberId,
        memberUid = memberUid,
        displayName = member?.name.orEmpty()
      ).copy(isCoAdmin = true)
    }
    if (existing != null) {
      return if (isCoAdmin && !existing.isCoAdmin) {
        MemberPermissionProfile.fromPreset(
          preset = HouseholdRolePreset.CO_ADMIN,
          memberId = existing.memberId.ifBlank { memberId },
          memberUid = existing.memberUid.ifBlank { memberUid },
          displayName = existing.displayName.ifBlank { member?.name.orEmpty() }
        )
      } else {
        existing.copy(
          memberUid = existing.memberUid.ifBlank { memberUid },
          displayName = member?.name?.takeIf { it.isNotBlank() } ?: existing.displayName,
          isCoAdmin = isCoAdmin
        )
      }
    }
    val preset = HouseholdRolePreset.defaultForMemberRole(
      role = member?.role.orEmpty(),
      isCreator = isFoundingCreator,
      isCoAdmin = isCoAdmin
    )
    return MemberPermissionProfile.fromPreset(
      preset = preset,
      memberId = memberId,
      memberUid = memberUid,
      displayName = member?.name.orEmpty()
    )
  }

  fun toCloudMemberPoliciesMap(): Map<String, Map<String, Any>> {
    val out = LinkedHashMap<String, Map<String, Any>>()
    for (profile in profilesByMemberId.values) {
      val uid = profile.memberUid.trim()
      if (uid.isBlank()) continue
      val capMap = LinkedHashMap<String, Any>()
      capMap["isCoAdmin"] = profile.isCoAdmin
      for (space in GovernanceSpace.entries) {
        val perm = profile.forSpace(space)
        val prefix = space.cloudKeyPrefix
        capMap["${prefix}View"] = perm.canView
        capMap["${prefix}Create"] = perm.canView && perm.canCreate
        capMap["${prefix}CheckOff"] = perm.canView && perm.canCheckOff
        capMap["${prefix}EditScope"] = if (perm.canView) perm.editScope.cloudCode else RecordMutationScope.NONE.cloudCode
        capMap["${prefix}DeleteScope"] = if (perm.canView) perm.deleteScope.cloudCode else RecordMutationScope.NONE.cloudCode
      }
      capMap["canApproveChores"] = profile.isCoAdmin || profile.canApproveChores
      capMap["canApproveHomeBankTransfers"] = profile.isCoAdmin || profile.canApproveHomeBankTransfers
      capMap["canManageSettings"] = profile.isCoAdmin || profile.canManageBudgetsAndSettings
      capMap["canUseAiAssistant"] = profile.isCoAdmin || profile.canUseAiAssistant
      capMap["canExportAndPrint"] = profile.isCoAdmin || profile.canExportAndPrint
      out[uid] = capMap
    }
    return out
  }
}

data class ActorGovernanceContext(
  val actorUid: String = "",
  val actorMemberId: String = "",
  val actorName: String = "Household Member",
  val isFoundingCreator: Boolean = false,
  val isCoAdmin: Boolean = false,
  val effectiveProfile: MemberPermissionProfile = MemberPermissionProfile.fromPreset(
    HouseholdRolePreset.ADULT,
    memberId = ""
  ),
  val isPreviewMode: Boolean = false,
  val previewTargetMemberId: String = "",
  val previewTargetName: String = "",
  val realActorIsAdmin: Boolean = false
) {
  val isAdmin: Boolean
    get() = if (isPreviewMode) {
      effectiveProfile.isCoAdmin
    } else {
      isFoundingCreator || isCoAdmin || effectiveProfile.isCoAdmin
    }

  val roleBadgeLabel: String
    get() = when {
      isFoundingCreator && !isPreviewMode -> "CREATOR ADMIN"
      isAdmin -> "CO-ADMIN"
      else -> effectiveProfile.rolePreset.badgeLabel
    }

  fun canView(space: GovernanceSpace): Boolean =
    isAdmin || effectiveProfile.forSpace(space).canView

  fun isSpaceVisibleInNav(space: GovernanceSpace, policy: HouseholdPermissionsPolicy): Boolean =
    policy.isSpaceEnabled(space) && canView(space)

  fun canCreate(space: GovernanceSpace): Boolean =
    isAdmin || (effectiveProfile.forSpace(space).canView && effectiveProfile.forSpace(space).canCreate)

  fun canCheckOff(space: GovernanceSpace): Boolean =
    isAdmin || (effectiveProfile.forSpace(space).canView && effectiveProfile.forSpace(space).canCheckOff)

  fun canApproveChores(): Boolean =
    isAdmin || effectiveProfile.canApproveChores

  fun canApproveHomeBankTransfers(): Boolean =
    isAdmin || effectiveProfile.canApproveHomeBankTransfers

  fun canManageSettingsAndBudgets(): Boolean =
    isAdmin || effectiveProfile.canManageBudgetsAndSettings

  fun canUseAiAssistant(): Boolean =
    isAdmin || effectiveProfile.canUseAiAssistant

  fun canExportAndPrint(): Boolean =
    isAdmin || effectiveProfile.canExportAndPrint

  fun canResetData(): Boolean = isAdmin

  fun canManageMemberPermissions(): Boolean = isAdmin || (isPreviewMode && realActorIsAdmin)

  fun canPromoteCoAdmins(): Boolean = isFoundingCreator && !isPreviewMode

  fun canTransferOwnership(): Boolean = isFoundingCreator && !isPreviewMode

  fun canRemoveMembers(): Boolean = isFoundingCreator && !isPreviewMode

  fun canManageInvites(): Boolean = isFoundingCreator && !isPreviewMode

  fun canManageHouseRulesAndSpaces(): Boolean = isAdmin

  fun effectiveRolesVisibility(): RolesVisibilityMode =
    if (isAdmin) RolesVisibilityMode.ALL_ROLES else effectiveProfile.rolesVisibilityMode

  fun canViewRolesCharter(): Boolean =
    isAdmin || effectiveProfile.rolesVisibilityMode != RolesVisibilityMode.HIDDEN

  fun canViewOtherMembersRoles(): Boolean =
    isAdmin || effectiveProfile.rolesVisibilityMode == RolesVisibilityMode.ALL_ROLES

  fun canAccessParentingSystem(hasParentingRoleTitle: Boolean): Boolean =
    isAdmin || (effectiveProfile.parentingHubAccessOverride ?: hasParentingRoleTitle)

  fun canManageHouseholdRoles(): Boolean = isAdmin

  fun canClearAuditLogs(): Boolean = isFoundingCreator && !isPreviewMode

  fun isRecordOwnedByActor(
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    if (actorUid.isNotBlank() && createdByUid.isNotBlank()) {
      return actorUid == createdByUid
    }
    if (actorMemberId.isNotBlank() && createdByMemberId.isNotBlank()) {
      return actorMemberId == createdByMemberId
    }
    if (createdByUid.isBlank() && createdByMemberId.isBlank()) {
      return createdByName.isNotBlank() && createdByName.equals(actorName, ignoreCase = true)
    }
    return false
  }

  fun canEdit(
    space: GovernanceSpace,
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    if (isAdmin) return true
    val perm = effectiveProfile.forSpace(space)
    if (!perm.canView) return false
    return when (perm.editScope) {
      RecordMutationScope.NONE -> false
      RecordMutationScope.OWN_ONLY -> isRecordOwnedByActor(createdByUid, createdByMemberId, createdByName)
      RecordMutationScope.ANY -> true
    }
  }

  fun canDelete(
    space: GovernanceSpace,
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    if (isAdmin) return true
    val perm = effectiveProfile.forSpace(space)
    if (!perm.canView) return false
    return when (perm.deleteScope) {
      RecordMutationScope.NONE -> false
      RecordMutationScope.OWN_ONLY -> isRecordOwnedByActor(createdByUid, createdByMemberId, createdByName)
      RecordMutationScope.ANY -> true
    }
  }

  /**
   * Creator + Admin ownership lock (fallback when space is not specified):
   * - Founding Creator and promoted Co-Admins can edit or delete any household item.
   * - Non-admin members can ONLY edit or delete items they created themselves.
   */
  fun canEditOrDelete(
    createdByUid: String = "",
    createdByMemberId: String = "",
    createdByName: String = ""
  ): Boolean {
    if (isAdmin) return true
    return isRecordOwnedByActor(createdByUid, createdByMemberId, createdByName)
  }

  fun explainEditLockReason(createdByName: String = ""): String {
    val ownerLabel = createdByName.trim().ifBlank { "its creator" }
    return "Locked: Only $ownerLabel or an Admin can edit or delete this item."
  }

  fun explainSpaceEditLockReason(space: GovernanceSpace, createdByName: String = ""): String {
    val perm = effectiveProfile.forSpace(space)
    return when {
      !perm.canView -> "Hidden: You do not have view access to ${space.shortLabel}."
      perm.editScope == RecordMutationScope.NONE ->
        "Edit Locked: Editing items in ${space.shortLabel} is disabled for your role."
      else -> {
        val ownerLabel = createdByName.trim().ifBlank { "its creator" }
        "Edit Locked: You can only edit your own items in ${space.shortLabel} (created by $ownerLabel)."
      }
    }
  }

  fun explainSpaceDeleteLockReason(space: GovernanceSpace, createdByName: String = ""): String {
    val perm = effectiveProfile.forSpace(space)
    return when {
      !perm.canView -> "Hidden: You do not have view access to ${space.shortLabel}."
      perm.deleteScope == RecordMutationScope.NONE ->
        "Delete Locked: Deleting items in ${space.shortLabel} is disabled for your role."
      else -> {
        val ownerLabel = createdByName.trim().ifBlank { "its creator" }
        "Delete Locked: You can only delete your own items in ${space.shortLabel} (created by $ownerLabel)."
      }
    }
  }

  fun explainCreateLockReason(space: GovernanceSpace): String {
    return "Restricted: Ask an Admin to enable adding items in ${space.shortLabel}."
  }

  fun explainCheckOffLockReason(space: GovernanceSpace): String {
    return "View Only: Ask an Admin to enable checking off tasks in ${space.shortLabel}."
  }
}

object GovernancePolicySerializer {
  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val adapter by lazy {
    moshi.adapter(HouseholdPermissionsPolicy::class.java)
  }

  fun toJson(policy: HouseholdPermissionsPolicy): String {
    return runCatching { adapter.toJson(policy) }.getOrDefault("{}")
  }

  /**
   * Produces a guaranteed valid JSON string under [maxChars] for Firestore's `workspace/permissions`
   * document (rules cap `policyJson` at 64,000 chars), preserving sanitized [AppBrandingConfig]
   * without ever slicing JSON mid-string.
   */
  fun toBoundedCloudJson(
    policy: HouseholdPermissionsPolicy,
    maxChars: Int = 62000
  ): String {
    val sanitizedPolicy = policy.copy(
      appBranding = policy.appBranding.sanitized(),
      houseRules = policy.houseRules.take(40)
    )
    val fullJson = toJson(sanitizedPolicy)
    if (fullJson.length <= maxChars) return fullJson

    val trimmedProfiles = sanitizedPolicy.copy(
      profilesByMemberId = sanitizedPolicy.profilesByMemberId.entries
        .take(15)
        .associate { it.key to it.value },
      houseRules = sanitizedPolicy.houseRules.take(20)
    )
    val trimmedJson = toJson(trimmedProfiles)
    if (trimmedJson.length <= maxChars) return trimmedJson

    val reducedLogo = trimmedProfiles.copy(
      appBranding = trimmedProfiles.appBranding.copy(
        logoPhotoBase64 = trimmedProfiles.appBranding.logoPhotoBase64.take(8000)
      ).sanitized()
    )
    val reducedJson = toJson(reducedLogo)
    if (reducedJson.length <= maxChars) return reducedJson

    return toJson(
      reducedLogo.copy(
        appBranding = reducedLogo.appBranding.copy(
          logoMode = AppLogoMode.PRESET_ICON,
          logoPhotoBase64 = "",
          launcherIconSource = LauncherIconSource.BUILT_IN_PRESET
        )
      )
    )
  }

  fun fromJson(raw: String?): HouseholdPermissionsPolicy {
    if (raw.isNullOrBlank()) return HouseholdPermissionsPolicy()
    return runCatching { adapter.fromJson(raw) }.getOrNull() ?: HouseholdPermissionsPolicy()
  }
}

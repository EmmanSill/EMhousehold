package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.local.AppDatabase
import com.example.familyos.data.local.SettingsStorageManager
import com.example.familyos.data.remote.CloudHouseholdPermissions
import com.example.familyos.data.repository.MealPlanningRepository
import com.example.familyos.domain.AppBrandingController
import com.example.familyos.domain.HomeIconPinResult
import com.example.familyos.model.ActorGovernanceContext
import com.example.familyos.model.AppBrandingConfig
import com.example.familyos.model.AppLogoMode
import com.example.familyos.model.AppLogoPreset
import com.example.familyos.model.BodyCareProduct
import com.example.familyos.model.ChoreStatus
import com.example.familyos.model.FamilyMember
import com.example.familyos.model.GovernancePolicySerializer
import com.example.familyos.model.GovernanceSpace
import com.example.familyos.model.HouseholdChore
import com.example.familyos.model.HouseholdPermissionsPolicy
import com.example.familyos.model.HouseholdRolePreset
import com.example.familyos.model.InventoryCategory
import com.example.familyos.model.InventoryItem
import com.example.familyos.model.LauncherIconPreset
import com.example.familyos.model.LauncherIconSource
import com.example.familyos.model.LauncherPhotoFrameStyle
import com.example.familyos.model.MemberPermissionProfile
import com.example.familyos.model.Recipe
import com.example.familyos.model.RecipeCategory
import com.example.familyos.model.RecordMutationScope
import com.example.familyos.model.ResettableSpace
import com.example.familyos.model.SpacePermission
import com.example.familyos.model.SpaceWorkspace
import com.example.familyos.model.StorageLocation
import com.example.familyos.model.WardrobeItem
import com.example.familyos.model.WishlistItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.ByteArrayOutputStream
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GovernancePolicyAndResetTest {

  @Test
  fun resolveProfile_respectsRolePresetsPerSpaceOverridesAndCoAdminPromotion() {
    val creator = FamilyMember(id = "mem_creator", name = "Sarah", role = "Parent", linkedUid = "uid_creator")
    val partner = FamilyMember(id = "mem_partner", name = "Mark", role = "Partner", linkedUid = "uid_partner")
    val teen = FamilyMember(id = "mem_teen", name = "Maya", role = "Teen", linkedUid = "uid_teen")
    val child = FamilyMember(id = "mem_child", name = "Leo", role = "Child", linkedUid = "uid_child")
    val guest = FamilyMember(id = "mem_guest", name = "Aunt Jo", role = "Guest", linkedUid = "uid_guest")

    val customChildOverride = MemberPermissionProfile.fromPreset(
      preset = HouseholdRolePreset.CHILD,
      memberId = child.id,
      memberUid = child.linkedUid,
      displayName = child.name
    ).let { base ->
      base.copy(
        spacePermissions = base.spacePermissions + (
          GovernanceSpace.CHORES to SpacePermission(canView = true, canCreate = true, canCheckOff = true)
        )
      )
    }

    val policy = HouseholdPermissionsPolicy(
      profilesByMemberId = mapOf(child.id to customChildOverride),
      adminUids = listOf(partner.linkedUid)
    )

    // Founding creator always resolves as Co-Admin with full access
    val creatorProfile = policy.resolveProfile(creator, creator.linkedUid, isFoundingCreator = true)
    assertTrue(creatorProfile.isCoAdmin)
    assertEquals(HouseholdRolePreset.CO_ADMIN, creatorProfile.rolePreset)
    assertTrue(creatorProfile.canApproveChores)
    assertTrue(creatorProfile.canManageBudgetsAndSettings)

    // Promoted partner via adminUids gets Co-Admin preset & system powers
    val partnerProfile = policy.resolveProfile(partner, partner.linkedUid, isFoundingCreator = false)
    assertTrue(partnerProfile.isCoAdmin)
    assertEquals(HouseholdRolePreset.CO_ADMIN, partnerProfile.rolePreset)

    // Teen gets default Teen permissions (can create/check off, no chore approval or budget settings)
    val teenProfile = policy.resolveProfile(teen, teen.linkedUid, isFoundingCreator = false)
    assertFalse(teenProfile.isCoAdmin)
    assertEquals(HouseholdRolePreset.TEEN, teenProfile.rolePreset)
    assertTrue(teenProfile.forSpace(GovernanceSpace.KITCHEN).canCreate)
    assertFalse(teenProfile.canApproveChores)
    assertFalse(teenProfile.canManageBudgetsAndSettings)

    // Child uses saved per-space override for CHORES while retaining CHILD Kitchen restriction
    val childProfile = policy.resolveProfile(child, child.linkedUid, isFoundingCreator = false)
    assertEquals(HouseholdRolePreset.CHILD, childProfile.rolePreset)
    assertFalse(childProfile.forSpace(GovernanceSpace.KITCHEN).canCreate)
    assertTrue(childProfile.forSpace(GovernanceSpace.CHORES).canCreate)
    assertTrue(childProfile.forSpace(GovernanceSpace.WARDROBE).canCreate)

    // Read-only guest can view all spaces, cannot create, check off, edit, or delete anywhere
    val guestProfile = policy.resolveProfile(guest, guest.linkedUid, isFoundingCreator = false)
    assertEquals(HouseholdRolePreset.READ_ONLY, guestProfile.rolePreset)
    assertEquals(12, GovernanceSpace.entries.size)
    GovernanceSpace.entries.forEach { space ->
      val perm = guestProfile.forSpace(space)
      assertTrue(perm.canView)
      assertFalse(perm.canCreate)
      assertFalse(perm.canCheckOff)
      assertEquals(RecordMutationScope.NONE, perm.editScope)
      assertEquals(RecordMutationScope.NONE, perm.deleteScope)
    }
  }

  @Test
  fun actorGovernanceContext_enforcesSpaceCapabilitiesAndSystemPrivileges() {
    val creatorContext = ActorGovernanceContext(
      actorUid = "uid_creator",
      actorMemberId = "mem_creator",
      actorName = "Sarah",
      isFoundingCreator = true,
      isCoAdmin = true,
      effectiveProfile = MemberPermissionProfile.fromPreset(HouseholdRolePreset.CO_ADMIN, "mem_creator", "uid_creator", "Sarah")
    )
    assertTrue(creatorContext.isAdmin)
    assertEquals("CREATOR ADMIN", creatorContext.roleBadgeLabel)
    assertTrue(creatorContext.canResetData())
    assertTrue(creatorContext.canManageMemberPermissions())
    assertTrue(creatorContext.canPromoteCoAdmins())
    assertTrue(creatorContext.canApproveChores())
    assertTrue(creatorContext.canManageSettingsAndBudgets())

    val coAdminContext = ActorGovernanceContext(
      actorUid = "uid_partner",
      actorMemberId = "mem_partner",
      actorName = "Mark",
      isFoundingCreator = false,
      isCoAdmin = true,
      effectiveProfile = MemberPermissionProfile.fromPreset(HouseholdRolePreset.CO_ADMIN, "mem_partner", "uid_partner", "Mark")
    )
    assertTrue(coAdminContext.isAdmin)
    assertEquals("CO-ADMIN", coAdminContext.roleBadgeLabel)
    assertTrue(coAdminContext.canResetData())
    assertTrue(coAdminContext.canManageMemberPermissions())
    assertFalse(coAdminContext.canPromoteCoAdmins())

    val restrictedProfile = MemberPermissionProfile(
      memberId = "mem_child",
      memberUid = "uid_child",
      displayName = "Leo",
      rolePreset = HouseholdRolePreset.CHILD,
      isCoAdmin = false,
      spacePermissions = mapOf(
        GovernanceSpace.KITCHEN to SpacePermission(canView = true, canCreate = false, canCheckOff = true),
        GovernanceSpace.CHORES to SpacePermission(canView = true, canCreate = false, canCheckOff = true),
        GovernanceSpace.WARDROBE to SpacePermission(canView = false, canCreate = false, canCheckOff = false),
        GovernanceSpace.BODY_CARE to SpacePermission(canView = true, canCreate = false, canCheckOff = false),
        GovernanceSpace.WISHLISTS to SpacePermission(canView = true, canCreate = true, canCheckOff = true)
      ),
      canApproveChores = false,
      canManageBudgetsAndSettings = false
    )
    val childContext = ActorGovernanceContext(
      actorUid = "uid_child",
      actorMemberId = "mem_child",
      actorName = "Leo",
      isFoundingCreator = false,
      isCoAdmin = false,
      effectiveProfile = restrictedProfile
    )
    assertFalse(childContext.isAdmin)
    assertEquals("CHILD", childContext.roleBadgeLabel)
    assertFalse(childContext.canResetData())
    assertFalse(childContext.canManageMemberPermissions())
    assertFalse(childContext.canPromoteCoAdmins())
    assertFalse(childContext.canApproveChores())
    assertFalse(childContext.canManageSettingsAndBudgets())
    assertTrue(childContext.canView(GovernanceSpace.KITCHEN))
    assertFalse(childContext.canCreate(GovernanceSpace.KITCHEN))
    assertTrue(childContext.canCheckOff(GovernanceSpace.KITCHEN))
    assertFalse(childContext.canView(GovernanceSpace.WARDROBE))
    assertFalse(childContext.canCheckOff(GovernanceSpace.BODY_CARE))
    assertTrue(childContext.canCreate(GovernanceSpace.WISHLISTS))
  }

  @Test
  fun actorGovernanceContext_creatorOwnershipLockAllowsCreatorAndAdminsOnly() {
    val foundingAdmin = ActorGovernanceContext(
      actorUid = "uid_sarah",
      actorMemberId = "mem_sarah",
      actorName = "Sarah",
      isFoundingCreator = true
    )
    val coAdmin = ActorGovernanceContext(
      actorUid = "uid_mark",
      actorMemberId = "mem_mark",
      actorName = "Mark",
      isCoAdmin = true
    )
    val memberMaya = ActorGovernanceContext(
      actorUid = "uid_maya",
      actorMemberId = "mem_maya",
      actorName = "Maya"
    )
    val memberLeo = ActorGovernanceContext(
      actorUid = "uid_leo",
      actorMemberId = "mem_leo",
      actorName = "Leo"
    )

    // Item created by Maya
    assertTrue(memberMaya.canEditOrDelete("uid_maya", "mem_maya", "Maya"))
    assertFalse(memberLeo.canEditOrDelete("uid_maya", "mem_maya", "Maya"))
    assertTrue(foundingAdmin.canEditOrDelete("uid_maya", "mem_maya", "Maya"))
    assertTrue(coAdmin.canEditOrDelete("uid_maya", "mem_maya", "Maya"))

    // Local-only memberId match when UID is blank
    assertTrue(memberMaya.canEditOrDelete("", "mem_maya", "Maya"))
    assertFalse(memberLeo.canEditOrDelete("", "mem_maya", "Maya"))

    // Legacy unattributed item: name match allowed for matching actor, blocked for others, allowed for Admins
    assertTrue(memberMaya.canEditOrDelete("", "", "Maya"))
    assertFalse(memberLeo.canEditOrDelete("", "", "Maya"))
    assertFalse(memberLeo.canEditOrDelete("", "", ""))
    assertTrue(coAdmin.canEditOrDelete("", "", ""))
  }

  @Test
  fun governancePolicySerializer_roundTripAndCloudPolicyConversion() {
    val policy = HouseholdPermissionsPolicy(
      profilesByMemberId = mapOf(
        "mem_partner" to MemberPermissionProfile.fromPreset(
          preset = HouseholdRolePreset.CO_ADMIN,
          memberId = "mem_partner",
          memberUid = "uid_partner",
          displayName = "Mark"
        ),
        "mem_teen" to MemberPermissionProfile(
          memberId = "mem_teen",
          memberUid = "uid_teen",
          displayName = "Maya",
          rolePreset = HouseholdRolePreset.TEEN,
          isCoAdmin = false,
          spacePermissions = mapOf(
            GovernanceSpace.KITCHEN to SpacePermission(canView = true, canCreate = false, canCheckOff = true),
            GovernanceSpace.CHORES to SpacePermission(canView = true, canCreate = true, canCheckOff = true),
            GovernanceSpace.WARDROBE to SpacePermission(canView = true, canCreate = true, canCheckOff = true),
            GovernanceSpace.BODY_CARE to SpacePermission(canView = true, canCreate = true, canCheckOff = true),
            GovernanceSpace.WISHLISTS to SpacePermission(canView = true, canCreate = true, canCheckOff = true)
          ),
          canApproveChores = false,
          canManageBudgetsAndSettings = false
        )
      ),
      adminUids = listOf("uid_partner"),
      lastResetEpochMillis = 1764230400000L,
      lastResetSpaces = listOf("KITCHEN", "WISHLISTS"),
      lastResetByName = "Sarah"
    )

    val json = GovernancePolicySerializer.toJson(policy)
    val decoded = GovernancePolicySerializer.fromJson(json)
    assertEquals(policy, decoded)
    assertEquals(HouseholdPermissionsPolicy(), GovernancePolicySerializer.fromJson("{invalid-json"))

    val cloudMap = policy.toCloudMemberPoliciesMap()
    assertEquals(true, cloudMap["uid_partner"]?.get("isCoAdmin"))
    assertEquals("ANY", cloudMap["uid_partner"]?.get("kitchenEditScope"))
    assertEquals("ANY", cloudMap["uid_partner"]?.get("kitchenDeleteScope"))
    assertEquals(false, cloudMap["uid_teen"]?.get("kitchenCreate"))
    assertEquals(true, cloudMap["uid_teen"]?.get("kitchenCheckOff"))
    assertEquals("OWN_ONLY", cloudMap["uid_teen"]?.get("kitchenEditScope"))
    assertEquals("OWN_ONLY", cloudMap["uid_teen"]?.get("kitchenDeleteScope"))
    assertEquals(false, cloudMap["uid_teen"]?.get("canApproveChores"))

    val cloudDoc = CloudHouseholdPermissions(
      id = "permissions",
      householdId = "hh_1",
      adminUids = listOf("uid_partner"),
      policyJson = json,
      memberPolicies = cloudMap,
      lastResetEpochMillis = 1764230400000L,
      lastResetSpaces = listOf("KITCHEN", "WISHLISTS"),
      lastResetByName = "Sarah"
    )
    val domainFromCloud = cloudDoc.toDomainModel()
    assertEquals(listOf("uid_partner"), domainFromCloud.adminUids)
    assertEquals(1764230400000L, domainFromCloud.lastResetEpochMillis)
    assertEquals(listOf("KITCHEN", "WISHLISTS"), domainFromCloud.lastResetSpaces)
    assertEquals("Sarah", domainFromCloud.lastResetByName)
    assertEquals(false, domainFromCloud.profilesByMemberId["mem_teen"]?.forSpace(GovernanceSpace.KITCHEN)?.canCreate)
  }

  @Test
  fun migration13To14_addsAttributionColumnsAndPreservesExistingRows() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_migration_13_14.db")
    if (dbFile.exists()) dbFile.delete()

    val sqliteDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      // Create minimal v13 schemas for attributed tables + chore_rewards + family_members
      sqliteDb.execSQL(
        """
        CREATE TABLE recipes (
          id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL,
          category TEXT NOT NULL, prepTimeMinutes INTEGER NOT NULL, cookTimeMinutes INTEGER NOT NULL,
          servings INTEGER NOT NULL, imageUri TEXT NOT NULL, estimatedCostCents INTEGER NOT NULL,
          calories INTEGER NOT NULL, proteinGrams INTEGER NOT NULL, carbsGrams INTEGER NOT NULL,
          fatGrams INTEGER NOT NULL, ingredientsJson TEXT NOT NULL, instructionsJson TEXT NOT NULL,
          tagsJson TEXT NOT NULL, isFavorite INTEGER NOT NULL, isArchived INTEGER NOT NULL,
          cardStyleSerialized TEXT NOT NULL
        )
        """.trimIndent()
      )
      sqliteDb.execSQL(
        """
        INSERT INTO recipes VALUES (
          'rec_1', 'Herb Salmon', 'Baked', 'DINNER', 10, 15, 4, '', 1200,
          450, 32, 12, 24, '[]', '[]', '[]', 1, 0, ''
        )
        """.trimIndent()
      )
      sqliteDb.execSQL(
        "CREATE TABLE planned_meals (id TEXT NOT NULL PRIMARY KEY, dateString TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE inventory_items (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE grocery_items (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE food_waste_records (id TEXT NOT NULL PRIMARY KEY, itemName TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE household_chores (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE chore_supplies (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE wardrobe_items (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE wardrobe_outfits (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE wardrobe_capsules (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE body_care_routines (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE body_care_products (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE body_care_logs (id TEXT NOT NULL PRIMARY KEY, routineId TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE wishlist_items (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE chore_rewards (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, createdByName TEXT NOT NULL)"
      )
      sqliteDb.execSQL(
        "CREATE TABLE family_members (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, role TEXT NOT NULL)"
      )
      sqliteDb.execSQL("INSERT INTO family_members VALUES ('mem_1', 'Sarah', 'Parent')")
      sqliteDb.version = 13
    } finally {
      sqliteDb.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(14) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_13_14.migrate(db)
          }
        })
        .build()
    )
    try {
      val migratedDb = openHelper.writableDatabase
      migratedDb.query("SELECT id, title, createdByUid, createdByMemberId, createdByName FROM recipes WHERE id = 'rec_1'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("Herb Salmon", c.getString(1))
        assertEquals("", c.getString(2))
        assertEquals("", c.getString(3))
        assertEquals("", c.getString(4))
      }
      migratedDb.query("SELECT id, name, linkedUid FROM family_members WHERE id = 'mem_1'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("Sarah", c.getString(1))
        assertEquals("", c.getString(2))
      }
      migratedDb.query("SELECT createdByUid, createdByMemberId FROM chore_rewards").use { c ->
        assertEquals(2, c.columnCount)
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }
  }

  @Test
  fun wipeSpacesData_wipesTargetedSpacesOnlyAndPreservesRosterWithoutReseeding() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.createInMemoryDatabase(context)
    val repo = MealPlanningRepository(db)
    try {
      // Seed one record per space + 1 family member
      repo.saveFamilyMember(
        FamilyMember(id = "mem_creator", name = "Sarah", role = "Parent", linkedUid = "uid_sarah")
      )
      repo.saveRecipe(
        Recipe(
          id = "rec_test",
          title = "Garlic Pasta",
          description = "Simple",
          category = RecipeCategory.DINNER,
          prepTimeMinutes = 10,
          cookTimeMinutes = 15,
          servings = 2,
          createdByUid = "uid_sarah",
          createdByMemberId = "mem_creator",
          createdByName = "Sarah"
        )
      )
      repo.saveInventoryItem(
        InventoryItem(
          id = "inv_test",
          name = "Olive Oil",
          category = InventoryCategory.PANTRY,
          location = StorageLocation.PANTRY,
          quantity = 1.0,
          unit = "bottle"
        )
      )
      repo.saveChore(
        HouseholdChore(
          id = "chore_test",
          title = "Wipe counters",
          dueDateString = "2026-11-27",
          status = ChoreStatus.PENDING
        )
      )
      repo.saveWardrobeItem(
        WardrobeItem(
          id = "ward_test",
          name = "Linen Shirt",
          ownerMemberId = "mem_creator",
          ownerMemberName = "Sarah"
        )
      )
      repo.saveBodyCareProduct(
        BodyCareProduct(
          id = "prod_test",
          name = "Gentle Cleanser",
          ownerMemberId = "mem_creator",
          ownerMemberName = "Sarah"
        )
      )
      repo.saveWishlistItem(
        WishlistItem(
          id = "wish_test",
          space = SpaceWorkspace.KITCHEN,
          title = "Glass Spice Jars"
        )
      )

      // 1. Partial reset: wipe KITCHEN only
      repo.wipeSpacesData(setOf(ResettableSpace.KITCHEN), wipeMemberProfiles = false)
      assertTrue(repo.getCurrentRecipesSnapshot().isEmpty())
      assertTrue(repo.getCurrentInventorySnapshot().isEmpty())
      assertEquals(1, repo.getCurrentChoresSnapshot().size)
      assertEquals(1, repo.getCurrentWardrobeItemsSnapshot().size)
      assertEquals(1, repo.getCurrentBodyCareProductsSnapshot().size)
      assertEquals(1, repo.getCurrentWishlistItemsSnapshot().size)
      assertEquals(1, repo.getCurrentMembersSnapshot().size)

      // 2. Full reset across all spaces: wipes everything cleanly with zero sample re-seeding, roster kept
      repo.wipeSpacesData(ResettableSpace.entries.toSet(), wipeMemberProfiles = false)
      assertTrue(repo.getCurrentRecipesSnapshot().isEmpty())
      assertTrue(repo.getCurrentChoresSnapshot().isEmpty())
      assertTrue(repo.getCurrentWardrobeItemsSnapshot().isEmpty())
      assertTrue(repo.getCurrentBodyCareProductsSnapshot().isEmpty())
      assertTrue(repo.getCurrentWishlistItemsSnapshot().isEmpty())
      assertEquals(1, repo.getCurrentMembersSnapshot().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun appBrandingConfig_sanitizesPlaySafeBoundsAndMonogramInitials() {
    val raw = AppBrandingConfig(
      appName = "   Rivera\n\tSanctuary Ultra Long App Title   ",
      appTagline = "  Warm  Meals\nEvery Day  ",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPreset = AppLogoPreset.COASTAL_HORIZON,
      logoPhotoBase64 = "   ",
      launcherIconPreset = LauncherIconPreset.WARM_TERRACOTTA,
      updatedByName = "  Sarah  ",
      updatedAtMillis = -10L
    )
    val sanitized = raw.sanitized()
    assertTrue(sanitized.effectiveAppName.length <= AppBrandingConfig.MAX_APP_NAME_CHARS)
    assertFalse(sanitized.effectiveAppName.contains("\n"))
    assertEquals("Rivera Sanctuary Ultra L", sanitized.effectiveAppName)
    assertEquals("Warm  Meals Every Day", sanitized.effectiveTagline)
    // Blank custom photo safely falls back to PRESET_ICON mode
    assertEquals(AppLogoMode.PRESET_ICON, sanitized.logoMode)
    assertEquals(AppLogoPreset.COASTAL_HORIZON, sanitized.logoPreset)
    assertEquals("RS", sanitized.monogramInitials)
    assertEquals("Sarah", sanitized.updatedByName)
    assertEquals(0L, sanitized.updatedAtMillis)

    val singleWord = AppBrandingConfig(appName = "Hearth").sanitized()
    assertEquals("HE", singleWord.monogramInitials)

    val blankFallback = AppBrandingConfig(appName = "   ").sanitized()
    assertEquals(AppBrandingConfig.DEFAULT_APP_NAME, blankFallback.effectiveAppName)
    assertEquals("FA", blankFallback.monogramInitials)
  }

  @Test
  fun governancePolicySerializer_preservesAppBrandingAcrossCloudSync() {
    val branding = AppBrandingConfig(
      appName = "Rivera Hearth",
      appTagline = "Calm Home Operating System",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPreset = AppLogoPreset.SUNLIT_HEARTH,
      logoPhotoBase64 = "UklGRg==",
      launcherIconPreset = LauncherIconPreset.ESPRESSO_GOLD,
      updatedByName = "Mark",
      updatedAtMillis = 1764230450000L
    )
    val policy = HouseholdPermissionsPolicy(
      adminUids = listOf("uid_creator", "uid_mark"),
      appBranding = branding
    )

    val json = GovernancePolicySerializer.toJson(policy)
    val decoded = GovernancePolicySerializer.fromJson(json)
    assertEquals(branding, decoded.appBranding)

    val cloudDoc = CloudHouseholdPermissions(
      id = "permissions",
      householdId = "hh_1",
      adminUids = listOf("uid_creator", "uid_mark"),
      policyJson = json
    )
    val hydrated = cloudDoc.toDomainModel()
    assertEquals("Rivera Hearth", hydrated.appBranding.effectiveAppName)
    assertEquals("Calm Home Operating System", hydrated.appBranding.effectiveTagline)
    assertEquals(AppLogoMode.CUSTOM_PHOTO, hydrated.appBranding.logoMode)
    assertEquals("UklGRg==", hydrated.appBranding.logoPhotoBase64)
    assertEquals(LauncherIconPreset.ESPRESSO_GOLD, hydrated.appBranding.launcherIconPreset)
    assertEquals("Mark", hydrated.appBranding.updatedByName)
  }

  @Test
  fun appBrandingController_switchesLauncherIconAliasPresetSafely() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(AppBrandingController.applyLauncherIconPreset(context, LauncherIconPreset.COASTAL_BREEZE))
    assertEquals(LauncherIconPreset.COASTAL_BREEZE, AppBrandingController.readActiveLauncherIconPreset(context))

    assertTrue(AppBrandingController.applyLauncherIconPreset(context, LauncherIconPreset.DEFAULT_BOTANICAL))
    assertEquals(LauncherIconPreset.DEFAULT_BOTANICAL, AppBrandingController.readActiveLauncherIconPreset(context))
  }

  @Test
  fun appBrandingConfig_resolvesSharedAndDedicatedCustomLauncherIconsAcrossSync() {
    // Unified auto-binding: CUSTOM_PHOTO automatically sets launcherIconSource to SHARED_LOGO_PHOTO
    val uploadedLogo = AppBrandingConfig(
      appName = "Rivera Home",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = "UklGRgLogo==",
      launcherIconSource = LauncherIconSource.BUILT_IN_PRESET,
      launcherPhotoFrameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_MOOD,
      launcherIconRevision = 1764230900000L
    ).sanitized()
    assertTrue(uploadedLogo.hasCustomLauncherPhoto)
    assertEquals("UklGRgLogo==", uploadedLogo.effectiveLauncherPhotoBase64)
    assertEquals(LauncherIconSource.SHARED_LOGO_PHOTO, uploadedLogo.launcherIconSource)
    assertEquals("", uploadedLogo.launcherPhotoBase64)

    // Legacy dedicated launcherPhotoBase64 migrates seamlessly into unified logoPhotoBase64
    val migratedLegacy = AppBrandingConfig(
      appName = "Rivera Home",
      logoMode = AppLogoMode.PRESET_ICON,
      logoPhotoBase64 = "",
      launcherIconSource = LauncherIconSource.CUSTOM_LAUNCHER_PHOTO,
      launcherPhotoBase64 = "UklGRgHomeIcon==",
      launcherPhotoFrameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_DARK,
      launcherIconRevision = 1764230910000L
    ).sanitized()
    assertTrue(migratedLegacy.hasCustomLauncherPhoto)
    assertEquals(AppLogoMode.CUSTOM_PHOTO, migratedLegacy.logoMode)
    assertEquals("UklGRgHomeIcon==", migratedLegacy.logoPhotoBase64)
    assertEquals(LauncherIconSource.SHARED_LOGO_PHOTO, migratedLegacy.launcherIconSource)

    // Round-trip via GovernancePolicySerializer + CloudHouseholdPermissions
    val json = GovernancePolicySerializer.toJson(HouseholdPermissionsPolicy(appBranding = uploadedLogo))
    val hydrated = CloudHouseholdPermissions(
      id = "permissions",
      householdId = "hh_1",
      policyJson = json
    ).toDomainModel().appBranding.sanitized()
    assertEquals(LauncherIconSource.SHARED_LOGO_PHOTO, hydrated.launcherIconSource)
    assertEquals("UklGRgLogo==", hydrated.effectiveLauncherPhotoBase64)
    assertEquals(LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_MOOD, hydrated.launcherPhotoFrameStyle)
    assertEquals(1764230900000L, hydrated.launcherIconRevision)

    // Switching back to Emblem/Monogram resets Home screen icon to BUILT_IN_PRESET
    val presetMode = AppBrandingConfig(
      logoMode = AppLogoMode.PRESET_ICON,
      logoPhotoBase64 = "UklGRgLogo==",
      launcherIconSource = LauncherIconSource.SHARED_LOGO_PHOTO
    ).sanitized()
    assertEquals(LauncherIconSource.BUILT_IN_PRESET, presetMode.launcherIconSource)
    assertFalse(presetMode.hasCustomLauncherPhoto)

    // Missing photo falls back safely to BUILT_IN_PRESET
    val emptyPhotoFallback = AppBrandingConfig(
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = "   ",
      launcherPhotoBase64 = "   "
    ).sanitized()
    assertEquals(AppLogoMode.PRESET_ICON, emptyPhotoFallback.logoMode)
    assertEquals(LauncherIconSource.BUILT_IN_PRESET, emptyPhotoFallback.launcherIconSource)
    assertFalse(emptyPhotoFallback.hasCustomLauncherPhoto)
  }

  @Test
  fun appBrandingController_rendersAdaptiveLauncherFramesBuildsShortcutAndPersistsRevision() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val source = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.rgb(210, 120, 70))
    }
    val jpgBytes = ByteArrayOutputStream().use { out ->
      source.compress(Bitmap.CompressFormat.JPEG, 90, out)
      out.toByteArray()
    }
    val photoBase64 = Base64.encodeToString(jpgBytes, Base64.NO_WRAP)

    // Verify all 4 adaptive framing styles produce crisp 216x216 adaptive bitmaps
    LauncherPhotoFrameStyle.entries.forEach { style ->
      val composed = AppBrandingController.buildAdaptiveLauncherBitmap(
        source = source,
        frameStyle = style,
        moodBgArgb = 0xFF133447.toInt(),
        moodAccentArgb = 0xFF7DD3FC.toInt()
      )
      assertEquals(216, composed.width)
      assertEquals(216, composed.height)
      composed.recycle()
    }
    source.recycle()

    val branding = AppBrandingConfig(
      appName = "Rivera Hearth",
      logoMode = AppLogoMode.CUSTOM_PHOTO,
      logoPhotoBase64 = photoBase64,
      launcherPhotoFrameStyle = LauncherPhotoFrameStyle.ADAPTIVE_FRAMED_MOOD,
      launcherIconRevision = 99887766L
    )

    val shortcut = AppBrandingController.buildCustomLauncherShortcutInfo(
      context = context,
      branding = branding,
      moodBgArgb = 0xFF122925.toInt(),
      moodAccentArgb = 0xFF81C784.toInt()
    )
    assertNotNull(shortcut)
    assertEquals(AppBrandingController.CUSTOM_HOME_SHORTCUT_ID, shortcut?.id)
    assertEquals("Rivera Hearth", shortcut?.shortLabel.toString())
    assertEquals("com.example.MainActivity", shortcut?.intent?.component?.className)
    assertFalse(shortcut?.intent?.hasCategory(android.content.Intent.CATEGORY_LAUNCHER) == true)

    // No custom photo returns NO_CUSTOM_PHOTO cleanly
    assertEquals(
      HomeIconPinResult.NO_CUSTOM_PHOTO,
      AppBrandingController.pinOrUpdateCustomLauncherIcon(context, AppBrandingConfig())
    )

    // Verify per-device handled launcher icon revision persists in DataStore
    val storage = SettingsStorageManager(context)
    storage.saveHandledLauncherIconRevision(99887766L)
    assertEquals(99887766L, storage.getCurrentBundle().handledLauncherIconRevision)
  }

  @Test
  fun migration14To15_createsHouseholdSuiteTablesAndPreservesExistingData() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dbFile = context.getDatabasePath("test_migration_14_15.db")
    if (dbFile.exists()) dbFile.delete()

    val sqliteDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
    try {
      sqliteDb.execSQL(
        "CREATE TABLE family_members (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, role TEXT NOT NULL, linkedUid TEXT NOT NULL DEFAULT '')"
      )
      sqliteDb.execSQL("INSERT INTO family_members VALUES ('mem_1', 'Sarah', 'Parent', 'uid_1')")
      sqliteDb.version = 14
    } finally {
      sqliteDb.close()
    }

    val openHelper: SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
      SupportSQLiteOpenHelper.Configuration.builder(context)
        .name(dbFile.absolutePath)
        .callback(object : SupportSQLiteOpenHelper.Callback(15) {
          override fun onCreate(db: SupportSQLiteDatabase) = Unit
          override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
            AppDatabase.MIGRATION_14_15.migrate(db)
          }
        })
        .build()
    )
    try {
      val migratedDb = openHelper.writableDatabase
      // Existing data preserved
      migratedDb.query("SELECT id, name FROM family_members WHERE id = 'mem_1'").use { c ->
        assertTrue(c.moveToFirst())
        assertEquals("Sarah", c.getString(1))
      }
      // Verify all 4 new tables exist and accept writes
      val expectedTables = listOf(
        "maintenance_tasks",
        "maintenance_service_logs",
        "household_notes",
        "family_calendar_events"
      )
      expectedTables.forEach { table ->
        migratedDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'").use { c ->
          assertTrue("Expected table $table after MIGRATION_14_15", c.moveToFirst())
        }
      }
    } finally {
      openHelper.close()
      dbFile.delete()
    }
  }

  @Test
  fun royalIndigoGlass_isDefaultMoodThemeAndAllLegacyThemesPreserved() {
    val defaults = com.example.familyos.model.AppSettings()
    assertEquals(com.example.familyos.model.AppMoodTheme.ROYAL_INDIGO_GLASS, defaults.moodTheme)
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.size >= 6)
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.contains(com.example.familyos.model.AppMoodTheme.BOTANICAL_SANCTUARY))
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.contains(com.example.familyos.model.AppMoodTheme.COASTAL_TIDE))
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.contains(com.example.familyos.model.AppMoodTheme.WARM_TERRACOTTA))
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.contains(com.example.familyos.model.AppMoodTheme.SOFT_LAVENDER))
    assertTrue(com.example.familyos.model.AppMoodTheme.entries.contains(com.example.familyos.model.AppMoodTheme.ROAST_ESPRESSO))
  }

  @Test
  fun unified12SpaceGovernance_enforcesGranularEditDeleteScopesNavigationVisibilityAndMergedFinance() {
    val baseChildProfile = MemberPermissionProfile.fromPreset(
      preset = HouseholdRolePreset.CHILD,
      memberId = "mem_leo",
      memberUid = "uid_leo",
      displayName = "Leo"
    )
    val childProfile = baseChildProfile.copy(
      spacePermissions = baseChildProfile.spacePermissions + (
        GovernanceSpace.FINANCE to baseChildProfile.forSpace(GovernanceSpace.FINANCE).copy(canView = false)
      )
    )
    val childContext = ActorGovernanceContext(
      actorUid = "uid_leo",
      actorMemberId = "mem_leo",
      actorName = "Leo",
      isFoundingCreator = false,
      isCoAdmin = false,
      effectiveProfile = childProfile,
      isPreviewMode = true,
      previewTargetMemberId = "mem_leo",
      previewTargetName = "Leo",
      realActorIsAdmin = true
    )

    val policy = HouseholdPermissionsPolicy(
      profilesByMemberId = mapOf("mem_leo" to childProfile)
    )

    // Child can edit own chore (OWN_ONLY) but cannot delete own chore (NONE) or edit another member's chore
    assertTrue(childContext.canEdit(GovernanceSpace.CHORES, "uid_leo", "mem_leo", "Leo"))
    assertFalse(childContext.canDelete(GovernanceSpace.CHORES, "uid_leo", "mem_leo", "Leo"))
    assertFalse(childContext.canEdit(GovernanceSpace.CHORES, "uid_sarah", "mem_sarah", "Sarah"))
    assertFalse(childContext.canDelete(GovernanceSpace.CHORES, "uid_sarah", "mem_sarah", "Sarah"))

    // Restricted space (FINANCE with canView = false) is hidden from navigation
    assertFalse(childContext.isSpaceVisibleInNav(GovernanceSpace.FINANCE, policy))
    assertTrue(childContext.isSpaceVisibleInNav(GovernanceSpace.CHORES, policy))

    // Adult has ANY edit and delete across spaces
    val adultProfile = MemberPermissionProfile.fromPreset(
      preset = HouseholdRolePreset.ADULT,
      memberId = "mem_mark",
      memberUid = "uid_mark",
      displayName = "Mark"
    )
    val adultContext = ActorGovernanceContext(
      actorUid = "uid_mark",
      actorMemberId = "mem_mark",
      actorName = "Mark",
      isFoundingCreator = false,
      isCoAdmin = false,
      effectiveProfile = adultProfile
    )
    assertTrue(adultContext.canEdit(GovernanceSpace.KITCHEN, "uid_sarah", "mem_sarah", "Sarah"))
    assertTrue(adultContext.canDelete(GovernanceSpace.KITCHEN, "uid_sarah", "mem_sarah", "Sarah"))

    // Merged Finance controls sync cleanly with FinanceAccessMember
    val financeMember = baseChildProfile.toFinanceAccessMember(isHouseholdCreator = false)
    assertTrue(financeMember.hideHouseholdBankBalances)
    assertTrue(financeMember.lockSaveAndGiveJars)
    assertFalse(financeMember.canApproveTransfers)
    assertEquals(2500L, financeMember.maxTransferRequestCents)
  }
}




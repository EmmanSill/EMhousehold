package com.example.familyos.model

enum class SupabaseMigrationStatus {
  IDLE,
  SYNCING,
  DONE,
  ERROR
}

data class SupabaseMigrationHubStatus(
  val hubKey: String,
  val label: String,
  val itemCount: Int = 0,
  val status: SupabaseMigrationStatus = SupabaseMigrationStatus.IDLE,
  val detail: String = ""
)

data class SupabaseHouseholdRecord(
  val id: String,
  val name: String,
  val inviteCode: String,
  val isAdmin: Boolean = false
)

data class SupabaseDeploymentVerification(
  val schemaVersion: String = "",
  val expectedTables: Int = 34,
  val presentTables: Int = 0,
  val rlsEnabledTables: Int = 0,
  val missingTables: List<String> = emptyList(),
  val storageBucketReady: Boolean = false,
  val realtimeTablesCount: Int = 0,
  val latencyMs: Long = 0L,
  val verifiedAtLabel: String = "",
  val errorMessage: String? = null
) {
  val isFullyHealthy: Boolean
    get() = errorMessage.isNullOrBlank() &&
      expectedTables > 0 &&
      presentTables >= expectedTables &&
      rlsEnabledTables >= expectedTables &&
      storageBucketReady &&
      realtimeTablesCount > 0
}

data class SupabaseStorageMediaItem(
  val storagePath: String,
  val signedUrl: String,
  val spaceTag: String,
  val uploadedAtLabel: String
)

enum class SupabaseRealtimeStatus(val label: String) {
  DISCONNECTED("Realtime Standby"),
  CONNECTING("Connecting Realtime..."),
  CONNECTED("Live Realtime Active"),
  RECONNECTING("Reconnecting Realtime...")
}

data class SupabaseCloudState(
  val isPrimaryDatabaseActive: Boolean = true,
  val isConfigured: Boolean = false,
  val isLoading: Boolean = false,
  val isMigrating: Boolean = false,
  val isVerifying: Boolean = false,
  val isUploadingMedia: Boolean = false,
  val isSignedIn: Boolean = false,
  val realtimeStatus: SupabaseRealtimeStatus = SupabaseRealtimeStatus.DISCONNECTED,
  val realtimeEventCount: Int = 0,
  val photosUploadedCount: Int = 0,
  val photosCachedCount: Int = 0,
  val isSyncingPhotos: Boolean = false,
  val isPreparingApkShare: Boolean = false,
  val pendingJoinInviteCode: String = "",
  val authProviderLabel: String = "",
  val userEmail: String = "",
  val userId: String = "",
  val householdId: String = "",
  val householdName: String = "",
  val inviteCode: String = "",
  val availableHouseholds: List<SupabaseHouseholdRecord> = emptyList(),
  val syncStatusMessage: String = "Supabase Primary Database Ready",
  val errorMessage: String? = null,
  val lastSyncedAtLabel: String = "",
  val verification: SupabaseDeploymentVerification? = null,
  val recentMediaUploads: List<SupabaseStorageMediaItem> = emptyList(),
  val migrationSteps: List<SupabaseMigrationHubStatus> = defaultMigrationSteps()
) {
  companion object {
    fun defaultMigrationSteps(): List<SupabaseMigrationHubStatus> = listOf(
      SupabaseMigrationHubStatus("identity", "Core: Members, Settings & Governance"),
      SupabaseMigrationHubStatus("kitchen", "Kitchen: Recipes, Meal Plan, Pantry & Groceries"),
      SupabaseMigrationHubStatus("chores", "Chores, Maintenance, Calendar & Notes"),
      SupabaseMigrationHubStatus("finance", "Finance: Accounts, Bills, Cards & Home Bank"),
      SupabaseMigrationHubStatus("health", "Health: Medications, Doses, Complaints & Cabinet"),
      SupabaseMigrationHubStatus("roles", "Roles & Parenting: Charters, Pre-Birth & Values"),
      SupabaseMigrationHubStatus("productivity", "Checklists, Routines & Household Goals"),
      SupabaseMigrationHubStatus("lifestyle", "Wardrobe, Library, Relationships & Safety")
    )
  }
}

data class LocalWebServerState(
  val isRunning: Boolean = false,
  val url: String = "",
  val port: Int = 8765,
  val accessPin: String = "",
  val activeSessionsCount: Int = 0,
  val lastActivityLabel: String = "",
  val errorMessage: String? = null
)

package com.example.familyos.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.familyos.model.AdminAuditAction
import com.example.familyos.model.AdminAuditCategory
import com.example.familyos.model.AdminAuditLogEntry
import kotlinx.coroutines.flow.Flow

@Entity(
  tableName = "admin_audit_logs",
  indices = [
    Index(value = ["timestampMillis"]),
    Index(value = ["categoryName"])
  ]
)
data class AdminAuditLogEntity(
  @PrimaryKey val id: String,
  val actionName: String,
  val categoryName: String,
  val actorUid: String,
  val actorName: String,
  val actorRoleBadge: String,
  val targetLabel: String,
  val summary: String,
  val timestampMillis: Long
) {
  fun toDomainModel(): AdminAuditLogEntry {
    val action = AdminAuditAction.entries.firstOrNull { it.name == actionName }
      ?: AdminAuditAction.ROLE_UPDATED
    val category = AdminAuditCategory.entries.firstOrNull { it.name == categoryName }
      ?: action.defaultCategory
    return AdminAuditLogEntry(
      id = id,
      action = action,
      category = category,
      actorUid = actorUid,
      actorName = actorName,
      actorRoleBadge = actorRoleBadge,
      targetLabel = targetLabel,
      summary = summary,
      timestampMillis = timestampMillis
    )
  }
}

fun AdminAuditLogEntry.toEntity(): AdminAuditLogEntity = AdminAuditLogEntity(
  id = id,
  actionName = action.name,
  categoryName = category.name,
  actorUid = actorUid,
  actorName = actorName,
  actorRoleBadge = actorRoleBadge,
  targetLabel = targetLabel,
  summary = summary,
  timestampMillis = timestampMillis
)

@Dao
interface AdminAuditDao {
  @Query("SELECT * FROM admin_audit_logs ORDER BY timestampMillis DESC LIMIT 250")
  fun observeAuditLogs(): Flow<List<AdminAuditLogEntity>>

  @Query("SELECT * FROM admin_audit_logs ORDER BY timestampMillis DESC LIMIT 250")
  suspend fun getAuditLogsOnce(): List<AdminAuditLogEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLog(entry: AdminAuditLogEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditLogs(entries: List<AdminAuditLogEntity>)

  @Query("DELETE FROM admin_audit_logs WHERE id = :id")
  suspend fun deleteAuditLog(id: String)

  @Query("DELETE FROM admin_audit_logs")
  suspend fun clearAllAuditLogs()
}

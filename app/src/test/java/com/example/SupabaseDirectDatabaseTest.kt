package com.example

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.familyos.data.remote.SupabaseAuthSession
import com.example.familyos.data.remote.SupabaseRealtimeManager.ParsedRealtimeFrame
import com.example.familyos.data.remote.SupabaseChoresSuiteDomainPayload
import com.example.familyos.data.remote.SupabaseFinanceDomainPayload
import com.example.familyos.data.remote.SupabaseKitchenDomainPayload
import com.example.familyos.data.remote.SupabaseLifestyleDomainPayload
import com.example.familyos.data.remote.SupabaseProductivityDomainPayload
import com.example.familyos.data.remote.SupabaseRealtimeManager
import com.example.familyos.data.remote.SupabaseSessionStore
import com.example.familyos.data.remote.SupabaseWorkspaceCodec
import com.example.familyos.model.*
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupabaseDirectDatabaseTest {

  @Test
  fun realtimeProtocol_buildsJoinHeartbeatAndTokenFrames() {
    val topic = SupabaseRealtimeManager.channelTopic("hh-1234-abcd")
    assertEquals("realtime:familyos_household_hh-1234-abcd", topic)

    val joinJson = JSONObject(
      SupabaseRealtimeManager.buildJoinMessage(
        topic = topic,
        householdId = "hh-1234-abcd",
        accessToken = "jwt-token-xyz",
        ref = "1",
        tables = listOf("groceries", "household_workspaces")
      )
    )
    assertEquals("phx_join", joinJson.getString("event"))
    assertEquals(topic, joinJson.getString("topic"))
    val payload = joinJson.getJSONObject("payload")
    assertEquals("jwt-token-xyz", payload.getString("access_token"))
    val changes = payload.getJSONObject("config").getJSONArray("postgres_changes")
    assertEquals(2, changes.length())
    assertEquals("groceries", changes.getJSONObject(0).getString("table"))
    assertEquals("household_id=eq.hh-1234-abcd", changes.getJSONObject(0).getString("filter"))

    val hb = JSONObject(SupabaseRealtimeManager.buildHeartbeatMessage("2"))
    assertEquals("phoenix", hb.getString("topic"))
    assertEquals("heartbeat", hb.getString("event"))

    val tok = JSONObject(SupabaseRealtimeManager.buildAccessTokenMessage(topic, "new-jwt", "3"))
    assertEquals("access_token", tok.getString("event"))
    assertEquals("new-jwt", tok.getJSONObject("payload").getString("access_token"))
  }

  @Test
  fun realtimeProtocol_parsesJoinAckHeartbeatAndPostgresChanges() {
    val joinReply = """{"topic":"realtime:familyos_household_abc","event":"phx_reply","payload":{"status":"ok","response":{}},"ref":"1"}"""
    val parsedJoin = SupabaseRealtimeManager.parseRealtimeFrame(joinReply)
    assertTrue(parsedJoin is ParsedRealtimeFrame.JoinAck && parsedJoin.ok)

    val hbReply = """{"topic":"phoenix","event":"phx_reply","payload":{"status":"ok","response":{}},"ref":"2"}"""
    val parsedHb = SupabaseRealtimeManager.parseRealtimeFrame(hbReply)
    assertTrue(parsedHb is ParsedRealtimeFrame.HeartbeatAck)

    val workspaceChange = """
      {
        "topic": "realtime:familyos_household_hh1",
        "event": "postgres_changes",
        "payload": {
          "data": {
            "table": "household_workspaces",
            "type": "UPDATE",
            "record": {
              "household_id": "hh1",
              "domain_key": "health_medicine"
            }
          }
        }
      }
    """.trimIndent()
    val parsedWs = SupabaseRealtimeManager.parseRealtimeFrame(workspaceChange) as? ParsedRealtimeFrame.PostgresChange
    assertNotNull(parsedWs)
    assertEquals("household_workspaces", parsedWs!!.change.table)
    assertEquals("UPDATE", parsedWs.change.eventType)
    assertEquals("hh1", parsedWs.change.householdId)
    assertEquals("health_medicine", parsedWs.change.domainKey)

    val deleteChange = """
      {
        "topic": "realtime:familyos_household_hh1",
        "event": "postgres_changes",
        "payload": {
          "data": {
            "table": "groceries",
            "type": "DELETE",
            "old_record": {
              "id": "groc_99",
              "household_id": "hh1"
            }
          }
        }
      }
    """.trimIndent()
    val parsedDel = SupabaseRealtimeManager.parseRealtimeFrame(deleteChange) as? ParsedRealtimeFrame.PostgresChange
    assertNotNull(parsedDel)
    assertEquals("groceries", parsedDel!!.change.table)
    assertEquals("DELETE", parsedDel.change.eventType)
    assertEquals("groc_99", parsedDel.change.recordId)
  }

  @Test
  fun realtimeMonitoredTables_coverAllCoreAndSpecializedDomains() {
    val monitored = SupabaseRealtimeManager.MONITORED_TABLES.toSet()
    val expected = listOf(
      "household_workspaces",
      "recipes",
      "groceries",
      "chores",
      "finance_accounts",
      "health_schedules",
      "role_charters",
      "emergency_readiness"
    )
    expected.forEach { table ->
      assertTrue("Expected $table to be monitored by Supabase Realtime", monitored.contains(table))
    }
  }

  @Test
  fun workspaceCodec_roundTripsAllFiveRoomDomainsLosslessly() {
    val recipe = Recipe(
      id = "rec_supa_1",
      title = "Herb Roasted Salmon",
      description = "Roasted salmon with lemon and thyme",
      category = RecipeCategory.DINNER,
      prepTimeMinutes = 10,
      cookTimeMinutes = 20,
      servings = 4
    )
    val grocery = GroceryItem(
      id = "groc_supa_1",
      name = "Wild Salmon",
      category = InventoryCategory.PANTRY,
      quantity = 2.0,
      unit = "lb",
      isPurchased = true
    )
    val kitchenEncoded = SupabaseWorkspaceCodec.encodeKitchen(
      SupabaseKitchenDomainPayload(recipes = listOf(recipe), groceries = listOf(grocery))
    )
    val kitchenDecoded = SupabaseWorkspaceCodec.decodeKitchen(kitchenEncoded)
    assertNotNull(kitchenDecoded)
    assertEquals("Herb Roasted Salmon", kitchenDecoded!!.recipes.single().title)
    assertTrue(kitchenDecoded.groceries.single().isPurchased)

    val chore = HouseholdChore(
      id = "chore_supa_1",
      title = "Unload Dishwasher",
      assignedMemberName = "Alex",
      points = 20,
      dueDateString = "2026-12-13",
      status = ChoreStatus.COMPLETED
    )
    val choresDecoded = SupabaseWorkspaceCodec.decodeChoresSuite(
      SupabaseWorkspaceCodec.encodeChoresSuite(SupabaseChoresSuiteDomainPayload(chores = listOf(chore)))
    )
    assertEquals("Unload Dishwasher", choresDecoded!!.chores.single().title)
    assertEquals(ChoreStatus.COMPLETED, choresDecoded.chores.single().status)

    val financeAccount = MoneyLocation(
      id = "acct_supa_1",
      name = "Family Checking",
      balanceCents = 425_000L,
      scope = FinanceScope.FAMILY_SHARED
    )
    val financeDecoded = SupabaseWorkspaceCodec.decodeFinance(
      SupabaseWorkspaceCodec.encodeFinance(SupabaseFinanceDomainPayload(moneyLocations = listOf(financeAccount)))
    )
    assertEquals(425_000L, financeDecoded!!.moneyLocations.single().balanceCents)

    val checklist = HouseholdChecklist(id = "chk_1", title = "Travel Packing")
    val prodDecoded = SupabaseWorkspaceCodec.decodeProductivity(
      SupabaseWorkspaceCodec.encodeProductivity(SupabaseProductivityDomainPayload(checklists = listOf(checklist)))
    )
    assertEquals("Travel Packing", prodDecoded!!.checklists.single().title)

    val member = FamilyMember(id = "mem_1", name = "Jordan", role = "Parent")
    val lifeDecoded = SupabaseWorkspaceCodec.decodeLifestyle(
      SupabaseWorkspaceCodec.encodeLifestyle(SupabaseLifestyleDomainPayload(members = listOf(member)))
    )
    assertEquals("Jordan", lifeDecoded!!.members.single().name)

    // Verify single-entity normalized PostgREST row builders
    val groceryRow = SupabaseWorkspaceCodec.groceryRow("hh_1", grocery)
    assertEquals("hh_1", groceryRow.getString("household_id"))
    assertEquals("groc_supa_1", groceryRow.getString("id"))
    assertTrue(groceryRow.getBoolean("is_purchased"))
  }

  @Test
  fun sessionStore_persistsSessionAndDetectsJwtExpiry() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SupabaseSessionStore.getInstance(context)
    store.clearSession()

    assertFalse(store.currentSnapshot().isSignedIn)

    val nowSeconds = 1_800_000_000L
    val freshPayload = Base64.encodeToString(
      """{"exp":${nowSeconds + 3600}}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_WRAP
    )
    val expiringPayload = Base64.encodeToString(
      """{"exp":${nowSeconds + 20}}""".toByteArray(),
      Base64.URL_SAFE or Base64.NO_WRAP
    )
    assertFalse(SupabaseSessionStore.isJwtExpiringSoon("hdr.$freshPayload.sig", nowSeconds * 1000L))
    assertTrue(SupabaseSessionStore.isJwtExpiringSoon("hdr.$expiringPayload.sig", nowSeconds * 1000L))

    store.saveAuthSession(
      SupabaseAuthSession(
        accessToken = "hdr.$freshPayload.sig",
        refreshToken = "refresh_123",
        userId = "user_42",
        email = "parent@familyos.app"
      ),
      providerLabel = "Google"
    )
    store.saveActiveHousehold(
      SupabaseHouseholdRecord(
        id = "hh_99",
        name = "The Sanctuary",
        inviteCode = "FAM99",
        isAdmin = true
      )
    )
    val snap = store.currentSnapshot()
    assertTrue(snap.hasActiveHousehold)
    assertEquals("hh_99", snap.householdId)
    assertEquals("FAM99", snap.inviteCode)
    assertTrue(snap.isAdmin)

    val syncedAt = store.recordLastSyncedNow()
    assertTrue(syncedAt > 0L)
    assertEquals(syncedAt, store.currentSnapshot().lastSyncedAtMillis)

    store.clearSession()
    assertFalse(store.currentSnapshot().isSignedIn)
  }
}

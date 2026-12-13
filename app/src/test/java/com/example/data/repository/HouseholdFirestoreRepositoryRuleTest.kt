package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.familyos.data.remote.HouseholdFirestoreRepository
import com.example.familyos.model.GroceryItem
import com.example.familyos.model.GroceryRestockReason
import com.example.familyos.model.InventoryCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class HouseholdFirestoreRepositoryRuleTest : FirestoreEmulatorTestBase() {

  @Test
  fun createAndObserveSharedHouseholdGroceries_multiUserCollaboration_succeeds() = runBlocking {
    val aliceUid = signInTestUser(ALICE_EMAIL)
    val bobUid = signInTestUser(BOB_EMAIL)

    // Switch back to Alice to create a low-stock grocery item shared with Bob
    signInTestUser(ALICE_EMAIL)
    val repository = HouseholdFirestoreRepository(firestore)
    val uniqueId = "groc_${UUID.randomUUID().toString().replace("-", "_")}"
    val sampleItem = GroceryItem(
      id = uniqueId,
      name = "Organic Free-Range Eggs",
      category = InventoryCategory.DAIRY,
      quantity = 2.0,
      unit = "cartons",
      estimatedCostCents = 750,
      restockReason = GroceryRestockReason.OUT_OF_STOCK,
      currentStockSnapshot = 0.0,
      minStockSnapshot = 1.0,
      storageLocationName = "Refrigerator • Top Glass Shelf",
      addedByMemberName = "Emma",
      assignedMemberId = "mem_2",
      assignedMemberName = "Marcus"
    )

    val createRes = withTimeout(DEFAULT_TIMEOUT_MS) {
      repository.createGroceryItem(
        item = sampleItem,
        householdId = "house_shared_1",
        coMemberUids = listOf(aliceUid, bobUid)
      )
    }
    assertTrue(createRes.isSuccess)
    val docId = createRes.getOrThrow()

    // Bob signs in on a separate phone and observes the shared grocery list
    signInTestUser(BOB_EMAIL)
    val bobRepo = HouseholdFirestoreRepository(firestore)
    val emittedItems = withTimeout(FLOW_TIMEOUT_MS) {
      bobRepo.observeHouseholdGroceries().first { list -> list.any { it.id == docId } }
    }
    val syncedItem = emittedItems.first { it.id == docId }
    assertEquals("Organic Free-Range Eggs", syncedItem.name)
    assertEquals("OUT_OF_STOCK", syncedItem.restockReason)
    assertEquals("Emma", syncedItem.addedByMemberName)
    assertEquals("Marcus", syncedItem.assignedMemberName)

    // Bob checks off the item at the grocery store
    val updateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
      bobRepo.updateGroceryPurchasedStatus(
        itemId = docId,
        isPurchased = true,
        purchasedByMemberName = "Marcus"
      )
    }
    assertTrue(updateRes.isSuccess)
  }

  @Test
  fun getGroceryItemById_crossUserNonMember_failsWithPermissionDenied() = runBlocking {
    signInTestUser(ALICE_EMAIL)
    val aliceRepo = HouseholdFirestoreRepository(firestore)
    val uniqueId = "private_${UUID.randomUUID().toString().replace("-", "_")}"
    val docId = withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.createGroceryItem(
        item = GroceryItem(
          id = uniqueId,
          name = "Almond Butter",
          category = InventoryCategory.PANTRY,
          quantity = 1.0,
          unit = "jar",
          estimatedCostCents = 899,
          restockReason = GroceryRestockReason.LOW_STOCK,
          addedByMemberName = "Emma"
        ),
        householdId = "house_alice_only",
        coMemberUids = emptyList()
      ).getOrThrow()
    }

    // Intruder signs in and attempts to read Alice's private household grocery item
    signInTestUser(INTRUDER_EMAIL)
    val intruderRepo = HouseholdFirestoreRepository(firestore)
    val readResult = withTimeout(DEFAULT_TIMEOUT_MS) {
      intruderRepo.getGroceryItemById(docId)
    }
    assertTrue(readResult.isFailure)
    val fsEx = readResult.exceptionOrNull()?.unwrapFirestoreException()
    assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx?.code)
  }

  @Test
  fun observeHouseholdGroceries_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
    auth.signOut()
    val repository = HouseholdFirestoreRepository(firestore)

    var caughtException: Throwable? = null
    try {
      withTimeout(FLOW_TIMEOUT_MS) {
        repository.observeHouseholdGroceries().first()
      }
    } catch (e: Throwable) {
      caughtException = e
    }

    val fsEx = checkNotNull(caughtException?.unwrapFirestoreException()) {
      "Expected nested FirebaseFirestoreException, got $caughtException"
    }
    assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsEx.code)
  }

  private companion object {
    const val ALICE_EMAIL = "alice@familyos.test"
    const val BOB_EMAIL = "bob@familyos.test"
    const val INTRUDER_EMAIL = "intruder@familyos.test"
    const val DEFAULT_TIMEOUT_MS = 5000L
    const val FLOW_TIMEOUT_MS = 3000L
  }
}

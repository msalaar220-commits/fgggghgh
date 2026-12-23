package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt
import kotlin.random.Random

class PharmlyRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google before continuing.")

  private fun <T> Flow<T>.logAndRethrow(
    uid: String,
    op: OperationType,
    path: String,
  ): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(ex, op, path)
    }
    throw error
  }

  private fun Map<String, Any?>.cleanMap(): Map<String, Any> {
    @Suppress("UNCHECKED_CAST")
    return filterValues { it != null } as Map<String, Any>
  }

  private fun roundedPkr(value: Double): Double = (value * 100.0).roundToInt() / 100.0

  // --- User Profile ---

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String?,
    email: String?,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Session user changed." }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val safeName = displayName?.trim()?.take(120).takeUnless { it.isNullOrBlank() }
          ?: email?.substringBefore("@")?.take(120)
          ?: "Pharmly User"
        val payload = mapOf<String, Any?>(
          "userId" to uid,
          "fullName" to safeName,
          "email" to email?.take(160)?.takeIf { it.isNotBlank() },
          "preferredLanguage" to "en",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logAndRethrow(uid, OperationType.GET, "users/$uid")
    )
  }

  suspend fun updateUserProfile(
    fullName: String,
    phone: String,
    preferredLanguage: String,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid"
    return try {
      val activeUid = requireUserId()
      val safeName = fullName.trim().take(120)
      require(safeName.isNotEmpty()) { "Full name is required." }
      val safeLang = if (preferredLanguage == "ur") "ur" else "en"
      val updateData = mapOf<String, Any?>(
        "fullName" to safeName,
        "phone" to phone.trim().take(40).takeIf { it.isNotEmpty() },
        "preferredLanguage" to safeLang,
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      db.collection("users").document(activeUid).update(updateData).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Addresses ---

  fun observeAddresses(userId: String): Flow<List<CustomerAddress>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/addresses"
    emitAll(
      db.collection("users").document(uid).collection("addresses")
        .snapshots()
        .map { snap ->
          snap.toObjects(CustomerAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.defaultAddress }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  suspend fun saveAddress(
    label: String,
    recipientName: String,
    phone: String,
    addressLine: String,
    area: String,
    city: String,
    defaultAddress: Boolean,
  ): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/addresses"
    return try {
      val activeUid = requireUserId()
      require(label.trim().isNotEmpty()) { "Address label is required." }
      require(recipientName.trim().isNotEmpty()) { "Recipient name is required." }
      require(phone.trim().length >= 5) { "Valid phone number is required." }
      require(addressLine.trim().length >= 3) { "Street address is required." }
      require(city.trim().length >= 2) { "City is required." }
      val ref = db.collection("users").document(activeUid).collection("addresses").document()
      val payload = mapOf<String, Any?>(
        "label" to label.trim().take(40),
        "recipientName" to recipientName.trim().take(120),
        "phone" to phone.trim().take(40),
        "addressLine" to addressLine.trim().take(240),
        "area" to area.trim().take(80).takeIf { it.isNotEmpty() },
        "city" to city.trim().take(80),
        "defaultAddress" to defaultAddress,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      ref.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAddress(addressId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/addresses/$addressId"
    return try {
      val activeUid = requireUserId()
      db.collection("users").document(activeUid).collection("addresses").document(addressId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Shared Marketplace: Pharmacies, Products, Listings ---

  fun observeApprovedPharmacies(userId: String): Flow<List<Pharmacy>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacies")
        .whereEqualTo("status", "approved")
        .snapshots()
        .map { snap ->
          snap.toObjects(Pharmacy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacies")
    )
  }

  fun observeOwnerPharmacies(userId: String): Flow<List<Pharmacy>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacies")
        .whereEqualTo("ownerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(Pharmacy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacies")
    )
  }

  fun observeAllPharmacies(userId: String): Flow<List<Pharmacy>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacies")
        .snapshots()
        .map { snap ->
          snap.toObjects(Pharmacy::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacies")
    )
  }

  suspend fun registerPharmacy(
    name: String,
    licenseNumber: String,
    licenseExpiry: String,
    qualifiedPersonName: String,
    qualifiedPersonRegNo: String,
    phone: String,
    address: String,
    area: String,
    city: String,
    openingHours: String,
  ): Result<Unit> {
    val path = "pharmacies"
    return try {
      val uid = requireUserId()
      require(name.trim().length >= 2) { "Pharmacy name is required." }
      require(licenseNumber.trim().length >= 2) { "Drug Sale Licence number is required." }
      require(phone.trim().length >= 5) { "Contact phone is required." }
      require(address.trim().length >= 3) { "Address is required." }
      require(city.trim().length >= 2) { "City is required." }
      val ref = db.collection("pharmacies").document()
      val payload = mapOf<String, Any?>(
        "name" to name.trim().take(140),
        "ownerId" to uid,
        "licenseNumber" to licenseNumber.trim().take(80),
        "licenseExpiry" to licenseExpiry.trim().take(32).takeIf { it.isNotEmpty() },
        "qualifiedPersonName" to qualifiedPersonName.trim().take(120).takeIf { it.isNotEmpty() },
        "qualifiedPersonRegNo" to qualifiedPersonRegNo.trim().take(80).takeIf { it.isNotEmpty() },
        "qualifiedPersonVerified" to false,
        "onlineSaleAuthorized" to false,
        "phone" to phone.trim().take(40),
        "address" to address.trim().take(240),
        "area" to area.trim().take(80).takeIf { it.isNotEmpty() },
        "city" to city.trim().take(80),
        "openingHours" to openingHours.trim().take(80).takeIf { it.isNotEmpty() },
        "status" to "pending",
        "commissionPercent" to 10.0,
        "rating" to 4.8,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      ref.set(payload).await()
      logAudit("REGISTER_PHARMACY", "pharmacy", ref.id, "Submitted pharmacy registration for ${name.trim()}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePharmacyAdmin(
    pharmacyId: String,
    status: String,
    commissionPercent: Double,
    qualifiedPersonVerified: Boolean,
    onlineSaleAuthorized: Boolean,
  ): Result<Unit> {
    val path = "pharmacies/$pharmacyId"
    return try {
      requireUserId()
      require(status in setOf("pending", "under_review", "approved", "rejected", "suspended"))
      val safeCommission = commissionPercent.coerceIn(0.0, 50.0)
      db.collection("pharmacies").document(pharmacyId).update(
        mapOf(
          "status" to status,
          "commissionPercent" to safeCommission,
          "qualifiedPersonVerified" to qualifiedPersonVerified,
          "onlineSaleAuthorized" to onlineSaleAuthorized,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      logAudit("UPDATE_PHARMACY_STATUS", "pharmacy", pharmacyId, "Set status=$status, commission=${safeCommission}%")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeActiveProducts(userId: String): Flow<List<MedicineProduct>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("products")
        .whereEqualTo("active", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(MedicineProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name }
        }
        .logAndRethrow(uid, OperationType.LIST, "products")
    )
  }

  fun observeAvailableListings(userId: String): Flow<List<PharmacyListing>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyProducts")
        .whereEqualTo("available", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy({ it.productName }, { it.pricePkr }))
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyProducts")
    )
  }

  fun observeOwnerListings(userId: String): Flow<List<PharmacyListing>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyProducts")
        .whereEqualTo("pharmacyOwnerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.productName }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyProducts")
    )
  }

  fun observeAllListings(userId: String): Flow<List<PharmacyListing>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyProducts")
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy({ it.pharmacyName }, { it.productName }))
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyProducts")
    )
  }

  suspend fun saveOrUpdateListing(
    listingId: String?,
    pharmacy: Pharmacy,
    product: MedicineProduct,
    pricePkr: Double,
    stockQuantity: Long,
    batchNumber: String,
    expiryDate: String,
    available: Boolean,
  ): Result<Unit> {
    val path = if (listingId.isNullOrBlank()) "pharmacyProducts" else "pharmacyProducts/$listingId"
    return try {
      requireUserId()
      require(pricePkr >= 0.0) { "Price cannot be negative." }
      require(stockQuantity >= 0L) { "Stock cannot be negative." }
      if (listingId.isNullOrBlank()) {
        val ref = db.collection("pharmacyProducts").document()
        val payload = mapOf<String, Any?>(
          "pharmacyId" to pharmacy.id,
          "pharmacyName" to pharmacy.name,
          "pharmacyOwnerId" to pharmacy.ownerId,
          "pharmacyAddress" to pharmacy.address.takeIf { it.isNotBlank() },
          "pharmacyArea" to pharmacy.area.takeIf { it.isNotBlank() },
          "pharmacyPhone" to pharmacy.phone.takeIf { it.isNotBlank() },
          "commissionPercent" to pharmacy.commissionPercent,
          "productId" to product.id,
          "productName" to product.name,
          "genericName" to product.genericName.takeIf { it.isNotBlank() },
          "strength" to product.strength.takeIf { it.isNotBlank() },
          "dosageForm" to product.dosageForm.takeIf { it.isNotBlank() },
          "category" to product.category.takeIf { it.isNotBlank() },
          "requiresPrescription" to product.requiresPrescription,
          "batchNumber" to batchNumber.trim().take(60).takeIf { it.isNotEmpty() },
          "expiryDate" to expiryDate.trim().take(32).takeIf { it.isNotEmpty() },
          "pricePkr" to roundedPkr(pricePkr),
          "stockQuantity" to stockQuantity,
          "available" to available,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        ref.set(payload).await()
      } else {
        val updatePayload = mapOf<String, Any?>(
          "pricePkr" to roundedPkr(pricePkr),
          "stockQuantity" to stockQuantity,
          "batchNumber" to batchNumber.trim().take(60).takeIf { it.isNotEmpty() },
          "expiryDate" to expiryDate.trim().take(32).takeIf { it.isNotEmpty() },
          "available" to available,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        db.collection("pharmacyProducts").document(listingId).update(updatePayload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Cart ---

  fun observeCart(userId: String): Flow<List<CartItem>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/cartItems"
    emitAll(
      db.collection("users").document(uid).collection("cartItems")
        .snapshots()
        .map { snap ->
          snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy({ it.pharmacyName }, { it.productName }))
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  suspend fun addToCart(listing: PharmacyListing, durationDays: Long = 7L): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/cartItems/${listing.id}"
    return try {
      val activeUid = requireUserId()
      val docRef = db.collection("users").document(activeUid)
        .collection("cartItems").document(listing.id)
      val snap = docRef.get().await()
      val safeDuration = durationDays.coerceIn(1L, 180L)
      if (snap.exists()) {
        val currentQty = (snap.getLong("quantity") ?: 0L).coerceIn(0L, 98L)
        docRef.update(
          mapOf(
            "quantity" to (currentQty + 1L).coerceAtMost(99L),
            "durationDays" to safeDuration,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload = mapOf<String, Any?>(
          "pharmacyProductId" to listing.id,
          "productId" to listing.productId,
          "productName" to listing.productName.take(160),
          "strength" to listing.strength.take(60).takeIf { it.isNotBlank() },
          "dosageForm" to listing.dosageForm.take(60).takeIf { it.isNotBlank() },
          "pharmacyId" to listing.pharmacyId,
          "pharmacyName" to listing.pharmacyName.take(140),
          "pharmacyOwnerId" to listing.pharmacyOwnerId,
          "pharmacyAddress" to listing.pharmacyAddress.take(240).takeIf { it.isNotBlank() },
          "pharmacyPhone" to listing.pharmacyPhone.take(40).takeIf { it.isNotBlank() },
          "commissionPercent" to listing.commissionPercent.coerceIn(0.0, 50.0),
          "unitPricePkr" to roundedPkr(listing.pricePkr),
          "quantity" to 1L,
          "durationDays" to safeDuration,
          "requiresPrescription" to listing.requiresPrescription,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateCartItem(cartItemId: String, quantity: Long, durationDays: Long): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/cartItems/$cartItemId"
    return try {
      val activeUid = requireUserId()
      val docRef = db.collection("users").document(activeUid).collection("cartItems").document(cartItemId)
      if (quantity <= 0L) {
        docRef.delete().await()
      } else {
        docRef.update(
          mapOf(
            "quantity" to quantity.coerceIn(1L, 99L),
            "durationDays" to durationDays.coerceIn(1L, 180L),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun removeCartItem(cartItemId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid/cartItems/$cartItemId"
    return try {
      val activeUid = requireUserId()
      db.collection("users").document(activeUid).collection("cartItems").document(cartItemId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Multi-Pharmacy Split Checkout ---

  suspend fun placeSplitOrder(
    cartItems: List<CartItem>,
    address: CustomerAddress,
    settings: MarketplaceSettings,
    customerName: String,
    prescriptionId: String?,
    customerNotes: String,
  ): Result<String> {
    val path = "orders"
    return try {
      val uid = requireUserId()
      require(cartItems.isNotEmpty()) { "Your cart is empty." }
      val grouped = cartItems.groupBy { it.pharmacyId }
      require(grouped.size <= 10) { "Maximum 10 pharmacies per checkout." }

      val orderRef = db.collection("orders").document()
      val deliveryRef = db.collection("deliveries").document()
      val orderNumber = "PHM-${Random.nextInt(10000, 99999)}"
      val deliveryOtp = Random.nextInt(1000, 9999).toString()

      val requiresRx = cartItems.any { it.requiresPrescription }
      val subtotalPkr = roundedPkr(cartItems.sumOf { it.unitPricePkr * it.quantity })
      val pharmacyCount = grouped.size.toLong()
      val deliveryFeePkr = roundedPkr(settings.baseDeliveryFeePkr + (pharmacyCount - 1) * settings.extraStopFeePkr)
      val totalPkr = roundedPkr(subtotalPkr + deliveryFeePkr)
      val pharmacyIds = grouped.keys.toList()
      val pharmacyOwnerIds = grouped.values.map { it.first().pharmacyOwnerId }.distinct()
      val initialStatus = if (requiresRx) "verification" else "placed"

      val batch = db.batch()

      // 1. Main customer order
      val orderData = mapOf<String, Any?>(
        "orderNumber" to orderNumber,
        "customerId" to uid,
        "customerName" to customerName.trim().take(120).takeIf { it.isNotEmpty() },
        "phone" to address.phone.trim().take(40),
        "addressLabel" to address.label.trim().take(40).takeIf { it.isNotEmpty() },
        "addressLine" to address.addressLine.trim().take(240),
        "area" to address.area.trim().take(80).takeIf { it.isNotEmpty() },
        "city" to address.city.trim().take(80),
        "prescriptionId" to prescriptionId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
        "requiresPrescription" to requiresRx,
        "pharmacyIds" to pharmacyIds,
        "pharmacyOwnerIds" to pharmacyOwnerIds,
        "pharmacyCount" to pharmacyCount,
        "status" to initialStatus,
        "subtotalPkr" to subtotalPkr,
        "deliveryFeePkr" to deliveryFeePkr,
        "discountPkr" to 0.0,
        "totalPkr" to totalPkr,
        "paymentMethod" to "cod",
        "paymentStatus" to "pending",
        "customerNotes" to customerNotes.trim().take(400).takeIf { it.isNotEmpty() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      batch.set(orderRef, orderData)

      // 2. Central delivery job (NO clinical notes or prescription URIs!)
      val deliveryData = mapOf<String, Any?>(
        "orderId" to orderRef.id,
        "orderNumber" to orderNumber,
        "customerId" to uid,
        "customerName" to customerName.trim().take(120).takeIf { it.isNotEmpty() },
        "customerPhone" to address.phone.trim().take(40).takeIf { it.isNotEmpty() },
        "dropoffAddress" to address.addressLine.trim().take(240),
        "dropoffArea" to address.area.trim().take(80).takeIf { it.isNotEmpty() },
        "codAmountPkr" to totalPkr,
        "status" to "unassigned",
        "deliveryOtp" to deliveryOtp,
        "codCollected" to false,
        "pickupStopsCount" to pharmacyCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      batch.set(deliveryRef, deliveryData)

      // 3. Individual pharmacy split orders & pickup stops
      var seq = 1L
      grouped.forEach { (pharmacyId, items) ->
        val first = items.first()
        val subSubtotal = roundedPkr(items.sumOf { it.unitPricePkr * it.quantity })
        val commPct = first.commissionPercent.coerceIn(0.0, 50.0)
        val commAmount = roundedPkr(subSubtotal * commPct / 100.0)
        val payoutAmount = roundedPkr((subSubtotal - commAmount).coerceAtLeast(0.0))
        val summary = items.joinToString(", ") { "${it.productName} x${it.quantity} (${it.durationDays}d)" }.take(600)

        val subOrderRef = db.collection("pharmacyOrders").document()
        val subData = mapOf<String, Any?>(
          "orderId" to orderRef.id,
          "orderNumber" to orderNumber,
          "customerId" to uid,
          "pharmacyId" to pharmacyId,
          "pharmacyName" to first.pharmacyName.take(140),
          "pharmacyOwnerId" to first.pharmacyOwnerId,
          "pharmacyAddress" to first.pharmacyAddress.take(240).takeIf { it.isNotBlank() },
          "itemsSummary" to summary,
          "itemCount" to items.sumOf { it.quantity }.coerceIn(1L, 100L),
          "subtotalPkr" to subSubtotal,
          "commissionPercent" to commPct,
          "commissionPkr" to commAmount,
          "pharmacyPayoutPkr" to payoutAmount,
          "payoutStatus" to "pending",
          "status" to "pending",
          "requiresPrescription" to items.any { it.requiresPrescription },
          "prescriptionId" to prescriptionId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        batch.set(subOrderRef, subData)

        val pickupStopRef = deliveryRef.collection("stops").document()
        val pickupStop = mapOf<String, Any?>(
          "deliveryId" to deliveryRef.id,
          "orderId" to orderRef.id,
          "customerId" to uid,
          "pharmacyOrderId" to subOrderRef.id,
          "stopType" to "pharmacy_pickup",
          "sequenceNumber" to seq++,
          "title" to "Pickup: ${first.pharmacyName}".take(160),
          "address" to (first.pharmacyAddress.ifBlank { "Gujranwala Partner Pharmacy" }).take(240),
          "contactPhone" to first.pharmacyPhone.take(40).takeIf { it.isNotBlank() },
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
        batch.set(pickupStopRef, pickupStop)
      }

      // 4. Final customer drop-off stop
      val dropStopRef = deliveryRef.collection("stops").document()
      val dropStop = mapOf<String, Any?>(
        "deliveryId" to deliveryRef.id,
        "orderId" to orderRef.id,
        "customerId" to uid,
        "stopType" to "customer_dropoff",
        "sequenceNumber" to seq,
        "title" to "Drop-off: ${address.label}".take(160),
        "address" to "${address.addressLine}, ${address.city}".take(240),
        "contactPhone" to address.phone.trim().take(40).takeIf { it.isNotEmpty() },
        "status" to "pending",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      batch.set(dropStopRef, dropStop)

      // 5. Clear cart items atomically
      cartItems.forEach { cartItem ->
        if (cartItem.id.isNotBlank()) {
          batch.delete(db.collection("users").document(uid).collection("cartItems").document(cartItem.id))
        }
      }

      // 6. Immutable audit log
      val auditRef = db.collection("auditLogs").document()
      batch.set(
        auditRef,
        mapOf<String, Any?>(
          "actorId" to uid,
          "actorEmail" to auth.currentUser?.email?.take(160),
          "action" to "ORDER_PLACED",
          "entityType" to "order",
          "entityId" to orderRef.id,
          "summary" to "Placed $orderNumber across $pharmacyCount pharmacy(ies) for PKR $totalPkr (COD)".take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
      )

      batch.commit().await()
      Result.success(orderNumber)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Orders & SubOrders ---

  fun observeCustomerOrders(userId: String): Flow<List<MarketplaceOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("orders")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "orders")
    )
  }

  fun observeAllOrders(userId: String): Flow<List<MarketplaceOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("orders")
        .snapshots()
        .map { snap ->
          snap.toObjects(MarketplaceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "orders")
    )
  }

  fun observeCustomerSubOrders(userId: String): Flow<List<PharmacyOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyOrders")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyOrders")
    )
  }

  fun observeOwnerSubOrders(userId: String): Flow<List<PharmacyOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyOrders")
        .whereEqualTo("pharmacyOwnerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyOrders")
    )
  }

  fun observeAllSubOrders(userId: String): Flow<List<PharmacyOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("pharmacyOrders")
        .snapshots()
        .map { snap ->
          snap.toObjects(PharmacyOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "pharmacyOrders")
    )
  }

  suspend fun cancelOrder(orderId: String): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "status" to "cancelled",
          "paymentStatus" to "cancelled",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      logAudit("ORDER_CANCELLED", "order", orderId, "Customer cancelled order $orderId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateSubOrderStatus(subOrderId: String, newStatus: String): Result<Unit> {
    val path = "pharmacyOrders/$subOrderId"
    return try {
      requireUserId()
      require(newStatus in setOf("accepted", "rejected", "preparing", "ready_for_pickup", "picked_up", "delivered", "cancelled"))
      db.collection("pharmacyOrders").document(subOrderId).update(
        mapOf(
          "status" to newStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      logAudit("SUBORDER_STATUS", "pharmacyOrder", subOrderId, "Updated pharmacy order status to $newStatus")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateSubOrderPayoutStatus(subOrderId: String, payoutStatus: String): Result<Unit> {
    val path = "pharmacyOrders/$subOrderId"
    return try {
      requireUserId()
      require(payoutStatus in setOf("pending", "approved", "paid", "held"))
      db.collection("pharmacyOrders").document(subOrderId).update(
        mapOf(
          "payoutStatus" to payoutStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      logAudit("PAYOUT_STATUS", "pharmacyOrder", subOrderId, "Marked pharmacy settlement as $payoutStatus")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Prescriptions ---

  fun observeCustomerPrescriptions(userId: String): Flow<List<PrescriptionRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("prescriptions")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(PrescriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "prescriptions")
    )
  }

  fun observePharmacyPrescriptions(userId: String): Flow<List<PrescriptionRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("prescriptions")
        .whereEqualTo("assignedPharmacyOwnerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(PrescriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "prescriptions")
    )
  }

  fun observeAllPrescriptions(userId: String): Flow<List<PrescriptionRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("prescriptions")
        .snapshots()
        .map { snap ->
          snap.toObjects(PrescriptionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "prescriptions")
    )
  }

  suspend fun submitPrescription(
    customerName: String,
    patientName: String,
    doctorName: String,
    notes: String,
    fileLabel: String,
    fileType: String,
    targetPharmacy: Pharmacy?,
  ): Result<String> {
    val path = "prescriptions"
    return try {
      val uid = requireUserId()
      require(patientName.trim().isNotEmpty()) { "Patient name is required." }
      val ref = db.collection("prescriptions").document()
      val payload = mapOf<String, Any?>(
        "customerId" to uid,
        "customerName" to customerName.trim().take(120).takeIf { it.isNotEmpty() },
        "assignedPharmacyId" to targetPharmacy?.id?.takeIf { it.isNotBlank() },
        "assignedPharmacyOwnerId" to targetPharmacy?.ownerId?.takeIf { it.isNotBlank() },
        "assignedPharmacyName" to targetPharmacy?.name?.takeIf { it.isNotBlank() },
        "patientName" to patientName.trim().take(120),
        "doctorName" to doctorName.trim().take(120).takeIf { it.isNotEmpty() },
        "fileLabel" to fileLabel.trim().take(200).takeIf { it.isNotEmpty() },
        "fileType" to fileType.trim().take(40).takeIf { it.isNotEmpty() },
        "notes" to notes.trim().take(500).takeIf { it.isNotEmpty() },
        "status" to "submitted",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      ref.set(payload).await()
      logAudit("RX_SUBMITTED", "prescription", ref.id, "Prescription submitted for ${patientName.trim()}")
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun reviewPrescription(
    prescriptionId: String,
    status: String,
    pharmacistName: String,
    pharmacistRegNo: String,
    dosageSummary: String,
    approvedQuantity: Long,
    durationDays: Long,
    reviewNotes: String,
  ): Result<Unit> {
    val path = "prescriptions/$prescriptionId"
    return try {
      requireUserId()
      require(status in setOf("under_review", "approved", "more_info_required", "rejected"))
      val updateData = mapOf<String, Any?>(
        "status" to status,
        "reviewedByName" to pharmacistName.trim().take(120).takeIf { it.isNotEmpty() },
        "reviewedByRegNo" to pharmacistRegNo.trim().take(80).takeIf { it.isNotEmpty() },
        "verifiedDosageSummary" to dosageSummary.trim().take(300).takeIf { it.isNotEmpty() },
        "approvedQuantity" to approvedQuantity.coerceIn(0L, 1000L),
        "durationDays" to durationDays.coerceIn(0L, 365L),
        "reviewNotes" to reviewNotes.trim().take(500).takeIf { it.isNotEmpty() },
        "updatedAt" to FieldValue.serverTimestamp(),
      ).cleanMap()
      db.collection("prescriptions").document(prescriptionId).update(updateData).await()
      logAudit("RX_REVIEWED", "prescription", prescriptionId, "Pharmacist decision: $status (Reg: $pharmacistRegNo)")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Central Deliveries & Stops ---

  fun observeCustomerDeliveries(userId: String): Flow<List<DeliveryJob>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("deliveries")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(DeliveryJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "deliveries")
    )
  }

  fun observeRiderDeliveries(userId: String): Flow<List<DeliveryJob>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("deliveries")
        .whereEqualTo("riderId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(DeliveryJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "deliveries")
    )
  }

  fun observeAllDeliveries(userId: String): Flow<List<DeliveryJob>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("deliveries")
        .snapshots()
        .map { snap ->
          snap.toObjects(DeliveryJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
        .logAndRethrow(uid, OperationType.LIST, "deliveries")
    )
  }

  fun observeDeliveryStops(deliveryId: String, isAdmin: Boolean): Flow<List<DeliveryStop>> = flow {
    val uid = requireUserId()
    val path = "deliveries/$deliveryId/stops"
    val base = db.collection("deliveries").document(deliveryId).collection("stops")
    val query = if (isAdmin) base else base.whereEqualTo("riderId", uid)
    emitAll(
      query.snapshots()
        .map { snap ->
          snap.toObjects(DeliveryStop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.sequenceNumber }
        }
        .logAndRethrow(uid, OperationType.LIST, path)
    )
  }

  suspend fun assignRiderToDelivery(
    delivery: DeliveryJob,
    riderId: String,
    riderName: String,
  ): Result<Unit> {
    val path = "deliveries/${delivery.id}"
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("deliveries").document(delivery.id),
        mapOf(
          "riderId" to riderId,
          "riderName" to riderName.trim().take(120),
          "status" to "assigned",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.update(
        db.collection("orders").document(delivery.orderId),
        mapOf(
          "riderId" to riderId,
          "riderName" to riderName.trim().take(120),
          "status" to "confirmed",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      val stopsSnap = db.collection("deliveries").document(delivery.id).collection("stops").get().await()
      stopsSnap.documents.forEach { stopDoc ->
        batch.update(
          stopDoc.reference,
          mapOf(
            "riderId" to riderId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      val subSnap = db.collection("pharmacyOrders").whereEqualTo("orderId", delivery.orderId).get().await()
      subSnap.documents.forEach { subDoc ->
        batch.update(
          subDoc.reference,
          mapOf(
            "riderId" to riderId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      logAudit("RIDER_ASSIGNED", "delivery", delivery.id, "Assigned $riderName to ${delivery.orderNumber}")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun completeStop(deliveryId: String, stop: DeliveryStop): Result<Unit> {
    val path = "deliveries/$deliveryId/stops/${stop.id}"
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("deliveries").document(deliveryId).collection("stops").document(stop.id),
        mapOf("status" to "completed", "updatedAt" to FieldValue.serverTimestamp())
      )
      if (stop.stopType == "pharmacy_pickup" && stop.pharmacyOrderId.isNotBlank()) {
        batch.update(
          db.collection("pharmacyOrders").document(stop.pharmacyOrderId),
          mapOf("status" to "picked_up", "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.update(
          db.collection("deliveries").document(deliveryId),
          mapOf("status" to "collecting", "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun completeDeliveryWithOtp(
    delivery: DeliveryJob,
    enteredOtp: String,
    codCollected: Boolean,
    proofNote: String,
  ): Result<Unit> {
    val path = "deliveries/${delivery.id}"
    return try {
      requireUserId()
      require(codCollected) { "Confirm Cash on Delivery collection before completing delivery." }
      if (delivery.deliveryOtp.isNotBlank() && enteredOtp.trim() != delivery.deliveryOtp) {
        return Result.failure(IllegalArgumentException("Incorrect delivery OTP. Ask the customer for code ${delivery.deliveryOtp.take(1)}***."))
      }
      val batch = db.batch()
      batch.update(
        db.collection("deliveries").document(delivery.id),
        mapOf(
          "status" to "delivered",
          "codCollected" to true,
          "proofNote" to proofNote.trim().take(300).ifEmpty { "Handed to customer with OTP confirmation" },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.update(
        db.collection("orders").document(delivery.orderId),
        mapOf(
          "status" to "delivered",
          "paymentStatus" to "collected",
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )
      batch.commit().await()
      logAudit("DELIVERY_COMPLETED", "delivery", delivery.id, "Delivered ${delivery.orderNumber}, COD PKR ${delivery.codAmountPkr} collected")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Settings & Audit ---

  fun observeSettings(userId: String): Flow<MarketplaceSettings> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("settings").document(MARKETPLACE_SETTINGS_DOC_ID)
        .snapshots()
        .map { snap ->
          snap.toObject(MarketplaceSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: MarketplaceSettings()
        }
        .logAndRethrow(uid, OperationType.GET, "settings/$MARKETPLACE_SETTINGS_DOC_ID")
    )
  }

  suspend fun saveSettings(
    zoneName: String,
    baseDeliveryFeePkr: Double,
    extraStopFeePkr: Double,
    defaultCommissionPercent: Double,
    codEnabled: Boolean,
  ): Result<Unit> {
    val path = "settings/$MARKETPLACE_SETTINGS_DOC_ID"
    return try {
      requireUserId()
      db.collection("settings").document(MARKETPLACE_SETTINGS_DOC_ID).set(
        mapOf(
          "zoneName" to zoneName.trim().take(100),
          "baseDeliveryFeePkr" to baseDeliveryFeePkr.coerceIn(0.0, 5000.0),
          "extraStopFeePkr" to extraStopFeePkr.coerceIn(0.0, 5000.0),
          "defaultCommissionPercent" to defaultCommissionPercent.coerceIn(0.0, 50.0),
          "codEnabled" to codEnabled,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      logAudit("SETTINGS_UPDATED", "settings", MARKETPLACE_SETTINGS_DOC_ID, "Updated fee PKR $baseDeliveryFeePkr, commission ${defaultCommissionPercent}%")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeAuditLogs(userId: String): Flow<List<AuditLogEntry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    emitAll(
      db.collection("auditLogs")
        .snapshots()
        .map { snap ->
          snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
            .take(50)
        }
        .logAndRethrow(uid, OperationType.LIST, "auditLogs")
    )
  }

  private suspend fun logAudit(action: String, entityType: String, entityId: String, summary: String) {
    try {
      val uid = auth.currentUser?.uid ?: return
      val ref = db.collection("auditLogs").document()
      ref.set(
        mapOf<String, Any?>(
          "actorId" to uid,
          "actorEmail" to auth.currentUser?.email?.take(160),
          "action" to action.take(80),
          "entityType" to entityType.take(60),
          "entityId" to entityId.take(128),
          "summary" to summary.take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ).cleanMap()
      ).await()
    } catch (_: Exception) {
      // Best-effort audit write; never break user action
    }
  }

  // --- Idempotent Admin Pilot Zone Initializer (Gujranwala) ---

  suspend fun seedPilotMarketplace(): Result<String> {
    return try {
      val uid = requireUserId()
      val batch = db.batch()

      // Settings
      batch.set(
        db.collection("settings").document(MARKETPLACE_SETTINGS_DOC_ID),
        mapOf(
          "zoneName" to "Gujranwala Pilot Zone",
          "baseDeliveryFeePkr" to 150.0,
          "extraStopFeePkr" to 50.0,
          "defaultCommissionPercent" to 10.0,
          "codEnabled" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      )

      // 4 Licensed Pharmacies in Gujranwala
      val pharmacies = listOf(
        SeedPharmacy("pharm_shifa", "Al-Shifa Medical Store", "DSL-GRW-1042", "2028-06-30", "Dr. Salman Tariq", "PPC-A-19284", "+92 300 4128901", "Main Market, Block B, Satellite Town", "Satellite Town", 10.0, 4.9),
        SeedPharmacy("pharm_fazal", "Fazal Din's Pharmacy", "DSL-GRW-2189", "2027-12-31", "Dr. Ayesha Mahmood", "PPC-A-20411", "+92 301 5582314", "Circular Road, Opposite Civil Hospital", "Civil Lines", 12.0, 4.8),
        SeedPharmacy("pharm_careplus", "CarePlus Health Pharmacy", "DSL-GRW-3310", "2028-03-15", "Dr. Bilal Ahmed", "PPC-A-21109", "+92 321 7749032", "Civic Centre Plaza, Model Town", "Model Town", 9.0, 4.7),
        SeedPharmacy("pharm_medix", "Medix Central Chemist", "DSL-GRW-4077", "2027-09-20", "Dr. Hina Raza", "PPC-A-22045", "+92 333 6610498", "Main Boulevard, Peoples Colony", "Peoples Colony", 11.0, 4.8),
      )

      pharmacies.forEach { p ->
        batch.set(
          db.collection("pharmacies").document(p.id),
          mapOf(
            "name" to p.name,
            "ownerId" to uid,
            "licenseNumber" to p.license,
            "licenseExpiry" to p.expiry,
            "qualifiedPersonName" to p.qpName,
            "qualifiedPersonRegNo" to p.qpReg,
            "qualifiedPersonVerified" to true,
            "onlineSaleAuthorized" to true,
            "phone" to p.phone,
            "address" to p.address,
            "area" to p.area,
            "city" to "Gujranwala",
            "openingHours" to "08:00 - 23:00",
            "status" to "approved",
            "commissionPercent" to p.comm,
            "rating" to p.rating,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // 10 Shared Catalogue Medicines
      val products = listOf(
        SeedProduct("prod_panadol", "Panadol Extra", "Paracetamol + Caffeine", "GSK", "500mg/65mg", "Tablet", "Pack of 20", "Pain & Fever", "Effective relief from headaches, fever, and mild body pain.", false),
        SeedProduct("prod_augmentin", "Augmentin 625", "Co-Amoxiclav", "GSK", "625mg", "Tablet", "Pack of 6", "Antibiotics", "Broad-spectrum antibiotic. Valid prescription required before dispensing.", true),
        SeedProduct("prod_risek", "Risek 20", "Omeprazole", "Getz Pharma", "20mg", "Capsule", "Pack of 14", "Digestive", "Proton pump inhibitor for acidity, GERD, and gastric relief.", false),
        SeedProduct("prod_glucophage", "Glucophage 500", "Metformin HCl", "Merck", "500mg", "Tablet", "Pack of 30", "Diabetes & Heart", "First-line glycemic control therapy. Pharmacist review required.", true),
        SeedProduct("prod_lipitor", "Lipitor 20", "Atorvastatin", "Pfizer", "20mg", "Tablet", "Pack of 10", "Diabetes & Heart", "Cholesterol management therapy. Prescription required.", true),
        SeedProduct("prod_brufen", "Brufen 400", "Ibuprofen", "Abbott", "400mg", "Tablet", "Pack of 20", "Pain & Fever", "Anti-inflammatory pain relief for muscular and joint discomfort.", false),
        SeedProduct("prod_azomax", "Azomax 500", "Azithromycin", "Sandoz", "500mg", "Capsule", "Pack of 6", "Antibiotics", "Macrolide antibiotic course. Valid prescription required.", true),
        SeedProduct("prod_concor", "Concor 5", "Bisoprolol", "Merck", "5mg", "Tablet", "Pack of 14", "Diabetes & Heart", "Blood pressure and heart rate support. Prescription required.", true),
        SeedProduct("prod_vitd", "Sunny-D 5000", "Cholecalciferol (Vit D3)", "Nutrifactor", "5000 IU", "Softgel", "Pack of 30", "Vitamins", "Daily Vitamin D3 bone and immune health supplement.", false),
        SeedProduct("prod_disprin", "Disprin CV", "Aspirin", "Reckitt", "75mg", "Tablet", "Pack of 30", "Pain & Fever", "Low-dose dispersible aspirin tablets.", false),
      )

      products.forEach { prod ->
        batch.set(
          db.collection("products").document(prod.id),
          mapOf(
            "name" to prod.name,
            "genericName" to prod.generic,
            "brandName" to prod.brand,
            "strength" to prod.strength,
            "dosageForm" to prod.form,
            "packSize" to prod.pack,
            "category" to prod.category,
            "description" to prod.desc,
            "requiresPrescription" to prod.rx,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      // Multi-Pharmacy Price & Stock Listings (allows real price comparison!)
      val listings = listOf(
        Triple("pharm_shifa", "prod_panadol", Pair(95.0, 120L)),
        Triple("pharm_fazal", "prod_panadol", Pair(98.0, 85L)),
        Triple("pharm_careplus", "prod_panadol", Pair(92.0, 64L)),
        Triple("pharm_shifa", "prod_augmentin", Pair(420.0, 40L)),
        Triple("pharm_fazal", "prod_augmentin", Pair(410.0, 32L)),
        Triple("pharm_medix", "prod_augmentin", Pair(428.0, 26L)),
        Triple("pharm_shifa", "prod_risek", Pair(245.0, 75L)),
        Triple("pharm_careplus", "prod_risek", Pair(238.0, 50L)),
        Triple("pharm_fazal", "prod_glucophage", Pair(180.0, 90L)),
        Triple("pharm_medix", "prod_glucophage", Pair(175.0, 60L)),
        Triple("pharm_careplus", "prod_lipitor", Pair(590.0, 38L)),
        Triple("pharm_fazal", "prod_lipitor", Pair(575.0, 29L)),
        Triple("pharm_shifa", "prod_brufen", Pair(115.0, 110L)),
        Triple("pharm_medix", "prod_brufen", Pair(110.0, 72L)),
        Triple("pharm_shifa", "prod_azomax", Pair(465.0, 28L)),
        Triple("pharm_fazal", "prod_azomax", Pair(455.0, 22L)),
        Triple("pharm_careplus", "prod_concor", Pair(310.0, 44L)),
        Triple("pharm_medix", "prod_concor", Pair(302.0, 36L)),
        Triple("pharm_shifa", "prod_vitd", Pair(890.0, 55L)),
        Triple("pharm_careplus", "prod_vitd", Pair(860.0, 41L)),
        Triple("pharm_fazal", "prod_disprin", Pair(78.0, 140L)),
        Triple("pharm_medix", "prod_disprin", Pair(75.0, 95L)),
      )

      val pharmMap = pharmacies.associateBy { it.id }
      val prodMap = products.associateBy { it.id }

      listings.forEachIndexed { index, (pharmId, prodId, priceStock) ->
        val p = pharmMap.getValue(pharmId)
        val prod = prodMap.getValue(prodId)
        val docId = "list_${pharmId.removePrefix("pharm_")}_${prodId.removePrefix("prod_")}"
        batch.set(
          db.collection("pharmacyProducts").document(docId),
          mapOf(
            "pharmacyId" to p.id,
            "pharmacyName" to p.name,
            "pharmacyOwnerId" to uid,
            "pharmacyAddress" to p.address,
            "pharmacyArea" to p.area,
            "pharmacyPhone" to p.phone,
            "commissionPercent" to p.comm,
            "productId" to prod.id,
            "productName" to prod.name,
            "genericName" to prod.generic,
            "strength" to prod.strength,
            "dosageForm" to prod.form,
            "category" to prod.category,
            "requiresPrescription" to prod.rx,
            "sku" to "SKU-${100 + index}",
            "batchNumber" to "BCH-${2026}-${10 + (index % 9)}",
            "expiryDate" to if (index % 2 == 0) "2028-05-31" else "2027-11-30",
            "pricePkr" to priceStock.first,
            "stockQuantity" to priceStock.second,
            "available" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }

      batch.commit().await()
      logAudit("SEED_PILOT_ZONE", "settings", "gujranwala_pilot", "Initialized 4 licensed pharmacies, 10 medicines, and 22 listings")
      Result.success("Gujranwala Pilot Zone initialized (4 pharmacies, 10 medicines, 22 listings).")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "pharmacies/products")
      Result.failure(e)
    }
  }

  private data class SeedPharmacy(
    val id: String,
    val name: String,
    val license: String,
    val expiry: String,
    val qpName: String,
    val qpReg: String,
    val phone: String,
    val address: String,
    val area: String,
    val comm: Double,
    val rating: Double,
  )

  private data class SeedProduct(
    val id: String,
    val name: String,
    val generic: String,
    val brand: String,
    val strength: String,
    val form: String,
    val pack: String,
    val category: String,
    val desc: String,
    val rx: Boolean,
  )
}

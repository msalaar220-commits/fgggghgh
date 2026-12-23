package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AuditLogEntry
import com.example.data.CartItem
import com.example.data.CustomerAddress
import com.example.data.DeliveryJob
import com.example.data.DeliveryStop
import com.example.data.MarketplaceOrder
import com.example.data.MarketplaceSettings
import com.example.data.MedicineProduct
import com.example.data.Pharmacy
import com.example.data.PharmacyListing
import com.example.data.PharmacyOrder
import com.example.data.PharmlyRepository
import com.example.data.PrescriptionRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkspaceRole
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PharmlyViewModel(
  private val repository: PharmlyRepository,
  val currentUserId: String,
  val currentUserEmail: String?,
  private val displayName: String?,
  private val isEmailVerified: Boolean,
) : ViewModel() {

  val isPlatformAdmin: Boolean =
    isEmailVerified && currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true)

  private val _activeWorkspace = MutableStateFlow(WorkspaceRole.CUSTOMER)
  val activeWorkspace: StateFlow<WorkspaceRole> = _activeWorkspace.asStateFlow()

  private val _selectedCategory = MutableStateFlow("All")
  val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _riderOnline = MutableStateFlow(true)
  val riderOnline: StateFlow<Boolean> = _riderOnline.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages = _messages.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(currentUserId, displayName, currentUserEmail)
    }
  }

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(friendlyErrorMessage(rootError, "Failed to load $label")))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  // Customer streams
  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiState("profile")

  val addresses: StateFlow<UiState<List<CustomerAddress>>> =
    repository.observeAddresses(currentUserId).toUiState("addresses")

  val approvedPharmacies: StateFlow<UiState<List<Pharmacy>>> =
    repository.observeApprovedPharmacies(currentUserId).toUiState("pharmacies")

  val products: StateFlow<UiState<List<MedicineProduct>>> =
    repository.observeActiveProducts(currentUserId).toUiState("medicines")

  val availableListings: StateFlow<UiState<List<PharmacyListing>>> =
    repository.observeAvailableListings(currentUserId).toUiState("listings")

  val cartItems: StateFlow<UiState<List<CartItem>>> =
    repository.observeCart(currentUserId).toUiState("cart")

  val customerOrders: StateFlow<UiState<List<MarketplaceOrder>>> =
    repository.observeCustomerOrders(currentUserId).toUiState("orders")

  val customerSubOrders: StateFlow<UiState<List<PharmacyOrder>>> =
    repository.observeCustomerSubOrders(currentUserId).toUiState("pharmacy orders")

  val customerPrescriptions: StateFlow<UiState<List<PrescriptionRecord>>> =
    repository.observeCustomerPrescriptions(currentUserId).toUiState("prescriptions")

  val customerDeliveries: StateFlow<UiState<List<DeliveryJob>>> =
    repository.observeCustomerDeliveries(currentUserId).toUiState("deliveries")

  val settings: StateFlow<UiState<MarketplaceSettings>> =
    repository.observeSettings(currentUserId).toUiState("settings")

  // Portal streams (scoped securely by role)
  val portalPharmacies: StateFlow<UiState<List<Pharmacy>>> =
    (if (isPlatformAdmin) repository.observeAllPharmacies(currentUserId) else repository.observeOwnerPharmacies(currentUserId))
      .toUiState("portal pharmacies")

  val portalListings: StateFlow<UiState<List<PharmacyListing>>> =
    (if (isPlatformAdmin) repository.observeAllListings(currentUserId) else repository.observeOwnerListings(currentUserId))
      .toUiState("portal listings")

  val portalSubOrders: StateFlow<UiState<List<PharmacyOrder>>> =
    (if (isPlatformAdmin) repository.observeAllSubOrders(currentUserId) else repository.observeOwnerSubOrders(currentUserId))
      .toUiState("portal suborders")

  val portalPrescriptions: StateFlow<UiState<List<PrescriptionRecord>>> =
    (if (isPlatformAdmin) repository.observeAllPrescriptions(currentUserId) else repository.observePharmacyPrescriptions(currentUserId))
      .toUiState("portal prescriptions")

  val portalDeliveries: StateFlow<UiState<List<DeliveryJob>>> =
    (if (isPlatformAdmin) repository.observeAllDeliveries(currentUserId) else repository.observeRiderDeliveries(currentUserId))
      .toUiState("portal deliveries")

  val adminOrders: StateFlow<UiState<List<MarketplaceOrder>>> =
    (if (isPlatformAdmin) repository.observeAllOrders(currentUserId) else repository.observeCustomerOrders(currentUserId))
      .toUiState("admin orders")

  val auditLogs: StateFlow<UiState<List<AuditLogEntry>>> =
    if (isPlatformAdmin) {
      repository.observeAuditLogs(currentUserId).toUiState("audit logs")
    } else {
      MutableStateFlow<UiState<List<AuditLogEntry>>>(UiState.Success(emptyList())).asStateFlow()
    }

  fun observeStopsForDelivery(deliveryId: String): Flow<List<DeliveryStop>> =
    repository.observeDeliveryStops(deliveryId, isAdmin = isPlatformAdmin)

  // UI state setters
  fun switchWorkspace(role: WorkspaceRole) {
    _activeWorkspace.value = role
  }

  fun setCategory(category: String) {
    _selectedCategory.value = category
  }

  fun setSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun toggleRiderOnline() {
    _riderOnline.value = !_riderOnline.value
    emitMessage(if (_riderOnline.value) "You are now Online for deliveries." else "You are now Offline.")
  }

  private fun emitMessage(message: String) {
    _messages.tryEmit(message)
  }

  private fun runAction(successMessage: String? = null, block: suspend () -> Result<*>) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        val result = block()
        result.onSuccess { value ->
          when {
            successMessage != null -> emitMessage(successMessage)
            value is String && value.isNotBlank() -> emitMessage(value)
          }
        }.onFailure { err ->
          emitMessage(friendlyErrorMessage(err, "Action failed. Please try again."))
        }
      } finally {
        _isBusy.value = false
      }
    }
  }

  // Actions
  fun seedPilotMarketplace() = runAction { repository.seedPilotMarketplace() }

  fun updateProfile(fullName: String, phone: String, language: String) =
    runAction("Profile updated.") { repository.updateUserProfile(fullName, phone, language) }

  fun saveAddress(
    label: String,
    recipientName: String,
    phone: String,
    addressLine: String,
    area: String,
    city: String,
    defaultAddress: Boolean,
  ) = runAction("Delivery address saved.") {
    repository.saveAddress(label, recipientName, phone, addressLine, area, city, defaultAddress)
  }

  fun deleteAddress(addressId: String) =
    runAction("Address removed.") { repository.deleteAddress(addressId) }

  fun addToCart(listing: PharmacyListing, durationDays: Long) =
    runAction("Added ${listing.productName} from ${listing.pharmacyName}.") {
      repository.addToCart(listing, durationDays)
    }

  fun updateCartItem(cartItemId: String, quantity: Long, durationDays: Long) =
    runAction { repository.updateCartItem(cartItemId, quantity, durationDays) }

  fun removeCartItem(cartItemId: String) =
    runAction("Removed item from cart.") { repository.removeCartItem(cartItemId) }

  fun placeSplitOrder(
    cartItems: List<CartItem>,
    address: CustomerAddress,
    settings: MarketplaceSettings,
    customerName: String,
    prescriptionId: String?,
    notes: String,
    onPlaced: (String) -> Unit,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        val result = repository.placeSplitOrder(cartItems, address, settings, customerName, prescriptionId, notes)
        result.onSuccess { orderNumber ->
          emitMessage("Order $orderNumber placed (COD).")
          onPlaced(orderNumber)
        }.onFailure { err ->
          emitMessage(friendlyErrorMessage(err, "Checkout failed."))
        }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun cancelOrder(orderId: String) =
    runAction("Order cancelled.") { repository.cancelOrder(orderId) }

  fun submitPrescription(
    customerName: String,
    patientName: String,
    doctorName: String,
    notes: String,
    fileLabel: String,
    fileType: String,
    targetPharmacy: Pharmacy?,
  ) = runAction("Prescription submitted for pharmacist review.") {
    repository.submitPrescription(customerName, patientName, doctorName, notes, fileLabel, fileType, targetPharmacy)
  }

  fun registerPharmacy(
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
  ) = runAction("Pharmacy application submitted (Pending Admin Approval).") {
    repository.registerPharmacy(
      name, licenseNumber, licenseExpiry, qualifiedPersonName, qualifiedPersonRegNo,
      phone, address, area, city, openingHours,
    )
  }

  fun updatePharmacyAdmin(
    pharmacyId: String,
    status: String,
    commissionPercent: Double,
    qualifiedPersonVerified: Boolean,
    onlineSaleAuthorized: Boolean,
  ) = runAction("Pharmacy updated ($status).") {
    repository.updatePharmacyAdmin(pharmacyId, status, commissionPercent, qualifiedPersonVerified, onlineSaleAuthorized)
  }

  fun saveListing(
    listingId: String?,
    pharmacy: Pharmacy,
    product: MedicineProduct,
    pricePkr: Double,
    stockQuantity: Long,
    batchNumber: String,
    expiryDate: String,
    available: Boolean,
  ) = runAction("Inventory listing saved.") {
    repository.saveOrUpdateListing(listingId, pharmacy, product, pricePkr, stockQuantity, batchNumber, expiryDate, available)
  }

  fun updateSubOrderStatus(subOrderId: String, status: String) =
    runAction("Pharmacy order marked $status.") { repository.updateSubOrderStatus(subOrderId, status) }

  fun updateSubOrderPayoutStatus(subOrderId: String, payoutStatus: String) =
    runAction("Settlement marked $payoutStatus.") { repository.updateSubOrderPayoutStatus(subOrderId, payoutStatus) }

  fun reviewPrescription(
    prescriptionId: String,
    status: String,
    pharmacistName: String,
    pharmacistRegNo: String,
    dosageSummary: String,
    approvedQuantity: Long,
    durationDays: Long,
    reviewNotes: String,
  ) = runAction("Prescription decision recorded ($status).") {
    repository.reviewPrescription(
      prescriptionId, status, pharmacistName, pharmacistRegNo,
      dosageSummary, approvedQuantity, durationDays, reviewNotes,
    )
  }

  fun assignRiderToSelf(delivery: DeliveryJob) =
    runAction("Assigned delivery ${delivery.orderNumber} to you.") {
      repository.assignRiderToDelivery(delivery, currentUserId, displayName ?: "Pharmly Rider")
    }

  fun completeStop(deliveryId: String, stop: DeliveryStop) =
    runAction("Stop marked completed.") { repository.completeStop(deliveryId, stop) }

  fun completeDeliveryWithOtp(
    delivery: DeliveryJob,
    otp: String,
    codCollected: Boolean,
    proofNote: String,
  ) = runAction("Delivery completed & COD confirmed.") {
    repository.completeDeliveryWithOtp(delivery, otp, codCollected, proofNote)
  }

  fun saveSettings(
    zoneName: String,
    baseDeliveryFeePkr: Double,
    extraStopFeePkr: Double,
    defaultCommissionPercent: Double,
    codEnabled: Boolean,
  ) = runAction("Marketplace settings saved.") {
    repository.saveSettings(zoneName, baseDeliveryFeePkr, extraStopFeePkr, defaultCommissionPercent, codEnabled)
  }

  private companion object {
    const val TAG = "PharmlyVM"
  }
}

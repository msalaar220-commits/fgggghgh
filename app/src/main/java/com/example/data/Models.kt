package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceRole(val label: String) {
  CUSTOMER("Customer"),
  PHARMACY("Pharmacy"),
  RIDER("Rider"),
  ADMIN("Admin"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val email: String = "",
  val phone: String = "",
  val preferredLanguage: String = "en",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomerAddress(
  @DocumentId val id: String = "",
  val label: String = "Home",
  val recipientName: String = "",
  val phone: String = "",
  val addressLine: String = "",
  val area: String = "",
  val city: String = "Gujranwala",
  val defaultAddress: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Pharmacy(
  @DocumentId val id: String = "",
  val name: String = "",
  val ownerId: String = "",
  val licenseNumber: String = "",
  val licenseExpiry: String = "",
  val qualifiedPersonName: String = "",
  val qualifiedPersonRegNo: String = "",
  val qualifiedPersonVerified: Boolean = false,
  val onlineSaleAuthorized: Boolean = false,
  val phone: String = "",
  val address: String = "",
  val area: String = "",
  val city: String = "Gujranwala",
  val openingHours: String = "09:00 - 22:00",
  val status: String = "pending",
  val commissionPercent: Double = 10.0,
  val rating: Double = 4.7,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MedicineProduct(
  @DocumentId val id: String = "",
  val name: String = "",
  val genericName: String = "",
  val brandName: String = "",
  val strength: String = "",
  val dosageForm: String = "",
  val packSize: String = "",
  val category: String = "",
  val description: String = "",
  val requiresPrescription: Boolean = false,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PharmacyListing(
  @DocumentId val id: String = "",
  val pharmacyId: String = "",
  val pharmacyName: String = "",
  val pharmacyOwnerId: String = "",
  val pharmacyAddress: String = "",
  val pharmacyArea: String = "",
  val pharmacyPhone: String = "",
  val commissionPercent: Double = 10.0,
  val productId: String = "",
  val productName: String = "",
  val genericName: String = "",
  val strength: String = "",
  val dosageForm: String = "",
  val category: String = "",
  val requiresPrescription: Boolean = false,
  val sku: String = "",
  val batchNumber: String = "",
  val expiryDate: String = "",
  val pricePkr: Double = 0.0,
  val stockQuantity: Long = 0L,
  val available: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItem(
  @DocumentId val id: String = "",
  val pharmacyProductId: String = "",
  val productId: String = "",
  val productName: String = "",
  val strength: String = "",
  val dosageForm: String = "",
  val pharmacyId: String = "",
  val pharmacyName: String = "",
  val pharmacyOwnerId: String = "",
  val pharmacyAddress: String = "",
  val pharmacyPhone: String = "",
  val commissionPercent: Double = 10.0,
  val unitPricePkr: Double = 0.0,
  val quantity: Long = 1L,
  val durationDays: Long = 7L,
  val requiresPrescription: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrescriptionRecord(
  @DocumentId val id: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val assignedPharmacyId: String = "",
  val assignedPharmacyOwnerId: String = "",
  val assignedPharmacyName: String = "",
  val patientName: String = "",
  val doctorName: String = "",
  val fileLabel: String = "",
  val fileType: String = "",
  val notes: String = "",
  val status: String = "submitted",
  val reviewNotes: String = "",
  val reviewedByName: String = "",
  val reviewedByRegNo: String = "",
  val verifiedDosageSummary: String = "",
  val approvedQuantity: Long = 0L,
  val durationDays: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketplaceOrder(
  @DocumentId val id: String = "",
  val orderNumber: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val phone: String = "",
  val addressLabel: String = "",
  val addressLine: String = "",
  val area: String = "",
  val city: String = "Gujranwala",
  val prescriptionId: String = "",
  val requiresPrescription: Boolean = false,
  val pharmacyIds: List<String> = emptyList(),
  val pharmacyOwnerIds: List<String> = emptyList(),
  val pharmacyCount: Long = 1L,
  val status: String = "placed",
  val subtotalPkr: Double = 0.0,
  val deliveryFeePkr: Double = 0.0,
  val discountPkr: Double = 0.0,
  val totalPkr: Double = 0.0,
  val paymentMethod: String = "cod",
  val paymentStatus: String = "pending",
  val customerNotes: String = "",
  val riderId: String = "",
  val riderName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PharmacyOrder(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val orderNumber: String = "",
  val customerId: String = "",
  val pharmacyId: String = "",
  val pharmacyName: String = "",
  val pharmacyOwnerId: String = "",
  val pharmacyAddress: String = "",
  val itemsSummary: String = "",
  val itemCount: Long = 1L,
  val subtotalPkr: Double = 0.0,
  val commissionPercent: Double = 10.0,
  val commissionPkr: Double = 0.0,
  val pharmacyPayoutPkr: Double = 0.0,
  val payoutStatus: String = "pending",
  val status: String = "pending",
  val requiresPrescription: Boolean = false,
  val prescriptionId: String = "",
  val riderId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryJob(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val orderNumber: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val dropoffAddress: String = "",
  val dropoffArea: String = "",
  val codAmountPkr: Double = 0.0,
  val riderId: String = "",
  val riderName: String = "",
  val status: String = "unassigned",
  val deliveryOtp: String = "",
  val proofNote: String = "",
  val codCollected: Boolean = false,
  val pickupStopsCount: Long = 1L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeliveryStop(
  @DocumentId val id: String = "",
  val deliveryId: String = "",
  val orderId: String = "",
  val customerId: String = "",
  val riderId: String = "",
  val pharmacyOrderId: String = "",
  val stopType: String = "pharmacy_pickup",
  val sequenceNumber: Long = 1L,
  val title: String = "",
  val address: String = "",
  val contactPhone: String = "",
  val status: String = "pending",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MarketplaceSettings(
  @DocumentId val id: String = "",
  val zoneName: String = "Gujranwala Pilot Zone",
  val baseDeliveryFeePkr: Double = 150.0,
  val extraStopFeePkr: Double = 50.0,
  val defaultCommissionPercent: Double = 10.0,
  val codEnabled: Boolean = true,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
  @DocumentId val id: String = "",
  val actorId: String = "",
  val actorEmail: String = "",
  val action: String = "",
  val entityType: String = "",
  val entityId: String = "",
  val summary: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

const val ADMIN_EMAIL = "msalaar220@gmail.com"
const val MARKETPLACE_SETTINGS_DOC_ID = "marketplace"

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MedicineProduct
import com.example.data.Pharmacy
import com.example.data.PharmacyListing
import com.example.data.PharmacyOrder
import com.example.data.PrescriptionRecord
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr

@Composable
fun PharmacyPortalScreen(
  pharmaciesState: UiState<List<Pharmacy>>,
  subOrdersState: UiState<List<PharmacyOrder>>,
  prescriptionsState: UiState<List<PrescriptionRecord>>,
  listingsState: UiState<List<PharmacyListing>>,
  productsState: UiState<List<MedicineProduct>>,
  onUpdateSubOrderStatus: (String, String) -> Unit,
  onReviewPrescription: (
    prescriptionId: String,
    status: String,
    pharmacistName: String,
    regNo: String,
    dosageSummary: String,
    qty: Long,
    durationDays: Long,
    notes: String,
  ) -> Unit,
  onSaveListing: (
    listingId: String?,
    pharmacy: Pharmacy,
    product: MedicineProduct,
    pricePkr: Double,
    stock: Long,
    batch: String,
    expiry: String,
    available: Boolean,
  ) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var rxToReview by remember { mutableStateOf<PrescriptionRecord?>(null) }
  var listingToEdit by remember { mutableStateOf<PharmacyListing?>(null) }

  val pharmacies = (pharmaciesState as? UiState.Success)?.data.orEmpty()
  val subOrders = (subOrdersState as? UiState.Success)?.data.orEmpty()
  val prescriptions = (prescriptionsState as? UiState.Success)?.data.orEmpty()
  val listings = (listingsState as? UiState.Success)?.data.orEmpty()
  val products = (productsState as? UiState.Success)?.data.orEmpty()

  Column(modifier = Modifier.fillMaxSize()) {
    // KPI Header
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      MetricCard(
        title = "Orders",
        value = subOrders.size.toString(),
        subtitle = "${subOrders.count { it.status == "pending" }} pending",
        modifier = Modifier.weight(1f),
      )
      MetricCard(
        title = "Rx Queue",
        value = prescriptions.count { it.status in setOf("submitted", "under_review") }.toString(),
        subtitle = "To verify",
        modifier = Modifier.weight(1f),
      )
      MetricCard(
        title = "Listings",
        value = listings.size.toString(),
        subtitle = "${pharmacies.size} branch(es)",
        modifier = Modifier.weight(1f),
      )
    }

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Orders") })
      Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Rx Queue") })
      Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Inventory") })
    }

    when (selectedTab) {
      0 -> {
        when (subOrdersState) {
          is UiState.Loading -> LoadingCard("Loading pharmacy orders…")
          is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(subOrdersState.message) }
          is UiState.Success -> {
            if (subOrders.isEmpty()) {
              Box(Modifier.padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Outlined.ReceiptLong,
                  title = "No pharmacy orders yet",
                  subtitle = "Incoming customer split orders for your licensed pharmacy will appear here.",
                )
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(subOrders, key = { it.id }) { sub ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text("${sub.orderNumber} • ${sub.pharmacyName}", style = MaterialTheme.typography.titleSmall)
                          Text(sub.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(sub.status)
                      }
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(
                        text = "Subtotal: ${formatPkr(sub.subtotalPkr)} • Commission: ${formatPkr(sub.commissionPkr)} (${sub.commissionPercent}%) • Payout: ${formatPkr(sub.pharmacyPayoutPkr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      Spacer(modifier = Modifier.height(10.dp))
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (sub.status) {
                          "pending" -> {
                            Button(onClick = { onUpdateSubOrderStatus(sub.id, "accepted") }, modifier = Modifier.weight(1f)) {
                              Text("Accept")
                            }
                            OutlinedButton(onClick = { onUpdateSubOrderStatus(sub.id, "rejected") }, modifier = Modifier.weight(1f)) {
                              Text("Reject")
                            }
                          }
                          "accepted" -> Button(onClick = { onUpdateSubOrderStatus(sub.id, "preparing") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Start Preparing")
                          }
                          "preparing" -> Button(onClick = { onUpdateSubOrderStatus(sub.id, "ready_for_pickup") }, modifier = Modifier.fillMaxWidth()) {
                            Text("Mark Ready for Pickup")
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        when (prescriptionsState) {
          is UiState.Loading -> LoadingCard("Loading prescription queue…")
          is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(prescriptionsState.message) }
          is UiState.Success -> {
            if (prescriptions.isEmpty()) {
              Box(Modifier.padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Outlined.Description,
                  title = "Rx Queue Clear",
                  subtitle = "Customer prescriptions assigned to your pharmacy appear here for qualified pharmacist review.",
                )
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(prescriptions, key = { it.id }) { rx ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text("Patient: ${rx.patientName}", style = MaterialTheme.typography.titleMedium)
                          Text(
                            "Doctor: ${rx.doctorName.ifBlank { "Not specified" }} • ${rx.assignedPharmacyName.ifBlank { "Unassigned" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        StatusPill(rx.status)
                      }
                      if (rx.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rx.notes, style = MaterialTheme.typography.bodyMedium)
                      }
                      if (rx.verifiedDosageSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                          "Verified: ${rx.verifiedDosageSummary} (${rx.approvedQuantity} qty / ${rx.durationDays}d) • Reg: ${rx.reviewedByRegNo}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                      Spacer(modifier = Modifier.height(10.dp))
                      Button(
                        onClick = { rxToReview = rx },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Review & Verify Prescription")
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      2 -> {
        when (listingsState) {
          is UiState.Loading -> LoadingCard("Loading inventory…")
          is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(listingsState.message) }
          is UiState.Success -> {
            if (listings.isEmpty()) {
              Box(Modifier.padding(16.dp)) {
                EmptyStateCard(
                  icon = Icons.Outlined.Inventory2,
                  title = "No inventory listings",
                  subtitle = "Once your pharmacy is approved, stock and FEFO batch expiry listings appear here.",
                )
              }
            } else {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(listings, key = { it.id }) { item ->
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.padding(14.dp),
                    ) {
                      Icon(Icons.Outlined.LocalPharmacy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                      Spacer(modifier = Modifier.width(10.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(item.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                          "${item.pharmacyName} • Stock: ${item.stockQuantity} • Batch: ${item.batchNumber.ifBlank { "-" }}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                          "Exp: ${item.expiryDate.ifBlank { "-" }} • ${formatPkr(item.pricePkr)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                      IconButton(onClick = { listingToEdit = item }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit listing", tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (rxToReview != null) {
    PharmacistReviewModal(
      rx = rxToReview!!,
      onDismiss = { rxToReview = null },
      onSubmit = { status, name, reg, dosage, qty, days, notes ->
        onReviewPrescription(rxToReview!!.id, status, name, reg, dosage, qty, days, notes)
        rxToReview = null
      },
    )
  }

  if (listingToEdit != null) {
    EditListingModal(
      listing = listingToEdit!!,
      onDismiss = { listingToEdit = null },
      onSave = { price, stock, batch, expiry, available ->
        val pharm = pharmacies.firstOrNull { it.id == listingToEdit!!.pharmacyId } ?: Pharmacy(
          id = listingToEdit!!.pharmacyId,
          name = listingToEdit!!.pharmacyName,
          ownerId = listingToEdit!!.pharmacyOwnerId,
          address = listingToEdit!!.pharmacyAddress,
          phone = listingToEdit!!.pharmacyPhone,
          commissionPercent = listingToEdit!!.commissionPercent,
        )
        val prod = products.firstOrNull { it.id == listingToEdit!!.productId } ?: MedicineProduct(
          id = listingToEdit!!.productId,
          name = listingToEdit!!.productName,
        )
        onSaveListing(listingToEdit!!.id, pharm, prod, price, stock, batch, expiry, available)
        listingToEdit = null
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PharmacistReviewModal(
  rx: PrescriptionRecord,
  onDismiss: () -> Unit,
  onSubmit: (status: String, name: String, reg: String, dosage: String, qty: Long, days: Long, notes: String) -> Unit,
) {
  var status by remember { mutableStateOf("approved") }
  var pharmacistName by remember { mutableStateOf(rx.reviewedByName.ifBlank { "Dr. Salman Tariq" }) }
  var regNo by remember { mutableStateOf(rx.reviewedByRegNo.ifBlank { "PPC-A-19284" }) }
  var dosage by remember { mutableStateOf(rx.verifiedDosageSummary.ifBlank { "1 tablet twice daily after meals" }) }
  var qty by remember { mutableStateOf(if (rx.approvedQuantity > 0) rx.approvedQuantity.toString() else "14") }
  var days by remember { mutableStateOf(if (rx.durationDays > 0) rx.durationDays.toString() else "7") }
  var notes by remember { mutableStateOf(rx.reviewNotes) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text("Pharmacist Clinical Verification", style = MaterialTheme.typography.headlineSmall)
      Text("Patient: ${rx.patientName} • Note: ${rx.notes.ifBlank { "No notes" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("approved", "more_info_required", "rejected").forEach { opt ->
          FilterChip(
            selected = status == opt,
            onClick = { status = opt },
            label = { Text(opt.replace('_', ' ')) },
            modifier = Modifier.height(48.dp),
          )
        }
      }
      OutlinedTextField(value = pharmacistName, onValueChange = { pharmacistName = it }, label = { Text("Qualified Pharmacist Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("Registration No. (PPC) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = dosage, onValueChange = { dosage = it }, label = { Text("Verified Dosage Instructions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text("Approved Qty") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Duration Days") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Professional Review Notes") }, modifier = Modifier.fillMaxWidth())
      Button(
        onClick = {
          onSubmit(status, pharmacistName, regNo, dosage, qty.toLongOrNull() ?: 0L, days.toLongOrNull() ?: 0L, notes)
        },
        enabled = pharmacistName.isNotBlank() && regNo.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
      ) {
        Text("Record Professional Decision")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditListingModal(
  listing: PharmacyListing,
  onDismiss: () -> Unit,
  onSave: (price: Double, stock: Long, batch: String, expiry: String, available: Boolean) -> Unit,
) {
  var price by remember { mutableStateOf(listing.pricePkr.toInt().toString()) }
  var stock by remember { mutableStateOf(listing.stockQuantity.toString()) }
  var batch by remember { mutableStateOf(listing.batchNumber) }
  var expiry by remember { mutableStateOf(listing.expiryDate) }
  var available by remember { mutableStateOf(listing.available) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text("Edit ${listing.productName}", style = MaterialTheme.typography.headlineSmall)
      Text(listing.pharmacyName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Price (PKR)") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stock Qty") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text("FEFO Batch #") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Available in marketplace", style = MaterialTheme.typography.bodyLarge)
        Switch(checked = available, onCheckedChange = { available = it })
      }
      Button(
        onClick = { onSave(price.toDoubleOrNull() ?: listing.pricePkr, stock.toLongOrNull() ?: listing.stockQuantity, batch, expiry, available) },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
      ) {
        Text("Update Inventory")
      }
    }
  }
}

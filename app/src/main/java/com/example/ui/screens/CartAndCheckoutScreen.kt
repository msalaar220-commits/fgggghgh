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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.CustomerAddress
import com.example.data.MarketplaceSettings
import com.example.data.PrescriptionRecord
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.QuantityStepper
import com.example.ui.components.RxBadge
import com.example.ui.components.formatPkr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartAndCheckoutScreen(
  cartState: UiState<List<CartItem>>,
  addressesState: UiState<List<CustomerAddress>>,
  prescriptionsState: UiState<List<PrescriptionRecord>>,
  settingsState: UiState<MarketplaceSettings>,
  customerName: String,
  isBusy: Boolean,
  onBrowseMedicines: () -> Unit,
  onUpdateCartItem: (String, Long, Long) -> Unit,
  onRemoveCartItem: (String) -> Unit,
  onAddAddress: (label: String, recipient: String, phone: String, line: String, area: String, city: String) -> Unit,
  onPlaceOrder: (
    cartItems: List<CartItem>,
    address: CustomerAddress,
    settings: MarketplaceSettings,
    prescriptionId: String?,
    notes: String,
  ) -> Unit,
) {
  val addresses = (addressesState as? UiState.Success)?.data.orEmpty()
  val prescriptions = (prescriptionsState as? UiState.Success)?.data.orEmpty()
  val settings = (settingsState as? UiState.Success)?.data ?: MarketplaceSettings()

  var selectedAddressId by remember(addresses) {
    mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id.orEmpty())
  }
  var selectedRxId by remember(prescriptions) { mutableStateOf(prescriptions.firstOrNull()?.id.orEmpty()) }
  var customerNotes by remember { mutableStateOf("") }
  var showAddAddressSheet by remember { mutableStateOf(false) }

  when (cartState) {
    is UiState.Loading -> LoadingCard("Loading your cart…")
    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(cartState.message) }
    is UiState.Success -> {
      val items = cartState.data
      if (items.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Outlined.ShoppingCart,
            title = "Your cart is empty",
            subtitle = "Add medicines from one or more licensed Gujranwala pharmacies for a single Cash on Delivery checkout.",
            actionLabel = "Browse Medicines",
            onAction = onBrowseMedicines,
          )
        }
      } else {
        val grouped = items.groupBy { it.pharmacyId }
        val subtotal = items.sumOf { it.unitPricePkr * it.quantity }
        val pharmacyCount = grouped.size
        val deliveryFee = settings.baseDeliveryFeePkr + (pharmacyCount - 1) * settings.extraStopFeePkr
        val total = subtotal + deliveryFee
        val requiresRx = items.any { it.requiresPrescription }
        val selectedAddress = addresses.firstOrNull { it.id == selectedAddressId } ?: addresses.firstOrNull()

        LazyColumn(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          // Split order explainer banner
          item {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.LocalPharmacy,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "1 Main Order → $pharmacyCount Pharmacy Order(s) → 1 Delivery",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "Each pharmacy accepts & bills separately; one central rider picks up all stops.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
            }
          }

          // Grouped items per pharmacy
          grouped.forEach { (_, pharmItems) ->
            val first = pharmItems.first()
            val pharmSubtotal = pharmItems.sumOf { it.unitPricePkr * it.quantity }
            item(key = first.pharmacyId) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Outlined.LocalPharmacy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = first.pharmacyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Text(
                      text = formatPkr(pharmSubtotal),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  pharmItems.forEachIndexed { idx, cartItem ->
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Text(cartItem.productName, style = MaterialTheme.typography.titleSmall)
                            RxBadge(cartItem.requiresPrescription)
                          }
                          Text(
                            text = "${cartItem.strength} • ${cartItem.durationDays} days • ${formatPkr(cartItem.unitPricePkr)} each",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        IconButton(onClick = { onRemoveCartItem(cartItem.id) }) {
                          Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove item",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                      }
                      Spacer(modifier = Modifier.height(6.dp))
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                      ) {
                        QuantityStepper(
                          value = cartItem.quantity,
                          onDecrement = { onUpdateCartItem(cartItem.id, cartItem.quantity - 1, cartItem.durationDays) },
                          onIncrement = { onUpdateCartItem(cartItem.id, cartItem.quantity + 1, cartItem.durationDays) },
                        )
                        Text(
                          text = formatPkr(cartItem.unitPricePkr * cartItem.quantity),
                          style = MaterialTheme.typography.titleMedium,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Rx warning & attach selector
          if (requiresRx) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Outlined.VerifiedUser,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onTertiaryContainer,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Prescription Required for Verification",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "Your order will enter Pharmacist Verification before dispensing. No auto-approval is applied.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  if (prescriptions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      items(prescriptions, key = { it.id }) { rx ->
                        FilterChip(
                          selected = selectedRxId == rx.id,
                          onClick = { selectedRxId = rx.id },
                          label = { Text("${rx.patientName} (${rx.status})") },
                          modifier = Modifier.height(48.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Delivery address card
          item {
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
                  Text("Delivery Address", style = MaterialTheme.typography.titleMedium)
                  OutlinedButton(
                    onClick = { showAddAddressSheet = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Icon(Icons.Outlined.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add New")
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (addresses.isEmpty()) {
                  Text(
                    text = "Add a delivery address in Gujranwala to complete checkout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                  )
                } else {
                  addresses.forEach { addr ->
                    Surface(
                      onClick = { selectedAddressId = addr.id },
                      color = if (selectedAddress?.id == addr.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                      border = BorderStroke(
                        width = if (selectedAddress?.id == addr.id) 1.5.dp else 1.dp,
                        color = if (selectedAddress?.id == addr.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      ),
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    ) {
                      Column(modifier = Modifier.padding(12.dp)) {
                        Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.titleSmall)
                        Text(
                          "${addr.addressLine}, ${addr.area.ifBlank { "" }} ${addr.city} • ${addr.phone}",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Notes + Summary + Place COD Order
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = MaterialTheme.shapes.large,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                  value = customerNotes,
                  onValueChange = { customerNotes = it },
                  label = { Text("Delivery Instructions (Optional)") },
                  placeholder = { Text("Gate color, landmark, preferred call time") },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                SummaryRow("Medicines Subtotal", formatPkr(subtotal))
                Spacer(modifier = Modifier.height(6.dp))
                SummaryRow("Central Delivery ($pharmacyCount stop${if (pharmacyCount > 1) "s" else ""})", formatPkr(deliveryFee))
                Spacer(modifier = Modifier.height(6.dp))
                SummaryRow("Payment Method", "Cash on Delivery")
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Total Payable (COD)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(formatPkr(total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                  onClick = {
                    if (selectedAddress != null) {
                      onPlaceOrder(
                        items,
                        selectedAddress,
                        settings,
                        selectedRxId.takeIf { it.isNotBlank() },
                        customerNotes,
                      )
                    }
                  },
                  enabled = !isBusy && selectedAddress != null,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("place_cod_order_button"),
                ) {
                  Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(if (isBusy) "Creating Split Orders…" else "Place COD Order • ${formatPkr(total)}")
                }
              }
            }
          }

          item { Spacer(modifier = Modifier.height(18.dp)) }
        }
      }
    }
  }

  if (showAddAddressSheet) {
    AddAddressModal(
      defaultRecipient = customerName,
      onDismiss = { showAddAddressSheet = false },
      onSave = { label, recipient, phone, line, area, city ->
        onAddAddress(label, recipient, phone, line, area, city)
        showAddAddressSheet = false
      },
    )
  }
}

@Composable
private fun SummaryRow(label: String, value: String) {
  Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAddressModal(
  defaultRecipient: String,
  onDismiss: () -> Unit,
  onSave: (label: String, recipient: String, phone: String, line: String, area: String, city: String) -> Unit,
) {
  var label by remember { mutableStateOf("Home") }
  var recipient by remember { mutableStateOf(defaultRecipient) }
  var phone by remember { mutableStateOf("+92 300 ") }
  var addressLine by remember { mutableStateOf("") }
  var area by remember { mutableStateOf("Satellite Town") }
  var city by remember { mutableStateOf("Gujranwala") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text("Add Delivery Address", style = MaterialTheme.typography.headlineSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Home", "Office", "Parents").forEach { tag ->
          FilterChip(
            selected = label == tag,
            onClick = { label = tag },
            label = { Text(tag) },
            modifier = Modifier.height(48.dp),
          )
        }
      }
      OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = addressLine, onValueChange = { addressLine = it }, label = { Text("House / Street / Block *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City *") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Button(
        onClick = { onSave(label, recipient, phone, addressLine, area, city) },
        enabled = recipient.isNotBlank() && phone.length >= 5 && addressLine.length >= 3 && city.length >= 2,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
      ) {
        Text("Save Address")
      }
    }
  }
}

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
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeliveryJob
import com.example.data.MarketplaceOrder
import com.example.data.PharmacyOrder
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import com.example.ui.components.formatTimestamp

@Composable
fun OrdersScreen(
  ordersState: UiState<List<MarketplaceOrder>>,
  subOrdersState: UiState<List<PharmacyOrder>>,
  deliveriesState: UiState<List<DeliveryJob>>,
  onCancelOrder: (String) -> Unit,
  onBrowseMedicines: () -> Unit,
) {
  val subOrders = (subOrdersState as? UiState.Success)?.data.orEmpty()
  val deliveries = (deliveriesState as? UiState.Success)?.data.orEmpty()

  when (ordersState) {
    is UiState.Loading -> LoadingCard("Loading your orders…")
    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(ordersState.message) }
    is UiState.Success -> {
      val orders = ordersState.data
      if (orders.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Outlined.ReceiptLong,
            title = "No orders placed yet",
            subtitle = "Place a multi-pharmacy Cash on Delivery order to track pharmacy acceptance and central rider progress live.",
            actionLabel = "Explore Medicines",
            onAction = onBrowseMedicines,
          )
        }
      } else {
        LazyColumn(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(orders, key = { it.id }) { order ->
            val orderSubs = subOrders.filter { it.orderId == order.id }
            val delivery = deliveries.firstOrNull { it.orderId == order.id }

            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = MaterialTheme.shapes.large,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                      "${formatTimestamp(order.createdAt)} • ${order.pharmacyCount} pharmacy(ies)",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusPill(order.status)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "Deliver to: ${order.addressLine}, ${order.city}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "COD Total: ${formatPkr(order.totalPkr)} (${order.paymentStatus.uppercase()})",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.primary,
                )

                // Delivery job & customer OTP
                if (delivery != null) {
                  Spacer(modifier = Modifier.height(12.dp))
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.padding(12.dp),
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                          imageVector = Icons.Outlined.LocalShipping,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                          Text(
                            text = if (delivery.riderName.isNotBlank()) "Rider: ${delivery.riderName}" else "Central Delivery",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                          )
                          Text(
                            text = "Status: ${delivery.status.replace('_', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                          )
                        }
                      }
                      if (delivery.deliveryOtp.isNotBlank() && delivery.status != "delivered") {
                        Surface(
                          color = MaterialTheme.colorScheme.surface,
                          shape = RoundedCornerShape(10.dp),
                        ) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          ) {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                              text = "OTP ${delivery.deliveryOtp}",
                              style = MaterialTheme.typography.labelMedium,
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.primary,
                            )
                          }
                        }
                      }
                    }
                  }
                }

                // Individual pharmacy split orders
                if (orderSubs.isNotEmpty()) {
                  Spacer(modifier = Modifier.height(12.dp))
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  Spacer(modifier = Modifier.height(10.dp))
                  Text("Pharmacy Split Orders", style = MaterialTheme.typography.labelLarge)
                  Spacer(modifier = Modifier.height(6.dp))
                  orderSubs.forEach { sub ->
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant,
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    ) {
                      Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.SpaceBetween,
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.LocalPharmacy, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(sub.pharmacyName, style = MaterialTheme.typography.titleSmall)
                          }
                          StatusPill(sub.status)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(sub.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                          text = "Pharmacy subtotal: ${formatPkr(sub.subtotalPkr)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                }

                if (order.status in setOf("placed", "verification")) {
                  Spacer(modifier = Modifier.height(12.dp))
                  OutlinedButton(
                    onClick = { onCancelOrder(order.id) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("Cancel Order")
                  }
                }
              }
            }
          }
          item { Spacer(modifier = Modifier.height(18.dp)) }
        }
      }
    }
  }
}

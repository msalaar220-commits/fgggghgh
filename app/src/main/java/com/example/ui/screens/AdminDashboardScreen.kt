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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntry
import com.example.data.DeliveryJob
import com.example.data.MarketplaceOrder
import com.example.data.MarketplaceSettings
import com.example.data.Pharmacy
import com.example.data.PharmacyOrder
import com.example.data.UiState
import com.example.ui.components.AccessRestrictedCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import com.example.ui.components.formatTimestamp

@Composable
fun AdminDashboardScreen(
  isPlatformAdmin: Boolean,
  pharmaciesState: UiState<List<Pharmacy>>,
  ordersState: UiState<List<MarketplaceOrder>>,
  subOrdersState: UiState<List<PharmacyOrder>>,
  deliveriesState: UiState<List<DeliveryJob>>,
  settingsState: UiState<MarketplaceSettings>,
  auditLogsState: UiState<List<AuditLogEntry>>,
  isBusy: Boolean,
  onSeedPilot: () -> Unit,
  onUpdatePharmacy: (String, String, Double, Boolean, Boolean) -> Unit,
  onAssignRiderToSelf: (DeliveryJob) -> Unit,
  onUpdatePayoutStatus: (String, String) -> Unit,
  onSaveSettings: (String, Double, Double, Double, Boolean) -> Unit,
) {
  if (!isPlatformAdmin) {
    Box(Modifier.padding(20.dp)) {
      AccessRestrictedCard(
        title = "Platform Admin Access Required",
        body = "Only verified Pharmly platform administrators can approve pharmacies, manage commissions, assign riders, or access audit logs.",
      )
    }
    return
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  val pharmacies = (pharmaciesState as? UiState.Success)?.data.orEmpty()
  val orders = (ordersState as? UiState.Success)?.data.orEmpty()
  val subOrders = (subOrdersState as? UiState.Success)?.data.orEmpty()
  val deliveries = (deliveriesState as? UiState.Success)?.data.orEmpty()
  val settings = (settingsState as? UiState.Success)?.data ?: MarketplaceSettings()
  val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

  val gmv = orders.sumOf { it.totalPkr }
  val totalCommission = subOrders.sumOf { it.commissionPkr }

  Column(modifier = Modifier.fillMaxSize()) {
    // KPI Grid
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      MetricCard(title = "GMV", value = formatPkr(gmv), subtitle = "${orders.size} orders", modifier = Modifier.weight(1f))
      MetricCard(title = "Commission", value = formatPkr(totalCommission), subtitle = "Avg 10%", modifier = Modifier.weight(1f))
      MetricCard(title = "Pharmacies", value = pharmacies.count { it.status == "approved" }.toString(), subtitle = "${pharmacies.size} total", modifier = Modifier.weight(1f))
    }

    // Pilot Zone Seed action
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
      OutlinedButton(
        onClick = onSeedPilot,
        enabled = !isBusy,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_seed_pilot_button"),
      ) {
        Text(if (isBusy) "Syncing Gujranwala Pilot…" else "Initialize / Refresh Gujranwala Pilot Data")
      }
    }
    Spacer(modifier = Modifier.height(6.dp))

    PrimaryTabRow(selectedTabIndex = selectedTab) {
      Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pharmacies") })
      Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Dispatch") })
      Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Payouts") })
      Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Config") })
    }

    when (selectedTab) {
      0 -> LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (pharmacies.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.LocalPharmacy,
              title = "No pharmacies registered",
              subtitle = "Tap Initialize Gujranwala Pilot Data above to add 4 licensed pharmacies and live price listings.",
            )
          }
        }
        items(pharmacies, key = { it.id }) { p ->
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
                  Text(p.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${p.licenseNumber} • Exp: ${p.licenseExpiry.ifBlank { "-" }} • ${p.area.ifBlank { p.city }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    "QP: ${p.qualifiedPersonName.ifBlank { "Pending" }} • Comm: ${p.commissionPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                StatusPill(p.status)
              }
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (p.status != "approved") {
                  Button(
                    onClick = { onUpdatePharmacy(p.id, "approved", p.commissionPercent, true, true) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Approve")
                  }
                }
                if (p.status == "approved") {
                  OutlinedButton(
                    onClick = { onUpdatePharmacy(p.id, "suspended", p.commissionPercent, p.qualifiedPersonVerified, false) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Suspend")
                  }
                }
              }
            }
          }
        }
      }

      1 -> LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (deliveries.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.LocalShipping,
              title = "No central deliveries yet",
              subtitle = "Split customer orders automatically generate central pickup routes for dispatch here.",
            )
          }
        }
        items(deliveries, key = { it.id }) { d ->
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
                  Text(d.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("${d.pickupStopsCount} stop(s) → ${d.dropoffAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text("COD: ${formatPkr(d.codAmountPkr)} • Rider: ${d.riderName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                StatusPill(d.status)
              }
              if (d.status == "unassigned") {
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = { onAssignRiderToSelf(d) }, modifier = Modifier.fillMaxWidth()) {
                  Text("Dispatch to Active Rider (Me)")
                }
              }
            }
          }
        }
      }

      2 -> LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (subOrders.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.Payments,
              title = "No settlement records",
              subtitle = "Pharmacy gross totals, commission deductions, and net payouts appear as orders are placed.",
            )
          }
        }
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
                  Text("${sub.pharmacyName} • ${sub.orderNumber}", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Gross ${formatPkr(sub.subtotalPkr)} − Comm ${formatPkr(sub.commissionPkr)} (${sub.commissionPercent}%)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text("Net Payout: ${formatPkr(sub.pharmacyPayoutPkr)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                StatusPill(sub.payoutStatus)
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (sub.payoutStatus == "pending") {
                  Button(onClick = { onUpdatePayoutStatus(sub.id, "approved") }, modifier = Modifier.weight(1f)) {
                    Text("Approve")
                  }
                }
                if (sub.payoutStatus == "approved") {
                  Button(onClick = { onUpdatePayoutStatus(sub.id, "paid") }, modifier = Modifier.weight(1f)) {
                    Text("Mark Paid")
                  }
                }
                if (sub.payoutStatus != "held" && sub.payoutStatus != "paid") {
                  OutlinedButton(onClick = { onUpdatePayoutStatus(sub.id, "held") }, modifier = Modifier.weight(1f)) {
                    Text("Hold")
                  }
                }
              }
            }
          }
        }
      }

      3 -> {
        var zone by remember(settings.zoneName) { mutableStateOf(settings.zoneName) }
        var baseFee by remember(settings.baseDeliveryFeePkr) { mutableStateOf(settings.baseDeliveryFeePkr.toInt().toString()) }
        var extraFee by remember(settings.extraStopFeePkr) { mutableStateOf(settings.extraStopFeePkr.toInt().toString()) }
        var comm by remember(settings.defaultCommissionPercent) { mutableStateOf(settings.defaultCommissionPercent.toInt().toString()) }
        var codEnabled by remember(settings.codEnabled) { mutableStateOf(settings.codEnabled) }

        LazyColumn(
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = MaterialTheme.shapes.large,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Delivery Zone & Fee Config", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Zone Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = baseFee, onValueChange = { baseFee = it.filter(Char::isDigit) }, label = { Text("Base Fee (PKR)") }, singleLine = true, modifier = Modifier.weight(1f))
                  OutlinedTextField(value = extraFee, onValueChange = { extraFee = it.filter(Char::isDigit) }, label = { Text("Extra Stop Fee") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = comm, onValueChange = { comm = it.filter(Char::isDigit) }, label = { Text("Default Commission (%)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Cash on Delivery Enabled")
                  Switch(checked = codEnabled, onCheckedChange = { codEnabled = it })
                }
                Button(
                  onClick = {
                    onSaveSettings(
                      zone,
                      baseFee.toDoubleOrNull() ?: 150.0,
                      extraFee.toDoubleOrNull() ?: 50.0,
                      comm.toDoubleOrNull() ?: 10.0,
                      codEnabled,
                    )
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Save Marketplace Config")
                }
              }
            }
          }

          item {
            Row(verticalAlignment = Alignment.CenterVertically) {
              androidx.compose.material3.Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Immutable Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
            }
          }
          items(auditLogs, key = { it.id }) { log ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("${log.action} • ${formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(log.summary, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }
    }
  }
}

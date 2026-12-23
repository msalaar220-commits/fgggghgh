package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DeliveryJob
import com.example.data.DeliveryStop
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatPkr
import kotlinx.coroutines.flow.Flow

@Composable
fun RiderDeliveryScreen(
  deliveriesState: UiState<List<DeliveryJob>>,
  riderOnline: Boolean,
  isPlatformAdmin: Boolean,
  onToggleOnline: () -> Unit,
  observeStops: (String) -> Flow<List<DeliveryStop>>,
  onAssignToSelf: (DeliveryJob) -> Unit,
  onCompleteStop: (String, DeliveryStop) -> Unit,
  onCompleteDelivery: (DeliveryJob, String, Boolean, String) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    // Rider hero card + Online toggle
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Image(
            painter = painterResource(R.drawable.img_delivery_rider),
            contentDescription = "Central delivery fleet",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxWidth()
              .height(132.dp)
              .clip(RoundedCornerShape(14.dp)),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Pharmly Central Delivery",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = if (riderOnline) "Online • Ready for Gujranwala pickups" else "Offline • Paused",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
            Switch(checked = riderOnline, onCheckedChange = { onToggleOnline() })
          }
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            shape = RoundedCornerShape(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Privacy Shield: Prescriptions & clinical notes are never shown to riders.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }

    when (deliveriesState) {
      is UiState.Loading -> item { LoadingCard("Loading assigned deliveries…") }
      is UiState.Error -> item { ErrorCard(deliveriesState.message) }
      is UiState.Success -> {
        val jobs = deliveriesState.data
        if (jobs.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.LocalShipping,
              title = "No delivery jobs assigned",
              subtitle = "When dispatch assigns a central multi-pharmacy delivery route, pickup stops and COD drop-off appear here.",
            )
          }
        } else {
          items(jobs, key = { it.id }) { job ->
            RiderDeliveryJobCard(
              job = job,
              isPlatformAdmin = isPlatformAdmin,
              observeStops = observeStops,
              onAssignToSelf = { onAssignToSelf(job) },
              onCompleteStop = { stop -> onCompleteStop(job.id, stop) },
              onCompleteDelivery = { otp, cod, proof -> onCompleteDelivery(job, otp, cod, proof) },
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun RiderDeliveryJobCard(
  job: DeliveryJob,
  isPlatformAdmin: Boolean,
  observeStops: (String) -> Flow<List<DeliveryStop>>,
  onAssignToSelf: () -> Unit,
  onCompleteStop: (DeliveryStop) -> Unit,
  onCompleteDelivery: (String, Boolean, String) -> Unit,
) {
  val stops by observeStops(job.id).collectAsStateWithLifecycle(initialValue = emptyList())
  var otpInput by remember(job.id) { mutableStateOf("") }
  var codChecked by remember(job.id) { mutableStateOf(job.codCollected) }
  var proofNote by remember(job.id) { mutableStateOf(job.proofNote) }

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
          Text(job.orderNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          Text(
            "${job.pickupStopsCount} pickup stop(s) • COD ${formatPkr(job.codAmountPkr)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        StatusPill(job.status)
      }

      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Customer Drop-off: ${job.dropoffAddress} ${job.dropoffArea.ifBlank { "" }}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (job.customerPhone.isNotBlank()) {
        Text("Phone: ${job.customerPhone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }

      if (job.riderId.isBlank() && isPlatformAdmin) {
        Spacer(modifier = Modifier.height(10.dp))
        Button(onClick = onAssignToSelf, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Text("Accept / Assign Route to Me")
        }
      }

      if (stops.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))
        Text("Sequential Stops", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(6.dp))
        stops.forEach { stop ->
          val isPickup = stop.stopType == "pharmacy_pickup"
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 3.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(10.dp),
            ) {
              Icon(
                imageVector = if (isPickup) Icons.Outlined.LocalPharmacy else Icons.Outlined.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("${stop.sequenceNumber}. ${stop.title}", style = MaterialTheme.typography.titleSmall)
                Text(stop.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (stop.status == "completed") {
                Icon(Icons.Outlined.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
              } else if (job.riderId.isNotBlank()) {
                Button(
                  onClick = { onCompleteStop(stop) },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                  Text(if (isPickup) "Collected" else "Arrived", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }

      if (job.riderId.isNotBlank() && job.status != "delivered") {
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(10.dp))
        Text("Complete Delivery & COD Confirmation", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = otpInput,
          onValueChange = { otpInput = it.filter(Char::isDigit).take(6) },
          label = { Text("Customer Delivery OTP *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
          value = proofNote,
          onValueChange = { proofNote = it },
          label = { Text("Proof Note (e.g., Received by family)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = codChecked, onCheckedChange = { codChecked = it })
          Text("Cash Collected: ${formatPkr(job.codAmountPkr)}", style = MaterialTheme.typography.bodyMedium)
        }
        Button(
          onClick = { onCompleteDelivery(otpInput, codChecked, proofNote) },
          enabled = codChecked && otpInput.isNotBlank(),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Text("Mark Delivered")
        }
      }
    }
  }
}

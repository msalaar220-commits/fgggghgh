package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Pharmacy
import com.example.data.PrescriptionRecord
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp

@Composable
fun PrescriptionScreen(
  prescriptionsState: UiState<List<PrescriptionRecord>>,
  pharmaciesState: UiState<List<Pharmacy>>,
  customerName: String,
  isBusy: Boolean,
  onSubmitPrescription: (
    patientName: String,
    doctorName: String,
    notes: String,
    fileLabel: String,
    fileType: String,
    targetPharmacy: Pharmacy?,
  ) -> Unit,
) {
  val pharmacies = (pharmaciesState as? UiState.Success)?.data.orEmpty()
  var selectedPharmacyId by remember(pharmacies) { mutableStateOf(pharmacies.firstOrNull()?.id.orEmpty()) }
  var patientName by remember(customerName) { mutableStateOf(customerName) }
  var doctorName by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var pickedFileLabel by remember { mutableStateOf("") }

  // Zero-permission Android Photo Picker (Play Policy compliant)
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      pickedUri = uri
      pickedFileLabel = uri.lastPathSegment?.take(80) ?: "rx_image.jpg"
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    // Header card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(14.dp),
        ) {
          Image(
            painter = painterResource(R.drawable.img_prescription_banner),
            contentDescription = "Private prescription review",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(76.dp)
              .clip(RoundedCornerShape(14.dp)),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Private Pharmacist Verification",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "Prescriptions stay private between you and the qualified pharmacist. Never exposed to riders.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      }
    }

    // Upload form card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "Submit New Prescription",
            style = MaterialTheme.typography.titleLarge,
          )
          Spacer(modifier = Modifier.height(12.dp))

          // Photo Picker preview / trigger
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(14.dp),
            ) {
              if (pickedUri != null) {
                AsyncImage(
                  model = pickedUri,
                  contentDescription = "Selected prescription preview",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp)),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Attached: $pickedFileLabel",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.PhotoLibrary,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "Select prescription photo from device",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("pick_rx_photo_button"),
              ) {
                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (pickedUri == null) "Choose Photo" else "Change Photo")
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Local preview stored safely via Android Photo Picker (no cloud storage permissions required).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = patientName,
            onValueChange = { patientName = it },
            label = { Text("Patient Name *") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = doctorName,
            onValueChange = { doctorName = it },
            label = { Text("Prescribing Doctor (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Medicines / Duration Notes") },
            placeholder = { Text("e.g., Augmentin 625 twice daily for 7 days") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )

          if (pharmacies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Assign Reviewing Pharmacy",
              style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(pharmacies, key = { it.id }) { p ->
                FilterChip(
                  selected = selectedPharmacyId == p.id,
                  onClick = { selectedPharmacyId = p.id },
                  label = { Text(p.name) },
                  modifier = Modifier.height(48.dp),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              val target = pharmacies.firstOrNull { it.id == selectedPharmacyId } ?: pharmacies.firstOrNull()
              onSubmitPrescription(
                patientName.trim(),
                doctorName.trim(),
                notes.trim(),
                pickedFileLabel.ifBlank { "rx_submission_note" },
                if (pickedUri != null) "image" else "note",
                target,
              )
              doctorName = ""
              notes = ""
              pickedUri = null
              pickedFileLabel = ""
            },
            enabled = !isBusy && patientName.trim().isNotEmpty(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("submit_rx_button"),
          ) {
            Text(if (isBusy) "Submitting…" else "Submit for Pharmacist Review")
          }
        }
      }
    }

    // Submission history
    item { SectionHeader(title = "My Prescriptions") }

    when (prescriptionsState) {
      is UiState.Loading -> item { LoadingCard("Loading prescriptions…") }
      is UiState.Error -> item { ErrorCard(prescriptionsState.message) }
      is UiState.Success -> {
        val list = prescriptionsState.data
        if (list.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.Description,
              title = "No prescriptions submitted",
              subtitle = "Upload a prescription above so a licensed pharmacist can verify dosage and approve Rx dispensing.",
            )
          }
        } else {
          items(list, key = { it.id }) { rx ->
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
                  Text(
                    text = rx.patientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  StatusPill(rx.status)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = buildString {
                    if (rx.doctorName.isNotBlank()) append("Dr. ${rx.doctorName} • ")
                    append(formatTimestamp(rx.createdAt))
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (rx.assignedPharmacyName.isNotBlank()) {
                  Text(
                    text = "Assigned to: ${rx.assignedPharmacyName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
                if (rx.notes.isNotBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(text = rx.notes, style = MaterialTheme.typography.bodyMedium)
                }
                if (rx.verifiedDosageSummary.isNotBlank() || rx.reviewNotes.isNotBlank()) {
                  Spacer(modifier = Modifier.height(10.dp))
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                          imageVector = Icons.Outlined.VerifiedUser,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                          text = "Pharmacist Review ${if (rx.reviewedByRegNo.isNotBlank()) "(${rx.reviewedByRegNo})" else ""}",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                      if (rx.verifiedDosageSummary.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                          text = "Dosage: ${rx.verifiedDosageSummary} • Qty: ${rx.approvedQuantity} • ${rx.durationDays} days",
                          style = MaterialTheme.typography.bodySmall,
                          fontWeight = FontWeight.SemiBold,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                      }
                      if (rx.reviewNotes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                          text = rx.reviewNotes,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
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

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

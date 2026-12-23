package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomerAddress
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkspaceRole

@Composable
fun ProfileScreen(
  profileState: UiState<UserProfile?>,
  addressesState: UiState<List<CustomerAddress>>,
  userEmail: String?,
  isPlatformAdmin: Boolean,
  activeWorkspace: WorkspaceRole,
  onSwitchWorkspace: (WorkspaceRole) -> Unit,
  onSaveProfile: (String, String, String) -> Unit,
  onAddAddress: (String, String, String, String, String, String) -> Unit,
  onDeleteAddress: (String) -> Unit,
  onRegisterPharmacy: (
    name: String,
    licenseNumber: String,
    licenseExpiry: String,
    qpName: String,
    qpRegNo: String,
    phone: String,
    address: String,
    area: String,
    city: String,
    hours: String,
  ) -> Unit,
  onSignOut: () -> Unit,
) {
  val profile = (profileState as? UiState.Success)?.data
  val addresses = (addressesState as? UiState.Success)?.data.orEmpty()

  var fullName by remember(profile?.fullName) { mutableStateOf(profile?.fullName.orEmpty()) }
  var phone by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
  var language by remember(profile?.preferredLanguage) { mutableStateOf(profile?.preferredLanguage ?: "en") }
  var showAddAddress by remember { mutableStateOf(false) }
  var showRegisterPharmacy by remember { mutableStateOf(false) }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    // Identity header
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(16.dp),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(54.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(12.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = profile?.fullName.takeUnless { it.isNullOrBlank() } ?: "Pharmly Member",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = userEmail.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (isPlatformAdmin) "Platform Admin (Verified)" else "Customer Account",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    // Role Workspace Switcher
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("Switch Pharmly Workspace", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Access customer shopping, pharmacy portal, central rider deliveries, or admin operations.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            WorkspaceButton(
              icon = Icons.Outlined.ShoppingBag,
              label = "Customer",
              selected = activeWorkspace == WorkspaceRole.CUSTOMER,
              onClick = { onSwitchWorkspace(WorkspaceRole.CUSTOMER) },
              modifier = Modifier.weight(1f),
            )
            WorkspaceButton(
              icon = Icons.Outlined.LocalPharmacy,
              label = "Pharmacy",
              selected = activeWorkspace == WorkspaceRole.PHARMACY,
              onClick = { onSwitchWorkspace(WorkspaceRole.PHARMACY) },
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            WorkspaceButton(
              icon = Icons.Outlined.LocalShipping,
              label = "Rider",
              selected = activeWorkspace == WorkspaceRole.RIDER,
              onClick = { onSwitchWorkspace(WorkspaceRole.RIDER) },
              modifier = Modifier.weight(1f),
            )
            WorkspaceButton(
              icon = Icons.Outlined.AdminPanelSettings,
              label = "Admin",
              selected = activeWorkspace == WorkspaceRole.ADMIN,
              onClick = { onSwitchWorkspace(WorkspaceRole.ADMIN) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Account profile form
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Profile Details", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") }, modifier = Modifier.height(48.dp))
            FilterChip(selected = language == "ur", onClick = { language = "ur" }, label = { Text("اردو (Urdu)") }, modifier = Modifier.height(48.dp))
          }
          Button(
            onClick = { onSaveProfile(fullName, phone, language) },
            enabled = fullName.isNotBlank(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Save Profile")
          }
        }
      }
    }

    // Addresses
    item {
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
            Text("Saved Addresses (${addresses.size})", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { showAddAddress = true }, shape = RoundedCornerShape(10.dp)) {
              Icon(Icons.Outlined.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Add")
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          if (addresses.isEmpty()) {
            Text("No saved delivery addresses yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            addresses.forEach { addr ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 6.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${addr.label} • ${addr.recipientName}", style = MaterialTheme.typography.titleSmall)
                  Text("${addr.addressLine}, ${addr.city} • ${addr.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onDeleteAddress(addr.id) }) {
                  Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete address", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }

    // Pharmacy onboarding card
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text("Own a Licensed Pharmacy?", style = MaterialTheme.typography.titleMedium)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Submit your Drug Sale Licence details for Punjab compliance verification and start receiving marketplace orders.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = { showRegisterPharmacy = true },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Outlined.LocalPharmacy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Register a Pharmacy")
          }
        }
      }
    }

    // Sign out
    item {
      OutlinedButton(
        onClick = onSignOut,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Sign out")
      }
    }

    item { Spacer(modifier = Modifier.height(18.dp)) }
  }

  if (showAddAddress) {
    AddAddressModal(
      defaultRecipient = fullName,
      onDismiss = { showAddAddress = false },
      onSave = { l, r, p, line, area, city ->
        onAddAddress(l, r, p, line, area, city)
        showAddAddress = false
      },
    )
  }

  if (showRegisterPharmacy) {
    RegisterPharmacyModal(
      onDismiss = { showRegisterPharmacy = false },
      onSubmit = { name, lic, exp, qpName, qpReg, ph, addr, area, city, hours ->
        onRegisterPharmacy(name, lic, exp, qpName, qpReg, ph, addr, area, city, hours)
        showRegisterPharmacy = false
      },
    )
  }
}

@Composable
private fun WorkspaceButton(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(12.dp),
    modifier = modifier
      .height(50.dp)
      .testTag("workspace_${label.lowercase()}"),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterPharmacyModal(
  onDismiss: () -> Unit,
  onSubmit: (
    name: String,
    licenseNumber: String,
    licenseExpiry: String,
    qpName: String,
    qpRegNo: String,
    phone: String,
    address: String,
    area: String,
    city: String,
    hours: String,
  ) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var license by remember { mutableStateOf("DSL-GRW-") }
  var expiry by remember { mutableStateOf("2028-12-31") }
  var qpName by remember { mutableStateOf("") }
  var qpReg by remember { mutableStateOf("PPC-A-") }
  var phone by remember { mutableStateOf("+92 300 ") }
  var address by remember { mutableStateOf("") }
  var area by remember { mutableStateOf("Model Town") }
  var city by remember { mutableStateOf("Gujranwala") }
  var hours by remember { mutableStateOf("09:00 - 22:00") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    LazyColumn(
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      item { Text("Register Licensed Pharmacy", style = MaterialTheme.typography.headlineSmall) }
      item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pharmacy Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = license, onValueChange = { license = it }, label = { Text("Drug Sale Licence *") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date") }, singleLine = true, modifier = Modifier.weight(1f))
        }
      }
      item { OutlinedTextField(value = qpName, onValueChange = { qpName = it }, label = { Text("Qualified Person / Pharmacist") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item { OutlinedTextField(value = qpReg, onValueChange = { qpReg = it }, label = { Text("Registration No.") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item { OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City *") }, singleLine = true, modifier = Modifier.weight(1f))
        }
      }
      item { OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Opening Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
      item {
        Button(
          onClick = { onSubmit(name, license, expiry, qpName, qpReg, phone, address, area, city, hours) },
          enabled = name.length >= 2 && license.length >= 2 && phone.length >= 5 && address.length >= 3,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text("Submit for Verification")
        }
      }
      item { Spacer(modifier = Modifier.height(20.dp)) }
    }
  }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MedicineProduct
import com.example.data.Pharmacy
import com.example.data.PharmacyListing
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.RxBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrustLineChip
import com.example.ui.components.formatPkr
import com.example.ui.theme.EmeraldDark

private val homeCategories = listOf(
  "All",
  "Pain & Fever",
  "Antibiotics",
  "Diabetes & Heart",
  "Digestive",
  "Vitamins",
)

@Composable
fun CustomerHomeScreen(
  pharmaciesState: UiState<List<Pharmacy>>,
  productsState: UiState<List<MedicineProduct>>,
  listingsState: UiState<List<PharmacyListing>>,
  isAdmin: Boolean,
  onOpenSearch: (String) -> Unit,
  onOpenRxUpload: () -> Unit,
  onOpenMedicineCompare: (MedicineProduct) -> Unit,
  onOpenAdminSeed: () -> Unit,
  onSeedPilot: () -> Unit,
) {
  val pharmacies = (pharmaciesState as? UiState.Success)?.data.orEmpty()
  val products = (productsState as? UiState.Success)?.data.orEmpty()
  val listings = (listingsState as? UiState.Success)?.data.orEmpty()

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    // Location + trust badges
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(999.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Gujranwala Pilot Zone",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        TrustLineChip(icon = Icons.Outlined.LocalShipping, label = "COD Ready")
      }
    }

    // Search trigger pill
    item {
      Surface(
        onClick = { onOpenSearch("All") },
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("home_search_bar"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 16.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = "Search medicines",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Search medicine, generic, strength or brand…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Hero editorial banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .clip(RoundedCornerShape(22.dp))
          .clickable { onOpenSearch("All") },
      ) {
        Image(
          painter = painterResource(R.drawable.img_hero_marketplace),
          contentDescription = "Compare medicines across licensed pharmacies",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  EmeraldDark.copy(alpha = 0.92f),
                  EmeraldDark.copy(alpha = 0.55f),
                  Color.Transparent,
                )
              )
            ),
        )
        Column(
          verticalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.18f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "ONE CART • MULTI-PHARMACY",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "Compare Prices &\nSave on Medicines",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Central rider collects from every pharmacy\nin a single Cash on Delivery drop.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD9F7E7),
          )
        }
      }
    }

    // Categories rail
    item {
      Column {
        SectionHeader(title = "Categories", actionText = "View All", onAction = { onOpenSearch("All") })
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(homeCategories) { category ->
            FilterChip(
              selected = false,
              onClick = { onOpenSearch(category) },
              label = { Text(category) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.Medication,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.height(48.dp),
            )
          }
        }
      }
    }

    // Prescription Upload Promo Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenRxUpload() }
          .testTag("home_upload_rx_card"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(14.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Pharmacist Verified",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Upload Your Prescription",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Licensed pharmacists verify dosage, duration & quantity privately.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = onOpenRxUpload,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Upload Rx")
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Image(
            painter = painterResource(R.drawable.img_prescription_banner),
            contentDescription = "Prescription upload illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(108.dp)
              .clip(RoundedCornerShape(16.dp)),
          )
        }
      }
    }

    // Empty marketplace helper for Admin on first launch
    if (pharmaciesState is UiState.Success && pharmacies.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.LocalPharmacy,
          title = if (isAdmin) "Pilot Marketplace Not Initialized Yet" else "Pharmacies Onboarding Soon",
          subtitle = if (isAdmin) {
            "Seed the 4 licensed Gujranwala pharmacies, 10 medicines, and 22 live multi-pharmacy price listings directly into Cloud Firestore."
          } else {
            "Approved licensed pharmacies in Gujranwala will appear here once verified by Pharmly Admin."
          },
          actionLabel = if (isAdmin) "Initialize Gujranwala Pilot Data" else "Open Admin Portal",
          onAction = { if (isAdmin) onSeedPilot() else onOpenAdminSeed() },
        )
      }
    }

    // Nearby Licensed Pharmacies
    item {
      SectionHeader(title = "Licensed Pharmacies (${pharmacies.size})")
    }

    when (pharmaciesState) {
      is UiState.Loading -> item { LoadingCard("Loading licensed pharmacies…") }
      is UiState.Error -> item { ErrorCard(pharmaciesState.message) }
      is UiState.Success -> if (pharmacies.isNotEmpty()) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(pharmacies, key = { it.id }) { pharmacy ->
              PharmacyCard(
                pharmacy = pharmacy,
                listingCount = listings.count { it.pharmacyId == pharmacy.id },
                onClick = { onOpenSearch("All") },
              )
            }
          }
        }
      }
    }

    // Popular medicines with lowest pharmacy price
    item {
      SectionHeader(
        title = "Popular Medicines",
        actionText = "Compare All",
        onAction = { onOpenSearch("All") },
      )
    }

    when (productsState) {
      is UiState.Loading -> item { LoadingCard("Loading medicine catalogue…") }
      is UiState.Error -> item { ErrorCard(productsState.message) }
      is UiState.Success -> {
        items(products.take(6), key = { it.id }) { product ->
          val productListings = listings.filter { it.productId == product.id }
          val minPrice = productListings.minOfOrNull { it.pricePkr }
          val pharmacyCount = productListings.map { it.pharmacyId }.distinct().size

          Card(
            onClick = { onOpenMedicineCompare(product) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(14.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Outlined.Medication,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  RxBadge(requiresPrescription = product.requiresPrescription)
                }
                Text(
                  text = "${product.genericName} • ${product.strength} • ${product.dosageForm}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (minPrice != null) {
                    "From ${formatPkr(minPrice)} across $pharmacyCount pharmacy(ies)"
                  } else {
                    "Awaiting pharmacy stock"
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Compare pharmacies",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(16.dp)) }
  }
}

@Composable
private fun PharmacyCard(
  pharmacy: Pharmacy,
  listingCount: Int,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.width(236.dp),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(98.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.img_pharmacy_store),
          contentDescription = pharmacy.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Surface(
          color = Color.White.copy(alpha = 0.94f),
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Star,
              contentDescription = null,
              tint = Color(0xFFD98A00),
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = String.format("%.1f", pharmacy.rating),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
      Column(modifier = Modifier.padding(12.dp)) {
        Text(
          text = pharmacy.name,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${pharmacy.area.ifBlank { pharmacy.city }} • ${pharmacy.licenseNumber}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "$listingCount medicines",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = if (pharmacy.qualifiedPersonVerified) "QP Verified" else "Licensed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }
  }
}

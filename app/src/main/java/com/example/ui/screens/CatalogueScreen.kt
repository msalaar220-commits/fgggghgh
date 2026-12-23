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
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MedicineProduct
import com.example.data.PharmacyListing
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.RxBadge
import com.example.ui.components.formatPkr

private val catalogueCategories = listOf(
  "All",
  "Rx Only",
  "OTC Only",
  "Pain & Fever",
  "Antibiotics",
  "Diabetes & Heart",
  "Digestive",
  "Vitamins",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogueScreen(
  productsState: UiState<List<MedicineProduct>>,
  listingsState: UiState<List<PharmacyListing>>,
  searchQuery: String,
  selectedCategory: String,
  selectedProductForCompare: MedicineProduct?,
  onSearchChange: (String) -> Unit,
  onCategoryChange: (String) -> Unit,
  onSelectProduct: (MedicineProduct?) -> Unit,
  onAddToCart: (PharmacyListing, Long) -> Unit,
) {
  val products = (productsState as? UiState.Success)?.data.orEmpty()
  val listings = (listingsState as? UiState.Success)?.data.orEmpty()

  val filtered = remember(products, searchQuery, selectedCategory) {
    products.filter { p ->
      val matchQuery = searchQuery.isBlank() ||
        p.name.contains(searchQuery, ignoreCase = true) ||
        p.genericName.contains(searchQuery, ignoreCase = true) ||
        p.brandName.contains(searchQuery, ignoreCase = true) ||
        p.strength.contains(searchQuery, ignoreCase = true)
      val matchCategory = when (selectedCategory) {
        "All" -> true
        "Rx Only" -> p.requiresPrescription
        "OTC Only" -> !p.requiresPrescription
        else -> p.category.equals(selectedCategory, ignoreCase = true)
      }
      matchQuery && matchCategory
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search name, generic, brand or strength") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchChange("") }) {
              Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("catalogue_search_input"),
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(catalogueCategories) { cat ->
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { onCategoryChange(cat) },
            label = { Text(cat) },
            modifier = Modifier.height(48.dp),
          )
        }
      }
    }

    when (productsState) {
      is UiState.Loading -> LoadingCard("Loading medicine catalogue…")
      is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorCard(productsState.message) }
      is UiState.Success -> {
        if (filtered.isEmpty()) {
          Box(Modifier.padding(16.dp)) {
            EmptyStateCard(
              icon = Icons.Outlined.Medication,
              title = "No matching medicines",
              subtitle = "Try another generic name, strength, or clear your active filter.",
              actionLabel = "Reset Filters",
              onAction = {
                onSearchChange("")
                onCategoryChange("All")
              },
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(filtered, key = { it.id }) { product ->
              val matches = listings.filter { it.productId == product.id && it.stockQuantity > 0 }
              val lowest = matches.minByOrNull { it.pricePkr }
              val highest = matches.maxByOrNull { it.pricePkr }

              Card(
                onClick = { onSelectProduct(product) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("medicine_card_${product.id}"),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = product.name,
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    RxBadge(requiresPrescription = product.requiresPrescription)
                  }
                  Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = "${product.genericName} • ${product.brandName.ifBlank { product.category }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "${product.strength} • ${product.dosageForm} • ${product.packSize}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(modifier = Modifier.height(10.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column {
                      if (lowest != null) {
                        Text(
                          text = if (highest != null && highest.pricePkr > lowest.pricePkr) {
                            "${formatPkr(lowest.pricePkr)} – ${formatPkr(highest.pricePkr)}"
                          } else {
                            formatPkr(lowest.pricePkr)
                          },
                          style = MaterialTheme.typography.titleMedium,
                          color = MaterialTheme.colorScheme.primary,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = "${matches.size} licensed pharmacy(ies) in stock",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      } else {
                        Text(
                          text = "Out of stock",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                    Button(
                      onClick = { onSelectProduct(product) },
                      enabled = matches.isNotEmpty(),
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Text("Compare")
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

  if (selectedProductForCompare != null) {
    val productListings = listings
      .filter { it.productId == selectedProductForCompare.id && it.stockQuantity > 0 }
      .sortedBy { it.pricePkr }
    var durationDays by remember(selectedProductForCompare.id) { mutableLongStateOf(7L) }

    ModalBottomSheet(onDismissRequest = { onSelectProduct(null) }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = selectedProductForCompare.name,
              style = MaterialTheme.typography.headlineSmall,
            )
            Text(
              text = "${selectedProductForCompare.genericName} • ${selectedProductForCompare.strength} • ${selectedProductForCompare.dosageForm}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          RxBadge(requiresPrescription = selectedProductForCompare.requiresPrescription)
        }

        if (selectedProductForCompare.requiresPrescription) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Subject to qualified pharmacist verification before dispensing. Custom duration requires approval.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Medicine Duration",
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(5L, 7L, 14L, 30L).forEach { days ->
            FilterChip(
              selected = durationDays == days,
              onClick = { durationDays = days },
              label = { Text("$days days") },
              modifier = Modifier.height(48.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Compare Licensed Pharmacies",
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (productListings.isEmpty()) {
          Text(
            text = "No licensed pharmacies currently have stock.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            productListings.forEachIndexed { idx, listing ->
              Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                  width = if (idx == 0) 1.5.dp else 1.dp,
                  color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = listing.pharmacyName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (idx == 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                          color = MaterialTheme.colorScheme.primaryContainer,
                          shape = RoundedCornerShape(6.dp),
                        ) {
                          Text(
                            text = "Best",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                    Text(
                      text = "${listing.pharmacyArea.ifBlank { "Gujranwala" }} • Stock: ${listing.stockQuantity} • Exp: ${listing.expiryDate.ifBlank { "Verified" }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text = formatPkr(listing.pricePkr),
                      style = MaterialTheme.typography.titleMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                    Button(
                      onClick = {
                        onAddToCart(listing, durationDays)
                        onSelectProduct(null)
                      },
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                      modifier = Modifier.testTag("add_to_cart_${listing.id}"),
                    ) {
                      Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Add", style = MaterialTheme.typography.labelMedium)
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

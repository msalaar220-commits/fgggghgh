package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.MedicineProduct
import com.example.data.PharmlyRepository
import com.example.data.UiState
import com.example.data.WorkspaceRole
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.CatalogueScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PharmacyPortalScreen
import com.example.ui.screens.PrescriptionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RiderDeliveryScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class CustomerNavItem(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

private val customerNavItems = listOf(
  CustomerNavItem("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
  CustomerNavItem("Medicines", Icons.Filled.Medication, Icons.Outlined.Medication, "nav_medicines"),
  CustomerNavItem("Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_cart"),
  CustomerNavItem("Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_orders"),
  CustomerNavItem("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile"),
)

@Composable
fun PharmlyApp() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    key(user.uid) {
      val vm: PharmlyViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
            val dbId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            PharmlyViewModel(
              repository = PharmlyRepository(db),
              currentUserId = user.uid,
              currentUserEmail = user.email,
              displayName = user.displayName,
              isEmailVerified = user.isEmailVerified,
            )
          }
        },
      )
      PharmlyAuthenticatedShell(
        viewModel = vm,
        onSignOut = {
          signOutUser(credentialManager, scope) {
            currentUser = null
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PharmlyAuthenticatedShell(
  viewModel: PharmlyViewModel,
  onSignOut: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  val activeWorkspace by viewModel.activeWorkspace.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val riderOnline by viewModel.riderOnline.collectAsStateWithLifecycle()

  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val addresses by viewModel.addresses.collectAsStateWithLifecycle()
  val approvedPharmacies by viewModel.approvedPharmacies.collectAsStateWithLifecycle()
  val products by viewModel.products.collectAsStateWithLifecycle()
  val availableListings by viewModel.availableListings.collectAsStateWithLifecycle()
  val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
  val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
  val customerSubOrders by viewModel.customerSubOrders.collectAsStateWithLifecycle()
  val customerPrescriptions by viewModel.customerPrescriptions.collectAsStateWithLifecycle()
  val customerDeliveries by viewModel.customerDeliveries.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()

  val portalPharmacies by viewModel.portalPharmacies.collectAsStateWithLifecycle()
  val portalListings by viewModel.portalListings.collectAsStateWithLifecycle()
  val portalSubOrders by viewModel.portalSubOrders.collectAsStateWithLifecycle()
  val portalPrescriptions by viewModel.portalPrescriptions.collectAsStateWithLifecycle()
  val portalDeliveries by viewModel.portalDeliveries.collectAsStateWithLifecycle()
  val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
  val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()

  var selectedCustomerTab by remember { mutableIntStateOf(0) }
  var showRxScreen by remember { mutableStateOf(false) }
  var selectedProductForCompare by remember { mutableStateOf<MedicineProduct?>(null) }

  val cartCount = (cartItems as? UiState.Success)?.data?.sumOf { it.quantity }?.toInt() ?: 0
  val resolvedCustomerName = (userProfile as? UiState.Success)?.data?.fullName.orEmpty()

  LaunchedEffect(viewModel) {
    viewModel.messages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  // Handle system back button for secondary custom states
  BackHandler(enabled = showRxScreen || activeWorkspace != WorkspaceRole.CUSTOMER || selectedCustomerTab != 0) {
    when {
      showRxScreen -> showRxScreen = false
      activeWorkspace != WorkspaceRole.CUSTOMER -> viewModel.switchWorkspace(WorkspaceRole.CUSTOMER)
      selectedCustomerTab != 0 -> selectedCustomerTab = 0
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = when {
                  showRxScreen -> "Upload Prescription"
                  activeWorkspace == WorkspaceRole.PHARMACY -> "Pharmacy Portal"
                  activeWorkspace == WorkspaceRole.RIDER -> "Delivery Rider"
                  activeWorkspace == WorkspaceRole.ADMIN -> "Admin Console"
                  else -> when (selectedCustomerTab) {
                    1 -> "Medicine Catalogue"
                    2 -> "Cart & Checkout"
                    3 -> "My Orders"
                    4 -> "Profile & Roles"
                    else -> "Pharmly"
                  }
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          },
          actions = {
            if (activeWorkspace != WorkspaceRole.CUSTOMER || showRxScreen) {
              Surface(
                onClick = {
                  showRxScreen = false
                  viewModel.switchWorkspace(WorkspaceRole.CUSTOMER)
                },
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.padding(end = 12.dp),
              ) {
                Text(
                  text = "Customer View",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
              }
            } else {
              Surface(
                onClick = { selectedCustomerTab = 4 },
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.padding(end = 12.dp),
              ) {
                Text(
                  text = if (viewModel.isPlatformAdmin) "Admin" else "Switch Role",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
              }
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
        )
      },
      bottomBar = {
        if (!useNavRail && activeWorkspace == WorkspaceRole.CUSTOMER && !showRxScreen) {
          NavigationBar(
            windowInsets = WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            customerNavItems.forEachIndexed { idx, item ->
              NavigationBarItem(
                selected = selectedCustomerTab == idx,
                onClick = { selectedCustomerTab = idx },
                icon = {
                  if (idx == 2 && cartCount > 0) {
                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                      Icon(if (selectedCustomerTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                    }
                  } else {
                    Icon(if (selectedCustomerTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                  }
                },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail && activeWorkspace == WorkspaceRole.CUSTOMER && !showRxScreen) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            customerNavItems.forEachIndexed { idx, item ->
              NavigationRailItem(
                selected = selectedCustomerTab == idx,
                onClick = { selectedCustomerTab = idx },
                icon = {
                  if (idx == 2 && cartCount > 0) {
                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                      Icon(if (selectedCustomerTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                    }
                  } else {
                    Icon(if (selectedCustomerTab == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                  }
                },
                label = { Text(item.label) },
              )
            }
          }
          Spacer(modifier = Modifier.width(4.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
          when {
            showRxScreen -> PrescriptionScreen(
              prescriptionsState = customerPrescriptions,
              pharmaciesState = approvedPharmacies,
              customerName = resolvedCustomerName,
              isBusy = isBusy,
              onSubmitPrescription = { pat, doc, notes, fileLabel, fileType, pharm ->
                viewModel.submitPrescription(resolvedCustomerName, pat, doc, notes, fileLabel, fileType, pharm)
              },
            )

            activeWorkspace == WorkspaceRole.PHARMACY -> PharmacyPortalScreen(
              pharmaciesState = portalPharmacies,
              subOrdersState = portalSubOrders,
              prescriptionsState = portalPrescriptions,
              listingsState = portalListings,
              productsState = products,
              onUpdateSubOrderStatus = viewModel::updateSubOrderStatus,
              onReviewPrescription = viewModel::reviewPrescription,
              onSaveListing = viewModel::saveListing,
            )

            activeWorkspace == WorkspaceRole.RIDER -> RiderDeliveryScreen(
              deliveriesState = portalDeliveries,
              riderOnline = riderOnline,
              isPlatformAdmin = viewModel.isPlatformAdmin,
              onToggleOnline = viewModel::toggleRiderOnline,
              observeStops = viewModel::observeStopsForDelivery,
              onAssignToSelf = viewModel::assignRiderToSelf,
              onCompleteStop = viewModel::completeStop,
              onCompleteDelivery = viewModel::completeDeliveryWithOtp,
            )

            activeWorkspace == WorkspaceRole.ADMIN -> AdminDashboardScreen(
              isPlatformAdmin = viewModel.isPlatformAdmin,
              pharmaciesState = portalPharmacies,
              ordersState = adminOrders,
              subOrdersState = portalSubOrders,
              deliveriesState = portalDeliveries,
              settingsState = settings,
              auditLogsState = auditLogs,
              isBusy = isBusy,
              onSeedPilot = viewModel::seedPilotMarketplace,
              onUpdatePharmacy = viewModel::updatePharmacyAdmin,
              onAssignRiderToSelf = viewModel::assignRiderToSelf,
              onUpdatePayoutStatus = viewModel::updateSubOrderPayoutStatus,
              onSaveSettings = viewModel::saveSettings,
            )

            else -> when (selectedCustomerTab) {
              0 -> CustomerHomeScreen(
                pharmaciesState = approvedPharmacies,
                productsState = products,
                listingsState = availableListings,
                isAdmin = viewModel.isPlatformAdmin,
                onOpenSearch = { category ->
                  viewModel.setCategory(category)
                  selectedCustomerTab = 1
                },
                onOpenRxUpload = { showRxScreen = true },
                onOpenMedicineCompare = { prod ->
                  selectedProductForCompare = prod
                  selectedCustomerTab = 1
                },
                onOpenAdminSeed = { viewModel.switchWorkspace(WorkspaceRole.ADMIN) },
                onSeedPilot = viewModel::seedPilotMarketplace,
              )

              1 -> CatalogueScreen(
                productsState = products,
                listingsState = availableListings,
                searchQuery = searchQuery,
                selectedCategory = selectedCategory,
                selectedProductForCompare = selectedProductForCompare,
                onSearchChange = viewModel::setSearchQuery,
                onCategoryChange = viewModel::setCategory,
                onSelectProduct = { selectedProductForCompare = it },
                onAddToCart = { listing, days -> viewModel.addToCart(listing, days) },
              )

              2 -> CartAndCheckoutScreen(
                cartState = cartItems,
                addressesState = addresses,
                prescriptionsState = customerPrescriptions,
                settingsState = settings,
                customerName = resolvedCustomerName,
                isBusy = isBusy,
                onBrowseMedicines = { selectedCustomerTab = 1 },
                onUpdateCartItem = viewModel::updateCartItem,
                onRemoveCartItem = viewModel::removeCartItem,
                onAddAddress = { l, r, p, line, area, city ->
                  viewModel.saveAddress(l, r, p, line, area, city, true)
                },
                onPlaceOrder = { items, addr, cfg, rxId, notes ->
                  viewModel.placeSplitOrder(
                    cartItems = items,
                    address = addr,
                    settings = cfg,
                    customerName = resolvedCustomerName.ifBlank { addr.recipientName },
                    prescriptionId = rxId,
                    notes = notes,
                    onPlaced = { selectedCustomerTab = 3 },
                  )
                },
              )

              3 -> OrdersScreen(
                ordersState = customerOrders,
                subOrdersState = customerSubOrders,
                deliveriesState = customerDeliveries,
                onCancelOrder = viewModel::cancelOrder,
                onBrowseMedicines = { selectedCustomerTab = 1 },
              )

              else -> ProfileScreen(
                profileState = userProfile,
                addressesState = addresses,
                userEmail = viewModel.currentUserEmail,
                isPlatformAdmin = viewModel.isPlatformAdmin,
                activeWorkspace = activeWorkspace,
                onSwitchWorkspace = { role ->
                  showRxScreen = false
                  viewModel.switchWorkspace(role)
                },
                onSaveProfile = viewModel::updateProfile,
                onAddAddress = { l, r, p, line, area, city ->
                  viewModel.saveAddress(l, r, p, line, area, city, false)
                },
                onDeleteAddress = viewModel::deleteAddress,
                onRegisterPharmacy = viewModel::registerPharmacy,
                onSignOut = onSignOut,
              )
            }
          }
        }
      }
    }
  }
}

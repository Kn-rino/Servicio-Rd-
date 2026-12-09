package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.MarketplaceRepository
import com.example.model.ServiceListing
import com.example.model.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PublishServiceScreen
import com.example.ui.screens.SavedAndProfileScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.theme.ServicioRdTheme
import com.example.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_EXPLORE = "explore"
const val ROUTE_PUBLISH = "publish"
const val ROUTE_SAVED = "saved"
const val ROUTE_DETAIL = "detail/{serviceId}"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopLevelDestination(
        route = ROUTE_HOME,
        label = "Inicio",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    TopLevelDestination(
        route = ROUTE_EXPLORE,
        label = "Explorar",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    TopLevelDestination(
        route = ROUTE_PUBLISH,
        label = "Publicar",
        selectedIcon = Icons.Filled.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline
    ),
    TopLevelDestination(
        route = ROUTE_SAVED,
        label = "Mi Espacio",
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ServicioRdTheme {
                ServicioRdRoot()
            }
        }
    }
}

@Composable
fun ServicioRdRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Profesional RD"
        key(uid) {
            ServicioRdMainShell(
                currentUserId = uid,
                userDisplayName = displayName,
                onSignOutClick = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
fun ServicioRdMainShell(
    currentUserId: String,
    userDisplayName: String,
    onSignOutClick: () -> Unit
) {
    val viewModel: MarketplaceViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = currentUserId,
                    currentUserDisplayName = userDisplayName
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val snackbarHostState = remember { SnackbarHostState() }

    val publicServicesState by viewModel.publicServicesState.collectAsStateWithLifecycle()
    val filteredServices by viewModel.filteredServices.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val contractsState by viewModel.contractsState.collectAsStateWithLifecycle()
    val myServicesState by viewModel.myServicesState.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()

    val allServices = (publicServicesState as? UiState.Success)?.data.orEmpty()
    val favoriteIds = ((favoritesState as? UiState.Success)?.data.orEmpty())
        .map { it.serviceId }
        .toSet()

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val showTopLevelNav = TOP_DESTINATIONS.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDetail(serviceId: String) {
        navController.navigate("detail/$serviceId")
    }

    val toggleFav: (ServiceListing) -> Unit = { service ->
        viewModel.toggleFavorite(service, favoriteIds.contains(service.id))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("bottom_nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_nav_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            userDisplayName = userDisplayName,
                            services = allServices,
                            favoriteIds = favoriteIds,
                            onSearchSubmit = { query ->
                                viewModel.updateSearchQuery(query)
                                navigateTopLevel(ROUTE_EXPLORE)
                            },
                            onCategoryClick = { category ->
                                viewModel.selectCategory(category)
                                navigateTopLevel(ROUTE_EXPLORE)
                            },
                            onExploreAllClick = {
                                navigateTopLevel(ROUTE_EXPLORE)
                            },
                            onPublishClick = {
                                navigateTopLevel(ROUTE_PUBLISH)
                            },
                            onServiceClick = { openDetail(it.id) },
                            onToggleFavorite = toggleFav,
                            onWhatsAppLogged = { viewModel.recordWhatsAppContact(it) },
                            onSignOutClick = onSignOutClick
                        )
                    }

                    composable(ROUTE_EXPLORE) {
                        ExploreScreen(
                            filterState = filterState,
                            filteredServices = filteredServices,
                            favoriteIds = favoriteIds,
                            onQueryChange = viewModel::updateSearchQuery,
                            onCategorySelected = viewModel::selectCategory,
                            onCitySelected = viewModel::selectCity,
                            onToggleVerifiedOnly = viewModel::toggleVerifiedOnly,
                            onSortSelected = viewModel::selectSortOption,
                            onClearFilters = viewModel::clearFilters,
                            onServiceClick = { openDetail(it.id) },
                            onToggleFavorite = toggleFav,
                            onWhatsAppLogged = { viewModel.recordWhatsAppContact(it) }
                        )
                    }

                    composable(ROUTE_PUBLISH) {
                        PublishServiceScreen(
                            defaultProviderName = userDisplayName,
                            isPublishing = isPublishing,
                            onSubmitPublish = { provider, title, category, city, desc, phone, price, unit, exp, respTime ->
                                viewModel.publishService(
                                    providerName = provider,
                                    title = title,
                                    category = category,
                                    city = city,
                                    description = desc,
                                    whatsappDigits = phone,
                                    priceFromDop = price,
                                    priceUnit = unit,
                                    experienceYears = exp,
                                    responseTime = respTime,
                                    onPublished = { createdId ->
                                        openDetail(createdId)
                                    }
                                )
                            }
                        )
                    }

                    composable(ROUTE_SAVED) {
                        SavedAndProfileScreen(
                            userDisplayName = userDisplayName,
                            favoritesState = favoritesState,
                            contractsState = contractsState,
                            myServicesState = myServicesState,
                            onOpenServiceById = ::openDetail,
                            onRemoveFavorite = { fav ->
                                val placeholder = viewModel.findServiceById(fav.serviceId)
                                    ?: ServiceListing(
                                        id = fav.serviceId,
                                        title = fav.title,
                                        providerName = fav.providerName,
                                        category = fav.category,
                                        city = fav.city,
                                        priceFromDop = fav.priceFromDop
                                    )
                                viewModel.toggleFavorite(placeholder, isCurrentlyFavorite = true)
                            },
                            onUpdateContractStatus = { id, status ->
                                viewModel.updateContractStatus(id, status)
                            },
                            onDeleteContract = viewModel::deleteContract,
                            onToggleServiceVisibility = viewModel::toggleServiceVisibility,
                            onDeleteMyService = viewModel::deleteMyService,
                            onGoToExplore = { navigateTopLevel(ROUTE_EXPLORE) },
                            onGoToPublish = { navigateTopLevel(ROUTE_PUBLISH) },
                            onSignOutClick = onSignOutClick
                        )
                    }

                    composable(
                        route = ROUTE_DETAIL,
                        arguments = listOf(navArgument("serviceId") { type = NavType.StringType })
                    ) { entry ->
                        val serviceId = entry.arguments?.getString("serviceId").orEmpty()
                        val service = viewModel.findServiceById(serviceId)
                        ServiceDetailScreen(
                            service = service,
                            isFavorite = service != null && favoriteIds.contains(service.id),
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = toggleFav,
                            onWhatsAppLogged = { viewModel.recordWhatsAppContact(it) }
                        )
                    }
                }
            }
        }
    }
}

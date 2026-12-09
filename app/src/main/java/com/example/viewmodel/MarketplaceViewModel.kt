package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DominicanCatalogSeed
import com.example.data.MarketplaceRepository
import com.example.model.ContractStatus
import com.example.model.FavoriteService
import com.example.model.PriceUnit
import com.example.model.ServiceCategory
import com.example.model.ServiceContract
import com.example.model.ServiceListing
import com.example.model.ServiceVisibility
import com.example.model.UiState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ServiceSortOption(val label: String) {
    FEATURED("Destacados"),
    TOP_RATED("Mejor valorados"),
    LOWEST_PRICE("Menor precio")
}

data class ExploreFilterState(
    val query: String = "",
    val selectedCategory: ServiceCategory? = null,
    val selectedCity: String? = null,
    val verifiedOnly: Boolean = false,
    val sortOption: ServiceSortOption = ServiceSortOption.FEATURED
)

class MarketplaceViewModel(
    private val repository: MarketplaceRepository,
    val currentUserId: String,
    val currentUserDisplayName: String
) : ViewModel() {

    private val _filterState = MutableStateFlow(ExploreFilterState())
    val filterState: StateFlow<ExploreFilterState> = _filterState.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserDisplayName)
        }
    }

    val publicServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observePublicServices()
            .map<List<ServiceListing>, UiState<List<ServiceListing>>> { liveServices ->
                val merged = (liveServices + DominicanCatalogSeed.curatedListings)
                    .distinctBy { it.id }
                    .sortedWith(
                        compareByDescending<ServiceListing> { !it.isSeedCatalog }
                            .thenByDescending { it.featured }
                            .thenByDescending { it.ratingAvg }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                UiState.Success(merged)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing public services", rootError)
                // Keep marketplace usable with curated RD catalog if offline/transient error
                emit(UiState.Success(DominicanCatalogSeed.curatedListings))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(DominicanCatalogSeed.curatedListings)
            )

    val filteredServices: StateFlow<List<ServiceListing>> =
        combine(publicServicesState, _filterState) { state, filter ->
            val list = (state as? UiState.Success)?.data ?: emptyList()
            val q = filter.query.trim().lowercase()
            val filtered = list.filter { item ->
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.providerName.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.city.lowercase().contains(q) ||
                    item.resolvedCategory().displayName.lowercase().contains(q)
                val matchesCat = filter.selectedCategory == null || item.resolvedCategory() == filter.selectedCategory
                val matchesCity = filter.selectedCity == null || item.city.equals(filter.selectedCity, ignoreCase = true)
                val matchesVerified = !filter.verifiedOnly || item.verified
                matchesQuery && matchesCat && matchesCity && matchesVerified
            }
            when (filter.sortOption) {
                ServiceSortOption.FEATURED -> filtered.sortedWith(
                    compareByDescending<ServiceListing> { !it.isSeedCatalog }
                        .thenByDescending { it.featured }
                        .thenByDescending { it.ratingAvg }
                )
                ServiceSortOption.TOP_RATED -> filtered.sortedByDescending { it.ratingAvg }
                ServiceSortOption.LOWEST_PRICE -> filtered.sortedBy { it.priceFromDop }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = DominicanCatalogSeed.curatedListings
        )

    val myServicesState: StateFlow<UiState<List<ServiceListing>>> =
        repository.observeMyServices(currentUserId)
            .map<List<ServiceListing>, UiState<List<ServiceListing>>> { list ->
                UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing my services", rootError)
                emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus servicios"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val favoritesState: StateFlow<UiState<List<FavoriteService>>> =
        repository.observeFavorites(currentUserId)
            .map<List<FavoriteService>, UiState<List<FavoriteService>>> { list ->
                UiState.Success(list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing favorites", rootError)
                emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus guardados"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val contractsState: StateFlow<UiState<List<ServiceContract>>> =
        repository.observeContracts(currentUserId)
            .map<List<ServiceContract>, UiState<List<ServiceContract>>> { list ->
                UiState.Success(list.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) })
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing contracts", rootError)
                emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus contrataciones"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun selectCategory(category: ServiceCategory?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun selectCity(city: String?) {
        _filterState.value = _filterState.value.copy(selectedCity = city)
    }

    fun toggleVerifiedOnly() {
        _filterState.value = _filterState.value.copy(verifiedOnly = !_filterState.value.verifiedOnly)
    }

    fun selectSortOption(option: ServiceSortOption) {
        _filterState.value = _filterState.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _filterState.value = ExploreFilterState()
    }

    fun findServiceById(serviceId: String): ServiceListing? {
        val publicList = (publicServicesState.value as? UiState.Success)?.data.orEmpty()
        val myList = (myServicesState.value as? UiState.Success)?.data.orEmpty()
        return (myList + publicList).firstOrNull { it.id == serviceId }
    }

    fun toggleFavorite(service: ServiceListing, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(service, isCurrentlyFavorite)
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (isCurrentlyFavorite) "Eliminado de guardados" else "Guardado en favoritos"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo actualizar favoritos")
            }
        }
    }

    fun recordWhatsAppContact(service: ServiceListing) {
        viewModelScope.launch {
            repository.recordWhatsAppContact(service)
        }
    }

    fun updateContractStatus(contractId: String, newStatus: ContractStatus, notes: String? = null) {
        viewModelScope.launch {
            val result = repository.updateContractStatus(contractId, newStatus, notes)
            result.onSuccess {
                _snackbarEvents.tryEmit("Estado actualizado a ${newStatus.label}")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo actualizar el estado")
            }
        }
    }

    fun deleteContract(contractId: String) {
        viewModelScope.launch {
            val result = repository.deleteContract(contractId)
            result.onSuccess {
                _snackbarEvents.tryEmit("Registro eliminado")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo eliminar")
            }
        }
    }

    fun publishService(
        providerName: String,
        title: String,
        category: ServiceCategory,
        city: String,
        description: String,
        whatsappDigits: String,
        priceFromDop: Long,
        priceUnit: PriceUnit,
        experienceYears: Long?,
        responseTime: String?,
        onPublished: (String) -> Unit
    ) {
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            val result = repository.publishService(
                providerName = providerName,
                title = title,
                category = category,
                city = city,
                description = description,
                whatsappDigits = whatsappDigits,
                priceFromDop = priceFromDop,
                priceUnit = priceUnit,
                experienceYears = experienceYears,
                responseTime = responseTime
            )
            _isPublishing.value = false
            result.onSuccess { createdId ->
                _snackbarEvents.tryEmit("¡Tu servicio fue publicado en ServicioRD!")
                onPublished(createdId)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo publicar el servicio")
            }
        }
    }

    fun toggleServiceVisibility(service: ServiceListing) {
        viewModelScope.launch {
            val next = if (service.resolvedVisibility() == ServiceVisibility.PUBLIC) {
                ServiceVisibility.PRIVATE
            } else {
                ServiceVisibility.PUBLIC
            }
            val result = repository.updateServiceVisibility(service.id, next)
            result.onSuccess {
                _snackbarEvents.tryEmit(
                    if (next == ServiceVisibility.PUBLIC) "Servicio visible al público" else "Servicio pausado"
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo cambiar la visibilidad")
            }
        }
    }

    fun deleteMyService(serviceId: String) {
        viewModelScope.launch {
            val result = repository.deleteService(serviceId)
            result.onSuccess {
                _snackbarEvents.tryEmit("Servicio eliminado")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "No se pudo eliminar el servicio")
            }
        }
    }

    private companion object {
        const val TAG = "MarketplaceVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

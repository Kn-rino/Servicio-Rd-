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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ContractStatus
import com.example.model.FavoriteService
import com.example.model.ServiceCategory
import com.example.model.ServiceContract
import com.example.model.ServiceListing
import com.example.model.ServiceVisibility
import com.example.model.UiState
import com.example.ui.theme.PurplePrimary
import com.example.ui.theme.PurpleSoft
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WhatsAppGreenSoft

@Composable
fun SavedAndProfileScreen(
    userDisplayName: String,
    favoritesState: UiState<List<FavoriteService>>,
    contractsState: UiState<List<ServiceContract>>,
    myServicesState: UiState<List<ServiceListing>>,
    onOpenServiceById: (String) -> Unit,
    onRemoveFavorite: (FavoriteService) -> Unit,
    onUpdateContractStatus: (String, ContractStatus) -> Unit,
    onDeleteContract: (String) -> Unit,
    onToggleServiceVisibility: (ServiceListing) -> Unit,
    onDeleteMyService: (String) -> Unit,
    onGoToExplore: () -> Unit,
    onGoToPublish: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Guardados", "Contrataciones", "Mis Servicios")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            // User Summary Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val initials = userDisplayName.split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }
                        .ifBlank { "SR" }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PurpleSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Mi Espacio en ServicioRD",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onSignOutClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("profile_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salir")
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("space_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> FavoritesTabContent(
                    state = favoritesState,
                    onOpenService = onOpenServiceById,
                    onRemoveFavorite = onRemoveFavorite,
                    onGoToExplore = onGoToExplore
                )
                1 -> ContractsTabContent(
                    state = contractsState,
                    onOpenService = onOpenServiceById,
                    onUpdateStatus = onUpdateContractStatus,
                    onDeleteContract = onDeleteContract,
                    onGoToExplore = onGoToExplore
                )
                else -> MyServicesTabContent(
                    state = myServicesState,
                    onOpenService = onOpenServiceById,
                    onToggleVisibility = onToggleServiceVisibility,
                    onDelete = onDeleteMyService,
                    onGoToPublish = onGoToPublish
                )
            }
        }
    }
}

@Composable
private fun FavoritesTabContent(
    state: UiState<List<FavoriteService>>,
    onOpenService: (String) -> Unit,
    onRemoveFavorite: (FavoriteService) -> Unit,
    onGoToExplore: () -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptySpaceState(
                    title = "Aún no tienes servicios guardados",
                    subtitle = "Guarda electricistas, plomeros o técnicos para contactarlos cuando los necesites.",
                    ctaLabel = "Explorar servicios",
                    onCtaClick = onGoToExplore
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.serviceId }) { fav ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenService(fav.serviceId) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ServiceCategory.fromKey(fav.category).displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = fav.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${fav.providerName} • ${fav.city} • Desde RD$${fav.priceFromDop}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveFavorite(fav) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Quitar guardado",
                                        tint = MaterialTheme.colorScheme.error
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

@Composable
private fun ContractsTabContent(
    state: UiState<List<ServiceContract>>,
    onOpenService: (String) -> Unit,
    onUpdateStatus: (String, ContractStatus) -> Unit,
    onDeleteContract: (String) -> Unit,
    onGoToExplore: () -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptySpaceState(
                    title = "Sin contrataciones registradas",
                    subtitle = "Cuando contactes un profesional por WhatsApp, aparecerá aquí para dar seguimiento.",
                    ctaLabel = "Buscar profesionales",
                    onCtaClick = onGoToExplore
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { contract ->
                        val status = contract.resolvedStatus()
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenService(contract.serviceId) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when (status) {
                                            ContractStatus.COMPLETED -> WhatsAppGreenSoft
                                            ContractStatus.HIRED -> PurpleSoft
                                            ContractStatus.CONTACTED -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (status) {
                                                ContractStatus.COMPLETED -> WhatsAppGreen
                                                ContractStatus.HIRED -> PurplePrimary
                                                ContractStatus.CONTACTED -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteContract(contract.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar registro"
                                        )
                                    }
                                }
                                Text(
                                    text = contract.serviceTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${contract.providerName} • ${contract.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (status != ContractStatus.COMPLETED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (status == ContractStatus.CONTACTED) {
                                            OutlinedButton(
                                                onClick = { onUpdateStatus(contract.id, ContractStatus.HIRED) }
                                            ) {
                                                Text("Marcar Contratado")
                                            }
                                        }
                                        Button(
                                            onClick = { onUpdateStatus(contract.id, ContractStatus.COMPLETED) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Completado")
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

@Composable
private fun MyServicesTabContent(
    state: UiState<List<ServiceListing>>,
    onOpenService: (String) -> Unit,
    onToggleVisibility: (ServiceListing) -> Unit,
    onDelete: (String) -> Unit,
    onGoToPublish: () -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingCentered()
        is UiState.Error -> ErrorMessageBox(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptySpaceState(
                    title = "No has publicado servicios aún",
                    subtitle = "Publica tu oficio o negocio en ServicioRD para conseguir nuevos clientes.",
                    ctaLabel = "Publicar un Servicio",
                    onCtaClick = onGoToPublish
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.data, key = { it.id }) { service ->
                        val isPublic = service.resolvedVisibility() == ServiceVisibility.PUBLIC
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenService(service.id) },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isPublic) WhatsAppGreenSoft else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = service.resolvedVisibility().label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPublic) WhatsAppGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = service.formattedPrice(),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = service.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${service.resolvedCategory().displayName} • ${service.city}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleVisibility(service) }) {
                                        Icon(
                                            imageVector = if (isPublic) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isPublic) "Pausar" else "Activar")
                                    }
                                    OutlinedButton(onClick = { onDelete(service.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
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

@Composable
private fun EmptySpaceState(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_saved_1796667639766),
            contentDescription = null,
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCtaClick,
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(ctaLabel)
        }
    }
}

@Composable
private fun LoadingCentered() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorMessageBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
    }
}

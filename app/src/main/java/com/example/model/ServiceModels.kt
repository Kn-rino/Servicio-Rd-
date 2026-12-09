package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

enum class ServiceCategory(
    val key: String,
    val displayName: String,
    val shortName: String
) {
    ELECTRICIDAD("ELECTRICIDAD", "Electricistas", "Electricistas"),
    PLOMERIA("PLOMERIA", "Plomeros", "Plomeros"),
    AIRE_ACONDICIONADO("AIRE_ACONDICIONADO", "Técnicos de Aire Acondicionado", "Aires Acond."),
    LIMPIEZA("LIMPIEZA", "Limpieza", "Limpieza"),
    PINTURA("PINTURA", "Pintores", "Pintores"),
    CARPINTERIA("CARPINTERIA", "Carpinteros", "Carpinteros"),
    ALBANILERIA("ALBANILERIA", "Albañiles", "Albañiles"),
    JARDINERIA("JARDINERIA", "Jardineros", "Jardineros"),
    MUDANZAS("MUDANZAS", "Mudanzas", "Mudanzas"),
    MECANICA("MECANICA", "Mecánicos", "Mecánicos"),
    ELECTRODOMESTICOS("ELECTRODOMESTICOS", "Reparación de Electrodomésticos", "Electrodom.");

    companion object {
        fun fromKey(raw: String?): ServiceCategory =
            entries.firstOrNull { it.key == raw } ?: ELECTRICIDAD
    }
}

enum class PriceUnit(val key: String, val label: String) {
    POR_SERVICIO("POR_SERVICIO", "por servicio"),
    POR_HORA("POR_HORA", "por hora"),
    DESDE("DESDE", "desde"),
    A_CONVENIR("A_CONVENIR", "a convenir");

    companion object {
        fun fromKey(raw: String?): PriceUnit =
            entries.firstOrNull { it.key == raw } ?: POR_SERVICIO
    }
}

enum class ServiceVisibility(val key: String, val label: String) {
    PUBLIC("PUBLIC", "Público"),
    PRIVATE("PRIVATE", "Pausado");

    companion object {
        fun fromKey(raw: String?): ServiceVisibility =
            entries.firstOrNull { it.key == raw } ?: PUBLIC
    }
}

enum class ContractStatus(val key: String, val label: String) {
    CONTACTED("CONTACTED", "Contactado por WhatsApp"),
    HIRED("HIRED", "Contratado"),
    COMPLETED("COMPLETED", "Completado");

    companion object {
        fun fromKey(raw: String?): ContractStatus =
            entries.firstOrNull { it.key == raw } ?: CONTACTED
    }
}

val DOMINICAN_CITIES = listOf(
    "Santo Domingo",
    "Santiago",
    "Punta Cana",
    "La Romana",
    "Puerto Plata",
    "San Cristóbal",
    "La Vega",
    "San Pedro de Macorís",
    "Higüey",
    "San Francisco de Macorís"
)

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerName: String = "",
    val title: String = "",
    val category: String = ServiceCategory.ELECTRICIDAD.key,
    val city: String = "Santo Domingo",
    val description: String = "",
    val businessWhatsapp: String = "",
    val priceFromDop: Long = 1000L,
    val priceUnit: String = PriceUnit.POR_SERVICIO.key,
    val visibility: String = ServiceVisibility.PUBLIC.key,
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    val verified: Boolean = false,
    val featured: Boolean = false,
    val experienceYears: Long? = null,
    val responseTime: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): ServiceCategory = ServiceCategory.fromKey(category)
    fun resolvedPriceUnit(): PriceUnit = PriceUnit.fromKey(priceUnit)
    fun resolvedVisibility(): ServiceVisibility = ServiceVisibility.fromKey(visibility)
    val isSeedCatalog: Boolean get() = id.startsWith("seed_")

    fun formattedPrice(): String {
        val formatter = NumberFormat.getIntegerInstance(Locale("es", "DO"))
        val amount = "RD$${formatter.format(priceFromDop)}"
        return when (resolvedPriceUnit()) {
            PriceUnit.POR_SERVICIO -> amount
            PriceUnit.POR_HORA -> "$amount / hr"
            PriceUnit.DESDE -> "Desde $amount"
            PriceUnit.A_CONVENIR -> "Desde $amount"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FavoriteService(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val title: String = "",
    val providerName: String = "",
    val category: String = ServiceCategory.ELECTRICIDAD.key,
    val city: String = "Santo Domingo",
    val priceFromDop: Long = 1000L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceContract(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val providerName: String = "",
    val category: String = ServiceCategory.ELECTRICIDAD.key,
    val city: String = "Santo Domingo",
    val businessWhatsapp: String = "",
    val priceFromDop: Long = 1000L,
    val status: String = ContractStatus.CONTACTED.key,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): ContractStatus = ContractStatus.fromKey(status)
    fun resolvedCategory(): ServiceCategory = ServiceCategory.fromKey(category)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

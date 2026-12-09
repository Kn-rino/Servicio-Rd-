package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ContractStatus
import com.example.model.FavoriteService
import com.example.model.PriceUnit
import com.example.model.ServiceCategory
import com.example.model.ServiceContract
import com.example.model.ServiceListing
import com.example.model.ServiceVisibility
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para realizar esta acción.")

    suspend fun ensureUserProfile(displayName: String, city: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sesión no iniciada"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Usuario ServicioRD" }.take(80)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "city" to city?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublicServices(): Flow<List<ServiceListing>> = flow {
        val uid = requireUserId()
        val path = "services"
        emitAll(
            db.collection("services")
                .whereEqualTo("visibility", ServiceVisibility.PUBLIC.key)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyServices(userId: String): Flow<List<ServiceListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada" }
        val path = "services"
        emitAll(
            db.collection("services")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteService>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada" }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FavoriteService::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeContracts(userId: String): Flow<List<ServiceContract>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada" }
        val path = "users/$userId/contracts"
        emitAll(
            db.collection("users").document(userId).collection("contracts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceContract::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exToLog = firestoreError ?: (error as? Exception)
                    if (exToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishService(
        providerName: String,
        title: String,
        category: ServiceCategory,
        city: String,
        description: String,
        whatsappDigits: String,
        priceFromDop: Long,
        priceUnit: PriceUnit,
        experienceYears: Long?,
        responseTime: String?
    ): Result<String> {
        var docPath = "services"
        return try {
            val uid = requireUserId()
            val cleanProvider = providerName.trim()
            val cleanTitle = title.trim()
            val cleanCity = city.trim()
            val cleanDesc = description.trim()
            val cleanPhone = normalizeDominicanWhatsapp(whatsappDigits)

            require(cleanProvider.length in 2..80) { "El nombre debe tener entre 2 y 80 caracteres." }
            require(cleanTitle.length in 3..100) { "El título debe tener entre 3 y 100 caracteres." }
            require(cleanCity.length in 2..60) { "Selecciona una ciudad válida." }
            require(cleanDesc.length in 10..600) { "La descripción debe tener entre 10 y 600 caracteres." }
            require(cleanPhone.length in 10..20) { "Ingresa un número de WhatsApp válido (10 dígitos)." }
            require(priceFromDop in 100L..1_000_000L) { "El precio debe estar entre RD$100 y RD$1,000,000." }

            val docRef = db.collection("services").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "providerName" to cleanProvider,
                "title" to cleanTitle,
                "category" to category.key,
                "city" to cleanCity,
                "description" to cleanDesc,
                "businessWhatsapp" to cleanPhone,
                "priceFromDop" to priceFromDop,
                "priceUnit" to priceUnit.key,
                "visibility" to ServiceVisibility.PUBLIC.key,
                "ratingAvg" to 5.0,
                "reviewCount" to 0L,
                "verified" to false,
                "featured" to false,
                "experienceYears" to experienceYears?.coerceIn(0L, 70L),
                "responseTime" to responseTime?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateServiceVisibility(
        serviceId: String,
        visibility: ServiceVisibility
    ): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank()) { "ID de servicio inválido" }
            db.collection("services").document(serviceId).update(
                mapOf(
                    "visibility" to visibility.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        val docPath = "services/$serviceId"
        return try {
            requireUserId()
            require(serviceId.isNotBlank()) { "ID de servicio inválido" }
            db.collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(
        service: ServiceListing,
        isCurrentlyFavorite: Boolean
    ): Result<Unit> {
        var docPath = "users/unknown/favorites/${service.id}"
        return try {
            val uid = requireUserId()
            require(service.id.isNotBlank()) { "Servicio inválido" }
            val docRef = db.collection("users").document(uid)
                .collection("favorites").document(service.id)
            docPath = docRef.path
            if (isCurrentlyFavorite) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "serviceId" to service.id,
                    "title" to service.title.take(100),
                    "providerName" to service.providerName.take(80),
                    "category" to service.resolvedCategory().key,
                    "city" to service.city.take(60),
                    "priceFromDop" to service.priceFromDop.coerceIn(100L, 1_000_000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordWhatsAppContact(service: ServiceListing): Result<Unit> {
        var docPath = "users/unknown/contracts"
        return try {
            val uid = requireUserId()
            val safeContractId = "ctr_${service.id}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val docRef = db.collection("users").document(uid)
                .collection("contracts").document(safeContractId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "serviceId" to service.id.take(128),
                    "serviceTitle" to service.title.take(100),
                    "providerName" to service.providerName.take(80),
                    "category" to service.resolvedCategory().key,
                    "city" to service.city.take(60),
                    "businessWhatsapp" to normalizeDominicanWhatsapp(service.businessWhatsapp),
                    "priceFromDop" to service.priceFromDop.coerceIn(100L, 1_000_000L),
                    "status" to ContractStatus.CONTACTED.key,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateContractStatus(
        contractId: String,
        newStatus: ContractStatus,
        notes: String? = null
    ): Result<Unit> {
        var docPath = "users/unknown/contracts/$contractId"
        return try {
            val uid = requireUserId()
            require(contractId.isNotBlank()) { "Contrato inválido" }
            val docRef = db.collection("users").document(uid)
                .collection("contracts").document(contractId)
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.key,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            notes?.trim()?.take(300)?.let { cleanNotes ->
                if (cleanNotes.isNotEmpty()) payload["notes"] = cleanNotes
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteContract(contractId: String): Result<Unit> {
        var docPath = "users/unknown/contracts/$contractId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("contracts").document(contractId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeDominicanWhatsapp(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.length == 10 -> "1$digits"
                digits.length == 11 && digits.startsWith("1") -> digits
                else -> digits
            }
        }
    }
}

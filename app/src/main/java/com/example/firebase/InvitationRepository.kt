package com.example.firebase

import android.content.Context
import com.example.R
import com.example.model.FavoriteTemplate
import com.example.model.InvitationProject
import com.example.model.RecipientList
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class InvitationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
    }

    fun observeInvitations(userId: String): Flow<List<InvitationProject>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/invitations"
        emitAll(
            db.collection("users").document(userId).collection("invitations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InvitationProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecipientLists(userId: String): Flow<List<RecipientList>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/recipientLists"
        emitAll(
            db.collection("users").document(userId).collection("recipientLists")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecipientList::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFavoriteTemplateIds(userId: String): Flow<Set<String>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FavoriteTemplate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.templateId.ifBlank { it.id } }.toSet()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveInvitation(project: InvitationProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invitations"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("invitations")
            if (project.id.isBlank()) {
                val newRef = colRef.document()
                docPath = newRef.path
                newRef.set(project.toCreateMap(uid)).await()
                Result.success(newRef.id)
            } else {
                val docRef = colRef.document(project.id)
                docPath = docRef.path
                docRef.update(project.toUpdateMap()).await()
                Result.success(project.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (project.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun duplicateInvitation(project: InvitationProject): Result<String> {
        val copyTitle = "${project.title.take(105)} (Salinan)"
        val copy = project.copy(
            id = "",
            title = copyTitle,
            exportCount = 0,
            lastExportFormat = "",
            createdAt = null,
            updatedAt = null
        )
        return saveInvitation(copy)
    }

    suspend fun deleteInvitation(invitationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invitations/$invitationId"
        return try {
            val uid = requireUserId()
            require(invitationId.isNotBlank()) { "ID undangan tidak valid" }
            val docRef = db.collection("users").document(uid).collection("invitations").document(invitationId)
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

    suspend fun recordExportHistory(invitationId: String, format: String, nextCount: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/invitations/$invitationId"
        return try {
            val uid = requireUserId()
            if (invitationId.isBlank()) return Result.success(Unit)
            val docRef = db.collection("users").document(uid).collection("invitations").document(invitationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "exportCount" to nextCount.coerceIn(0, 100000),
                    "lastExportFormat" to format.take(40),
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

    suspend fun saveRecipientList(list: RecipientList): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipientLists"
        return try {
            val uid = requireUserId()
            val cleanName = list.name.trim().ifBlank { "Daftar Penerima" }.take(100)
            val cleanDesc = list.description.trim().take(250)
            val cleanRecipients = list.recipients.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(200)
            val colRef = db.collection("users").document(uid).collection("recipientLists")
            if (list.id.isBlank()) {
                val newRef = colRef.document()
                docPath = newRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "recipients" to cleanRecipients,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                newRef.set(payload).await()
                Result.success(newRef.id)
            } else {
                val docRef = colRef.document(list.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDesc,
                        "recipients" to cleanRecipients,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(list.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (list.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteRecipientList(listId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/recipientLists/$listId"
        return try {
            val uid = requireUserId()
            require(listId.isNotBlank()) { "ID daftar penerima tidak valid" }
            val docRef = db.collection("users").document(uid).collection("recipientLists").document(listId)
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

    suspend fun toggleFavoriteTemplate(templateId: String, currentlyFavorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favorites/$templateId"
        return try {
            val uid = requireUserId()
            require(templateId.isNotBlank()) { "ID template tidak valid" }
            val docRef = db.collection("users").document(uid).collection("favorites").document(templateId)
            docPath = docRef.path
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "templateId" to templateId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}

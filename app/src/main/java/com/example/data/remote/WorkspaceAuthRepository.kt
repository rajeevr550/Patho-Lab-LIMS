package com.example.data.remote

import com.example.data.DefaultLabCatalog
import com.example.data.local.LimsJson
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WorkspaceAuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeMembership(uid: String): Flow<UserMembership?> {
        val path = "user_memberships/$uid"
        return db.collection("user_memberships").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else UserMembership(
                    userId = snap.getString("userId") ?: uid,
                    activeLabId = snap.getString("activeLabId") ?: "",
                    email = snap.getString("email") ?: "",
                    displayName = snap.getString("displayName") ?: ""
                )
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                emit(null)
            }
    }

    fun observePendingInvitesForEmail(email: String): Flow<List<LabInvite>> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) return flowOf(emptyList())
        val path = "lab_invites"
        return db.collection("lab_invites")
            .whereEqualTo("inviteEmail", cleanEmail)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val status = doc.getString("status") ?: "PENDING"
                    if (status != "PENDING") null
                    else LabInvite(
                        id = doc.id,
                        labId = doc.getString("labId") ?: "",
                        labName = doc.getString("labName") ?: "",
                        inviteEmail = doc.getString("inviteEmail") ?: "",
                        role = StaffRole.fromString(doc.getString("role")),
                        invitedByUid = doc.getString("invitedByUid") ?: "",
                        status = status
                    )
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeUserLabs(uid: String): Flow<List<LabWorkspace>> {
        return db.collection("labs")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc -> doc.toLabWorkspace() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "labs")
                }
                emit(emptyList())
            }
    }

    suspend fun createLabWorkspace(labName: String, centerName: String): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = (auth.currentUser?.email ?: "").trim().lowercase()
        val displayName = auth.currentUser?.displayName?.ifBlank { email.substringBefore("@") } ?: "Lab Admin"
        val labId = "lab_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val defaults = DefaultLabCatalog.defaultSettings().copy(
            labName = labName.trim().ifBlank { "Diagnostic & Pathology Center" },
            defaultCollectionCenter = centerName.trim().ifBlank { "Main Center" }
        )

        return try {
            val members = listOf(uid)
            db.collection("labs").document(labId).set(
                mapOf(
                    "ownerUid" to uid,
                    "memberUids" to members,
                    "labName" to defaults.labName,
                    "address" to defaults.address,
                    "phone" to defaults.phone,
                    "registrationNo" to defaults.registrationNo,
                    "defaultCollectionCenter" to defaults.defaultCollectionCenter,
                    "branches" to defaults.effectiveBranches(),
                    "pathologistName" to defaults.pathologistName,
                    "pathologistDegree" to defaults.pathologistDegree,
                    "technicianName" to defaults.technicianName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("labs").document(labId).collection("staff").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "labId" to labId,
                    "memberUids" to members,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to StaffRole.ADMIN.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Seed default 10 tests, self-doctor, and starter inventory
            val batch = db.batch()
            DefaultLabCatalog.defaultTests().forEach { t ->
                val ref = db.collection("labs").document(labId).collection("tests").document(t.id)
                batch.set(
                    ref,
                    mapOf(
                        "memberUids" to members,
                        "code" to t.code,
                        "name" to t.name,
                        "category" to t.category,
                        "tubeType" to t.tubeType.name,
                        "price" to t.price,
                        "packageBundle" to t.isPackage,
                        "includedTestIds" to t.includedTestIds,
                        "parametersJson" to LimsJson.paramListAdapter.toJson(t.parameters),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val selfDoc = DefaultLabCatalog.demoDoctors().first()
            batch.set(
                db.collection("labs").document(labId).collection("doctors").document(selfDoc.id),
                mapOf(
                    "memberUids" to members,
                    "name" to selfDoc.name,
                    "degree" to selfDoc.degree,
                    "clinicOrHospital" to selfDoc.clinicOrHospital,
                    "phone" to selfDoc.phone,
                    "commissionType" to selfDoc.commissionType.name,
                    "commissionValue" to selfDoc.commissionValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            DefaultLabCatalog.demoInventory(System.currentTimeMillis()).forEach { inv ->
                batch.set(
                    db.collection("labs").document(labId).collection("inventory").document(inv.id),
                    mapOf(
                        "memberUids" to members,
                        "name" to inv.name,
                        "category" to inv.category,
                        "unit" to inv.unit,
                        "currentStock" to inv.currentStock,
                        "minThreshold" to inv.minThreshold,
                        "lastUpdatedMillis" to inv.lastUpdated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            upsertMembership(uid, labId, email, displayName)
            Result.success(labId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "labs/$labId")
            Result.failure(e)
        }
    }

    suspend fun acceptLabInvite(invite: LabInvite): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = (auth.currentUser?.email ?: "").trim().lowercase()
        val displayName = auth.currentUser?.displayName?.ifBlank { email.substringBefore("@") } ?: "Staff"
        return try {
            val labRef = db.collection("labs").document(invite.labId)
            val snap = labRef.get().await()
            val existingMembers = (snap.get("memberUids") as? List<*>)
                ?.filterIsInstance<String>()
                ?: emptyList()
            val updatedMembers = (existingMembers + uid).distinct()

            // 1. Add UID to /labs/{labId}.memberUids while invite is still PENDING
            labRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "lastAcceptedInviteId" to invite.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Create staff profile doc with exact role from invite
            labRef.collection("staff").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "labId" to invite.labId,
                    "memberUids" to updatedMembers,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to invite.role.name,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 3. Mark invite ACCEPTED
            db.collection("lab_invites").document(invite.id).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 4. Switch user's active membership pointer
            upsertMembership(uid, invite.labId, email, displayName)
            Result.success(invite.labId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "labs/${invite.labId}")
            Result.failure(e)
        }
    }

    suspend fun switchActiveLab(labId: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val email = (auth.currentUser?.email ?: "").trim().lowercase()
            val displayName = auth.currentUser?.displayName?.ifBlank { email.substringBefore("@") } ?: "Staff"
            upsertMembership(uid, labId, email, displayName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "user_memberships/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    private suspend fun upsertMembership(uid: String, labId: String, email: String, displayName: String) {
        val docRef = db.collection("user_memberships").document(uid)
        val exists = docRef.get().await().exists()
        if (!exists) {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "activeLabId" to labId,
                    "email" to email,
                    "displayName" to displayName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "activeLabId" to labId,
                    "displayName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    companion object {
        fun DocumentSnapshot.toLabWorkspace(): LabWorkspace? {
            if (!exists()) return null
            val members = (get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val defaultCenter = getString("defaultCollectionCenter") ?: "Main Center"
            val parsedBranches = (get("branches") as? List<*>)
                ?.filterIsInstance<String>()
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?.ifEmpty { listOf(defaultCenter) }
                ?: listOf(defaultCenter)
            return LabWorkspace(
                id = id,
                ownerUid = getString("ownerUid") ?: "",
                memberUids = members,
                settings = LabSettings(
                    id = 1,
                    labName = getString("labName") ?: "Diagnostic & Pathology Center",
                    address = getString("address") ?: "",
                    phone = getString("phone") ?: "",
                    registrationNo = getString("registrationNo") ?: "",
                    defaultCollectionCenter = defaultCenter,
                    branches = parsedBranches,
                    pathologistName = getString("pathologistName") ?: "",
                    pathologistDegree = getString("pathologistDegree") ?: "",
                    technicianName = getString("technicianName") ?: ""
                )
            )
        }
    }
}

package com.example.data.remote

import com.example.data.DefaultLabCatalog
import com.example.data.local.LimsJson
import com.example.data.remote.WorkspaceAuthRepository.Companion.toLabWorkspace
import com.example.data.repository.LimsRepository
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Cloud Firestore implementation of LimsRepository with real-time snapshot listeners
 * and role-based staff access control scoped to an active Lab Workspace.
 */
class FirestoreLimsRepository(
    private val db: FirebaseFirestore,
    private val currentUserId: String,
    val labId: String,
    private val auth: FirebaseAuth = Firebase.auth
) : LimsRepository {

    private val labDocRef = db.collection("labs").document(labId)

    @Volatile
    private var cachedMemberUids: List<String> = listOf(currentUserId)

    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != currentUserId) {
            throw IllegalStateException("Signed-in session mismatch; please sign in again.")
        }
        return uid
    }

    val workspaceFlow: Flow<LabWorkspace?> = labDocRef.snapshots()
        .map { snap ->
            val ws = snap.toLabWorkspace()
            if (ws != null && ws.memberUids.isNotEmpty()) {
                cachedMemberUids = ws.memberUids
            }
            ws
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId")
            throw error
        }

    val staffFlow: Flow<List<StaffMember>> = labDocRef.collection("staff")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                StaffMember(
                    userId = doc.getString("userId") ?: doc.id,
                    labId = doc.getString("labId") ?: labId,
                    memberUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    email = doc.getString("email") ?: "",
                    displayName = doc.getString("displayName") ?: "",
                    role = StaffRole.fromString(doc.getString("role")),
                    active = doc.getBoolean("active") ?: true
                )
            }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/staff")
            throw error
        }

    val sentInvitesFlow: Flow<List<LabInvite>> = db.collection("lab_invites")
        .whereEqualTo("invitedByUid", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.mapNotNull { doc ->
                val invLabId = doc.getString("labId") ?: ""
                if (invLabId != labId) null
                else LabInvite(
                    id = doc.id,
                    labId = invLabId,
                    labName = doc.getString("labName") ?: "",
                    inviteEmail = doc.getString("inviteEmail") ?: "",
                    role = StaffRole.fromString(doc.getString("role")),
                    invitedByUid = doc.getString("invitedByUid") ?: "",
                    status = doc.getString("status") ?: "PENDING"
                )
            }
        }
        .catch { error ->
            handleStreamError(error, "lab_invites")
            emit(emptyList())
        }

    override val settings: Flow<LabSettings> = workspaceFlow.map {
        it?.settings ?: DefaultLabCatalog.defaultSettings()
    }

    override val doctors: Flow<List<Doctor>> = labDocRef.collection("doctors")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                Doctor(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    degree = doc.getString("degree") ?: "",
                    clinicOrHospital = doc.getString("clinicOrHospital") ?: "",
                    phone = doc.getString("phone") ?: "",
                    commissionType = enumValues<CommissionType>().firstOrNull {
                        it.name == doc.getString("commissionType")
                    } ?: CommissionType.PERCENT,
                    commissionValue = (doc.get("commissionValue") as? Number)?.toDouble() ?: 0.0
                )
            }.sortedBy { it.name }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/doctors")
            throw error
        }

    override val settlements: Flow<List<DoctorSettlement>> = labDocRef.collection("settlements")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                DoctorSettlement(
                    id = doc.id,
                    doctorId = doc.getString("doctorId") ?: "",
                    amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                    settledAt = (doc.get("settledAtMillis") as? Number)?.toLong() ?: 0L,
                    note = doc.getString("note") ?: ""
                )
            }.sortedByDescending { it.settledAt }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/settlements")
            throw error
        }

    override val tests: Flow<List<TestDefinition>> = labDocRef.collection("tests")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                val paramsJson = doc.getString("parametersJson") ?: "[]"
                TestDefinition(
                    id = doc.id,
                    code = doc.getString("code") ?: "",
                    name = doc.getString("name") ?: "",
                    category = doc.getString("category") ?: "General",
                    tubeType = enumValues<TubeType>().firstOrNull {
                        it.name == doc.getString("tubeType")
                    } ?: TubeType.SERUM,
                    price = (doc.get("price") as? Number)?.toDouble() ?: 0.0,
                    isPackage = doc.getBoolean("packageBundle") ?: false,
                    includedTestIds = (doc.get("includedTestIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    parameters = LimsJson.paramListAdapter.fromJson(paramsJson) ?: emptyList()
                )
            }.sortedWith(compareByDescending<TestDefinition> { it.isPackage }.thenBy { it.name })
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/tests")
            throw error
        }

    override val patients: Flow<List<PatientRecord>> = labDocRef.collection("patients")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                PatientRecord(
                    id = doc.id,
                    mobile = doc.getString("mobile") ?: "",
                    name = doc.getString("name") ?: "",
                    age = (doc.get("age") as? Number)?.toInt() ?: 0,
                    gender = enumValues<Gender>().firstOrNull {
                        it.name == doc.getString("gender")
                    } ?: Gender.MALE,
                    updatedAt = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: 0L
                )
            }.sortedByDescending { it.updatedAt }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/patients")
            throw error
        }

    override val orders: Flow<List<LabOrder>> = labDocRef.collection("orders")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                val tsJson = doc.getString("statusTimestampsJson") ?: "{}"
                val testsJson = doc.getString("selectedTestsJson") ?: "[]"
                LabOrder(
                    id = doc.id,
                    sampleId = doc.getString("sampleId") ?: "",
                    patientId = doc.getString("patientId") ?: "",
                    patientName = doc.getString("patientName") ?: "",
                    patientAge = (doc.get("patientAge") as? Number)?.toInt() ?: 0,
                    patientGender = enumValues<Gender>().firstOrNull {
                        it.name == doc.getString("patientGender")
                    } ?: Gender.MALE,
                    patientMobile = doc.getString("patientMobile") ?: "",
                    doctorId = doc.getString("doctorId"),
                    doctorName = doc.getString("doctorName") ?: "Self / Direct Walk-in",
                    collectionCenter = doc.getString("collectionCenter") ?: "Main Center",
                    collectionType = enumValues<CollectionType>().firstOrNull {
                        it.name == doc.getString("collectionType")
                    } ?: CollectionType.WALK_IN,
                    status = enumValues<SampleStatus>().firstOrNull {
                        it.name == doc.getString("status")
                    } ?: SampleStatus.REGISTERED,
                    statusTimestamps = LimsJson.timestampMapAdapter.fromJson(tsJson) ?: emptyMap(),
                    selectedTests = LimsJson.orderedTestsAdapter.fromJson(testsJson) ?: emptyList(),
                    subtotal = (doc.get("subtotal") as? Number)?.toDouble() ?: 0.0,
                    discountType = enumValues<DiscountType>().firstOrNull {
                        it.name == doc.getString("discountType")
                    } ?: DiscountType.AMOUNT,
                    discountValue = (doc.get("discountValue") as? Number)?.toDouble() ?: 0.0,
                    netPayable = (doc.get("netPayable") as? Number)?.toDouble() ?: 0.0,
                    amountPaid = (doc.get("amountPaid") as? Number)?.toDouble() ?: 0.0,
                    balanceDue = (doc.get("balanceDue") as? Number)?.toDouble() ?: 0.0,
                    paymentMode = enumValues<PaymentMode>().firstOrNull {
                        it.name == doc.getString("paymentMode")
                    } ?: PaymentMode.CASH,
                    createdAt = (doc.get("createdAtMillis") as? Number)?.toLong() ?: 0L,
                    updatedAt = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: 0L
                )
            }.sortedByDescending { it.createdAt }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/orders")
            throw error
        }

    override val results: Flow<List<TestResultRecord>> = labDocRef.collection("results")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                val pvJson = doc.getString("parameterValuesJson") ?: "{}"
                TestResultRecord(
                    orderId = doc.getString("orderId") ?: "",
                    testId = doc.getString("testId") ?: "",
                    testCode = doc.getString("testCode") ?: "",
                    testName = doc.getString("testName") ?: "",
                    parameterValues = LimsJson.paramValuesAdapter.fromJson(pvJson) ?: emptyMap(),
                    overriddenParams = (doc.get("overriddenParams") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
                    notes = doc.getString("notes") ?: "",
                    updatedAt = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: 0L
                )
            }.sortedByDescending { it.updatedAt }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/results")
            throw error
        }

    override val inventory: Flow<List<InventoryItem>> = labDocRef.collection("inventory")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                InventoryItem(
                    id = doc.id,
                    name = doc.getString("name") ?: "",
                    category = doc.getString("category") ?: "Consumables",
                    unit = doc.getString("unit") ?: "Units",
                    currentStock = (doc.get("currentStock") as? Number)?.toInt() ?: 0,
                    minThreshold = (doc.get("minThreshold") as? Number)?.toInt() ?: 0,
                    lastUpdated = (doc.get("lastUpdatedMillis") as? Number)?.toLong() ?: 0L
                )
            }.sortedBy { it.name }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/inventory")
            throw error
        }

    override val expenses: Flow<List<ExpenseRecord>> = labDocRef.collection("expenses")
        .whereArrayContains("memberUids", currentUserId)
        .snapshots()
        .map { snap ->
            snap.documents.map { doc ->
                ExpenseRecord(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    category = doc.getString("category") ?: "General",
                    amount = (doc.get("amount") as? Number)?.toDouble() ?: 0.0,
                    paymentMode = enumValues<PaymentMode>().firstOrNull {
                        it.name == doc.getString("paymentMode")
                    } ?: PaymentMode.CASH,
                    timestamp = (doc.get("timestampMillis") as? Number)?.toLong() ?: 0L,
                    notes = doc.getString("notes") ?: ""
                )
            }.sortedByDescending { it.timestamp }
        }
        .catch { error ->
            handleStreamError(error, "labs/$labId/expenses")
            throw error
        }

    private fun handleStreamError(error: Throwable, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
    }

    private suspend fun getMembers(): List<String> {
        return try {
            val snap = labDocRef.get().await()
            val list = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>()
            if (!list.isNullOrEmpty()) {
                cachedMemberUids = list
                list
            } else cachedMemberUids
        } catch (_: Exception) {
            cachedMemberUids
        }
    }

    override suspend fun ensureInitialized() {
        // Workspace initialization happens during createLabWorkspace
    }

    override suspend fun updateSettings(settings: LabSettings) {
        val path = "labs/$labId"
        try {
            requireUid()
            labDocRef.update(
                mapOf(
                    "labName" to settings.labName,
                    "address" to settings.address,
                    "phone" to settings.phone,
                    "registrationNo" to settings.registrationNo,
                    "defaultCollectionCenter" to settings.defaultCollectionCenter,
                    "branches" to settings.effectiveBranches(),
                    "pathologistName" to settings.pathologistName,
                    "pathologistDegree" to settings.pathologistDegree,
                    "technicianName" to settings.technicianName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    override suspend fun findPatientByMobile(mobile: String): PatientRecord? {
        return try {
            requireUid()
            val snap = labDocRef.collection("patients")
                .whereArrayContains("memberUids", currentUserId)
                .get()
                .await()
            val doc = snap.documents.firstOrNull { it.getString("mobile") == mobile } ?: return null
            PatientRecord(
                id = doc.id,
                mobile = doc.getString("mobile") ?: mobile,
                name = doc.getString("name") ?: "",
                age = (doc.get("age") as? Number)?.toInt() ?: 0,
                gender = enumValues<Gender>().firstOrNull { it.name == doc.getString("gender") } ?: Gender.MALE,
                updatedAt = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: 0L
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "labs/$labId/patients")
            null
        }
    }

    override suspend fun createOrder(order: LabOrder, patient: PatientRecord) {
        try {
            requireUid()
            val members = getMembers()
            val patientRef = labDocRef.collection("patients").document(patient.id)
            val patientExists = patientRef.get().await().exists()
            if (!patientExists) {
                patientRef.set(
                    mapOf(
                        "memberUids" to members,
                        "mobile" to patient.mobile,
                        "name" to patient.name,
                        "age" to patient.age,
                        "gender" to patient.gender.name,
                        "updatedAtMillis" to patient.updatedAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                patientRef.update(
                    mapOf(
                        "memberUids" to members,
                        "mobile" to patient.mobile,
                        "name" to patient.name,
                        "age" to patient.age,
                        "gender" to patient.gender.name,
                        "updatedAtMillis" to patient.updatedAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val orderPayload = mutableMapOf<String, Any?>(
                "memberUids" to members,
                "sampleId" to order.sampleId,
                "patientId" to order.patientId,
                "patientName" to order.patientName,
                "patientAge" to order.patientAge,
                "patientGender" to order.patientGender.name,
                "patientMobile" to order.patientMobile,
                "doctorId" to order.doctorId,
                "doctorName" to order.doctorName,
                "collectionCenter" to order.collectionCenter,
                "collectionType" to order.collectionType.name,
                "status" to order.status.name,
                "statusTimestampsJson" to LimsJson.timestampMapAdapter.toJson(order.statusTimestamps),
                "selectedTestsJson" to LimsJson.orderedTestsAdapter.toJson(order.selectedTests),
                "subtotal" to order.subtotal,
                "discountType" to order.discountType.name,
                "discountValue" to order.discountValue,
                "netPayable" to order.netPayable,
                "amountPaid" to order.amountPaid,
                "balanceDue" to order.balanceDue,
                "paymentMode" to order.paymentMode.name,
                "createdAtMillis" to order.createdAt,
                "updatedAtMillis" to order.updatedAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            labDocRef.collection("orders").document(order.id).set(orderPayload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "labs/$labId/orders/${order.id}")
            throw e
        }
    }

    override suspend fun updateOrderStatus(orderId: String, newStatus: SampleStatus) {
        val path = "labs/$labId/orders/$orderId"
        try {
            requireUid()
            val ref = labDocRef.collection("orders").document(orderId)
            val snap = ref.get().await()
            val existingTs = LimsJson.timestampMapAdapter.fromJson(snap.getString("statusTimestampsJson") ?: "{}")
                ?.toMutableMap() ?: mutableMapOf()
            val now = System.currentTimeMillis()
            existingTs[newStatus.name] = now
            ref.update(
                mapOf(
                    "status" to newStatus.name,
                    "statusTimestampsJson" to LimsJson.timestampMapAdapter.toJson(existingTs),
                    "updatedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun rejectSample(orderId: String, reason: String) {
        val path = "labs/$labId/orders/$orderId"
        try {
            requireUid()
            val ref = labDocRef.collection("orders").document(orderId)
            val snap = ref.get().await()
            val existingTs = LimsJson.timestampMapAdapter.fromJson(snap.getString("statusTimestampsJson") ?: "{}")
                ?.toMutableMap() ?: mutableMapOf()
            val currentStatus = snap.getString("status") ?: SampleStatus.SAMPLE_COLLECTED.name
            val safeStatus = if (currentStatus == SampleStatus.IN_PROCESS.name) SampleStatus.IN_PROCESS.name else SampleStatus.SAMPLE_COLLECTED.name
            val now = System.currentTimeMillis()
            val cleanReason = reason.trim().ifBlank { "Hemolyzed Sample" }.take(80)
            existingTs["${ClinicalInsightsHelper.REJECT_KEY_PREFIX}$cleanReason"] = now
            ref.update(
                mapOf(
                    "status" to safeStatus,
                    "statusTimestampsJson" to LimsJson.timestampMapAdapter.toJson(existingTs),
                    "updatedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun markSampleRecollected(orderId: String) {
        val path = "labs/$labId/orders/$orderId"
        try {
            requireUid()
            val ref = labDocRef.collection("orders").document(orderId)
            val snap = ref.get().await()
            val existingTs = LimsJson.timestampMapAdapter.fromJson(snap.getString("statusTimestampsJson") ?: "{}")
                ?.toMutableMap() ?: mutableMapOf()
            val now = System.currentTimeMillis()
            existingTs[ClinicalInsightsHelper.RECOLLECTED_KEY] = now
            existingTs[SampleStatus.SAMPLE_COLLECTED.name] = now
            ref.update(
                mapOf(
                    "status" to SampleStatus.SAMPLE_COLLECTED.name,
                    "statusTimestampsJson" to LimsJson.timestampMapAdapter.toJson(existingTs),
                    "updatedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    override suspend fun collectBalancePayment(orderId: String, additionalAmount: Double, mode: PaymentMode) {
        val path = "labs/$labId/orders/$orderId"
        try {
            requireUid()
            val ref = labDocRef.collection("orders").document(orderId)
            val snap = ref.get().await()
            val net = (snap.get("netPayable") as? Number)?.toDouble() ?: 0.0
            val paid = (snap.get("amountPaid") as? Number)?.toDouble() ?: 0.0
            val newPaid = (paid + additionalAmount).coerceAtMost(net)
            val newBalance = (net - newPaid).coerceAtLeast(0.0)
            ref.update(
                mapOf(
                    "amountPaid" to newPaid,
                    "balanceDue" to newBalance,
                    "paymentMode" to mode.name,
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    override suspend fun saveTestResults(
        orderId: String,
        records: List<TestResultRecord>,
        markReportReady: Boolean
    ) {
        try {
            requireUid()
            val members = getMembers()
            records.forEach { rec ->
                val docId = "${orderId}_${rec.testId}"
                val ref = labDocRef.collection("results").document(docId)
                val exists = ref.get().await().exists()
                val pvJson = LimsJson.paramValuesAdapter.toJson(rec.parameterValues)
                if (!exists) {
                    ref.set(
                        mapOf(
                            "memberUids" to members,
                            "orderId" to rec.orderId,
                            "testId" to rec.testId,
                            "testCode" to rec.testCode,
                            "testName" to rec.testName,
                            "parameterValuesJson" to pvJson,
                            "overriddenParams" to rec.overriddenParams,
                            "notes" to rec.notes,
                            "updatedAtMillis" to rec.updatedAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    ref.update(
                        mapOf(
                            "memberUids" to members,
                            "parameterValuesJson" to pvJson,
                            "overriddenParams" to rec.overriddenParams,
                            "notes" to rec.notes,
                            "updatedAtMillis" to rec.updatedAt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val orderRef = labDocRef.collection("orders").document(orderId)
            val orderSnap = orderRef.get().await()
            val currentStatus = enumValues<SampleStatus>().firstOrNull {
                it.name == orderSnap.getString("status")
            } ?: SampleStatus.REGISTERED

            val targetStatus = if (markReportReady) {
                SampleStatus.REPORT_READY
            } else if (currentStatus == SampleStatus.REGISTERED || currentStatus == SampleStatus.SAMPLE_COLLECTED) {
                SampleStatus.IN_PROCESS
            } else {
                currentStatus
            }

            if (targetStatus != currentStatus) {
                updateOrderStatus(orderId, targetStatus)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "labs/$labId/results")
            throw e
        }
    }

    override suspend fun upsertDoctor(doctor: Doctor) {
        val path = "labs/$labId/doctors/${doctor.id}"
        try {
            requireUid()
            val members = getMembers()
            val ref = labDocRef.collection("doctors").document(doctor.id)
            val exists = ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "memberUids" to members,
                        "name" to doctor.name,
                        "degree" to doctor.degree,
                        "clinicOrHospital" to doctor.clinicOrHospital,
                        "phone" to doctor.phone,
                        "commissionType" to doctor.commissionType.name,
                        "commissionValue" to doctor.commissionValue,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "memberUids" to members,
                        "name" to doctor.name,
                        "degree" to doctor.degree,
                        "clinicOrHospital" to doctor.clinicOrHospital,
                        "phone" to doctor.phone,
                        "commissionType" to doctor.commissionType.name,
                        "commissionValue" to doctor.commissionValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    override suspend fun deleteDoctor(doctorId: String) {
        try {
            requireUid()
            labDocRef.collection("doctors").document(doctorId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/doctors/$doctorId")
            throw e
        }
    }

    override suspend fun recordDoctorSettlement(settlement: DoctorSettlement) {
        val path = "labs/$labId/settlements/${settlement.id}"
        try {
            requireUid()
            val members = getMembers()
            labDocRef.collection("settlements").document(settlement.id).set(
                mapOf(
                    "memberUids" to members,
                    "doctorId" to settlement.doctorId,
                    "amount" to settlement.amount,
                    "settledAtMillis" to settlement.settledAt,
                    "note" to settlement.note,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    override suspend fun upsertTest(test: TestDefinition) {
        val path = "labs/$labId/tests/${test.id}"
        try {
            requireUid()
            val members = getMembers()
            val ref = labDocRef.collection("tests").document(test.id)
            val exists = ref.get().await().exists()
            val paramsJson = LimsJson.paramListAdapter.toJson(test.parameters)
            if (!exists) {
                ref.set(
                    mapOf(
                        "memberUids" to members,
                        "code" to test.code,
                        "name" to test.name,
                        "category" to test.category,
                        "tubeType" to test.tubeType.name,
                        "price" to test.price,
                        "packageBundle" to test.isPackage,
                        "includedTestIds" to test.includedTestIds,
                        "parametersJson" to paramsJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "memberUids" to members,
                        "code" to test.code,
                        "name" to test.name,
                        "category" to test.category,
                        "tubeType" to test.tubeType.name,
                        "price" to test.price,
                        "packageBundle" to test.isPackage,
                        "includedTestIds" to test.includedTestIds,
                        "parametersJson" to paramsJson,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    override suspend fun deleteTest(testId: String) {
        try {
            requireUid()
            labDocRef.collection("tests").document(testId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/tests/$testId")
            throw e
        }
    }

    override suspend fun upsertInventoryItem(item: InventoryItem) {
        val path = "labs/$labId/inventory/${item.id}"
        try {
            requireUid()
            val members = getMembers()
            val ref = labDocRef.collection("inventory").document(item.id)
            val exists = ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "memberUids" to members,
                        "name" to item.name,
                        "category" to item.category,
                        "unit" to item.unit,
                        "currentStock" to item.currentStock,
                        "minThreshold" to item.minThreshold,
                        "lastUpdatedMillis" to item.lastUpdated,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "memberUids" to members,
                        "name" to item.name,
                        "category" to item.category,
                        "unit" to item.unit,
                        "currentStock" to item.currentStock,
                        "minThreshold" to item.minThreshold,
                        "lastUpdatedMillis" to item.lastUpdated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    override suspend fun adjustInventoryStock(itemId: String, delta: Int) {
        val path = "labs/$labId/inventory/$itemId"
        try {
            requireUid()
            val ref = labDocRef.collection("inventory").document(itemId)
            val snap = ref.get().await()
            val current = (snap.get("currentStock") as? Number)?.toInt() ?: 0
            val next = (current + delta).coerceAtLeast(0)
            ref.update(
                mapOf(
                    "currentStock" to next,
                    "lastUpdatedMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    override suspend fun deleteInventoryItem(itemId: String) {
        try {
            requireUid()
            labDocRef.collection("inventory").document(itemId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/inventory/$itemId")
            throw e
        }
    }

    override suspend fun upsertExpense(expense: ExpenseRecord) {
        val path = "labs/$labId/expenses/${expense.id}"
        try {
            requireUid()
            val members = getMembers()
            labDocRef.collection("expenses").document(expense.id).set(
                mapOf(
                    "memberUids" to members,
                    "title" to expense.title,
                    "category" to expense.category,
                    "amount" to expense.amount,
                    "paymentMode" to expense.paymentMode.name,
                    "timestampMillis" to expense.timestamp,
                    "notes" to expense.notes,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    override suspend fun deleteExpense(expenseId: String) {
        try {
            requireUid()
            labDocRef.collection("expenses").document(expenseId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/expenses/$expenseId")
            throw e
        }
    }

    suspend fun replaceExpense(oldExpenseId: String, updated: ExpenseRecord) {
        try {
            requireUid()
            deleteExpense(oldExpenseId)
            upsertExpense(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "labs/$labId/expenses/${updated.id}")
            throw e
        }
    }

    suspend fun updateOrderAsAdmin(order: LabOrder) {
        val path = "labs/$labId/orders/${order.id}"
        try {
            requireUid()
            val members = getMembers()
            val payload = mutableMapOf<String, Any?>(
                "memberUids" to members,
                "patientName" to order.patientName,
                "patientAge" to order.patientAge,
                "patientGender" to order.patientGender.name,
                "patientMobile" to order.patientMobile,
                "doctorId" to order.doctorId,
                "doctorName" to order.doctorName,
                "collectionCenter" to order.collectionCenter,
                "collectionType" to order.collectionType.name,
                "status" to order.status.name,
                "statusTimestampsJson" to LimsJson.timestampMapAdapter.toJson(order.statusTimestamps),
                "selectedTestsJson" to LimsJson.orderedTestsAdapter.toJson(order.selectedTests),
                "subtotal" to order.subtotal,
                "discountType" to order.discountType.name,
                "discountValue" to order.discountValue,
                "netPayable" to order.netPayable,
                "amountPaid" to order.amountPaid,
                "balanceDue" to order.balanceDue,
                "paymentMode" to order.paymentMode.name,
                "updatedAtMillis" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            labDocRef.collection("orders").document(order.id).update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun deleteOrder(orderId: String) {
        val path = "labs/$labId/orders/$orderId"
        try {
            requireUid()
            val resSnap = labDocRef.collection("results")
                .whereArrayContains("memberUids", currentUserId)
                .get()
                .await()
            resSnap.documents
                .filter { it.getString("orderId") == orderId }
                .forEach { it.reference.delete().await() }
            labDocRef.collection("orders").document(orderId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun upsertPatient(patient: PatientRecord) {
        val path = "labs/$labId/patients/${patient.id}"
        try {
            requireUid()
            val members = getMembers()
            val ref = labDocRef.collection("patients").document(patient.id)
            val exists = ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "memberUids" to members,
                        "mobile" to patient.mobile,
                        "name" to patient.name,
                        "age" to patient.age,
                        "gender" to patient.gender.name,
                        "updatedAtMillis" to patient.updatedAt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "memberUids" to members,
                        "mobile" to patient.mobile,
                        "name" to patient.name,
                        "age" to patient.age,
                        "gender" to patient.gender.name,
                        "updatedAtMillis" to patient.updatedAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deletePatient(patientId: String) {
        try {
            requireUid()
            labDocRef.collection("patients").document(patientId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/patients/$patientId")
            throw e
        }
    }

    suspend fun deleteDoctorSettlement(settlementId: String) {
        try {
            requireUid()
            labDocRef.collection("settlements").document(settlementId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId/settlements/$settlementId")
            throw e
        }
    }

    // Staff & Role Management
    suspend fun inviteStaffMember(email: String, role: StaffRole, labName: String): Result<Unit> {
        val inviteId = "inv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val cleanEmail = email.trim().lowercase()
        return try {
            val uid = requireUid()
            db.collection("lab_invites").document(inviteId).set(
                mapOf(
                    "labId" to labId,
                    "labName" to labName,
                    "inviteEmail" to cleanEmail,
                    "role" to role.name,
                    "invitedByUid" to uid,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "lab_invites/$inviteId")
            Result.failure(e)
        }
    }

    suspend fun updateStaffRole(staffUid: String, newRole: StaffRole, active: Boolean): Result<Unit> {
        val path = "labs/$labId/staff/$staffUid"
        return try {
            requireUid()
            val members = getMembers()
            labDocRef.collection("staff").document(staffUid).update(
                mapOf(
                    "role" to newRole.name,
                    "active" to active,
                    "memberUids" to members,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeInvite(inviteId: String): Result<Unit> {
        return try {
            requireUid()
            db.collection("lab_invites").document(inviteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "lab_invites/$inviteId")
            Result.failure(e)
        }
    }

    suspend fun syncMemberUidsAcrossLab(): Result<Unit> {
        return try {
            requireUid()
            val members = getMembers()
            val collections = listOf("staff", "doctors", "tests", "patients", "orders", "results", "inventory")
            collections.forEach { col ->
                val snap = labDocRef.collection(col)
                    .whereArrayContains("memberUids", currentUserId)
                    .get()
                    .await()
                val batch = db.batch()
                var count = 0
                snap.documents.forEach { doc ->
                    val current = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (current.toSet() != members.toSet()) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to members,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        count++
                    }
                }
                if (count > 0) batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "labs/$labId")
            Result.failure(e)
        }
    }

    override suspend fun loadDemoData() {
        try {
            requireUid()
            val bundle = DefaultLabCatalog.buildDemoBundle()
            bundle.doctors.forEach { upsertDoctor(it) }
            bundle.patients.forEach { p ->
                val members = getMembers()
                val ref = labDocRef.collection("patients").document(p.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "memberUids" to members,
                            "mobile" to p.mobile,
                            "name" to p.name,
                            "age" to p.age,
                            "gender" to p.gender.name,
                            "updatedAtMillis" to p.updatedAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            bundle.orders.forEach { o ->
                val p = bundle.patients.firstOrNull { it.id == o.patientId }
                    ?: PatientRecord(o.patientId, o.patientMobile, o.patientName, o.patientAge, o.patientGender, o.createdAt)
                createOrder(o, p)
            }
            bundle.results.groupBy { it.orderId }.forEach { (orderId, recs) ->
                saveTestResults(orderId, recs, markReportReady = false)
            }
            bundle.settlements.forEach { recordDoctorSettlement(it) }
            bundle.inventory.forEach { upsertInventoryItem(it) }
            bundle.expenses.forEach { upsertExpense(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "labs/$labId")
            throw e
        }
    }

    override suspend fun clearAllTransactionalData() {
        try {
            requireUid()
            val cols = listOf("results", "orders", "patients", "settlements", "expenses")
            cols.forEach { col ->
                val snap = labDocRef.collection(col)
                    .whereArrayContains("memberUids", currentUserId)
                    .get()
                    .await()
                snap.documents.forEach { it.reference.delete().await() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "labs/$labId")
            throw e
        }
    }

    override suspend fun exportBackupJson(): String {
        val payload = LimsBackupPayload(
            exportedAt = System.currentTimeMillis(),
            settings = settings.first(),
            doctors = doctors.first(),
            doctorSettlements = settlements.first(),
            tests = tests.first(),
            patients = patients.first(),
            orders = orders.first(),
            results = results.first(),
            inventory = inventory.first(),
            expenses = expenses.first()
        )
        return LimsJson.backupAdapter.toJson(payload)
    }

    override suspend fun importBackupJson(json: String): Result<Unit> = runCatching {
        requireUid()
        val payload = LimsJson.backupAdapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid backup JSON format")
        updateSettings(payload.settings)
        payload.tests.forEach { upsertTest(it) }
        payload.doctors.forEach { upsertDoctor(it) }
        payload.orders.forEach { o ->
            val p = payload.patients.firstOrNull { it.id == o.patientId }
                ?: PatientRecord(o.patientId, o.patientMobile, o.patientName, o.patientAge, o.patientGender, o.createdAt)
            createOrder(o, p)
        }
        payload.results.groupBy { it.orderId }.forEach { (orderId, recs) ->
            saveTestResults(orderId, recs, markReportReady = false)
        }
        payload.doctorSettlements.forEach { recordDoctorSettlement(it) }
        payload.inventory.forEach { upsertInventoryItem(it) }
        payload.expenses.forEach { upsertExpense(it) }
    }
}

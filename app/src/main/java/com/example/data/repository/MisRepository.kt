package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.model.AiCommentary
import com.example.data.model.AppThemeMode
import com.example.data.model.ClosingPeriod
import com.example.data.model.CurrencyCode
import com.example.data.model.DisplayScale
import com.example.data.model.GlMapping
import com.example.data.model.MisException
import com.example.data.model.MisProject
import com.example.data.model.TbUpload
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceSettings
import com.example.data.seed.SampleOmanPortfolio
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private val Context.misDataStore: DataStore<Preferences> by preferencesDataStore(name = "realestate360_prefs")

class MisRepository private constructor(
    private val context: Context,
    dbProvider: () -> FirebaseFirestore,
    authProvider: () -> FirebaseAuth
) {
    constructor(
        db: FirebaseFirestore,
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ) : this(
        context = context.applicationContext,
        dbProvider = { db },
        authProvider = { auth }
    )

    constructor(context: Context) : this(
        context = context.applicationContext,
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        authProvider = { Firebase.auth }
    )

    private val db: FirebaseFirestore by lazy(dbProvider)
    private val auth: FirebaseAuth by lazy(authProvider)
    private val dataStore by lazy { context.applicationContext.misDataStore }

    private object PrefKeys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DISPLAY_SCALE = stringPreferencesKey("display_scale")
        val CONFIDENTIAL_MODE = booleanPreferencesKey("confidential_mode")
    }

    val localThemeFlow: Flow<AppThemeMode> = flow {
        emitAll(
            dataStore.data.map { prefs ->
                AppThemeMode.safeValueOf(prefs[PrefKeys.THEME_ID])
            }
        )
    }.flowOn(Dispatchers.IO)

    suspend fun warmUp(): AppThemeMode = withContext(Dispatchers.IO) {
        // Warm up Auth, Firestore instance, and local theme preference off the main thread
        runCatching { auth.currentUser }
        runCatching { db }
        runCatching { localThemeFlow.first() }.getOrDefault(AppThemeMode.EXECUTIVE_NAVY_GOLD)
    }

    suspend fun saveLocalTheme(themeMode: AppThemeMode) = withContext(Dispatchers.IO) {
        dataStore.edit { it[PrefKeys.THEME_ID] = themeMode.name }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeSettings(userId: String): Flow<WorkspaceSettings> = flow {
        require(userId.isNotBlank())
        val docRef = userDoc(userId).collection("config").document("settings")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        WorkspaceSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: WorkspaceSettings(userId = userId)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeProjects(userId: String): Flow<List<MisProject>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("projects")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MisProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.code }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeGlMappings(userId: String): Flow<List<GlMapping>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("gl_mappings")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GlMapping::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.glCode }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeTbUploads(userId: String): Flow<List<TbUpload>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("tb_uploads")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TbUpload::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.reportingPeriod }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeExceptions(userId: String): Flow<List<MisException>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("exceptions")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MisException::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<MisException> {
                        when (it.severity) {
                            "RED" -> 0
                            "AMBER" -> 1
                            else -> 2
                        }
                    }.thenByDescending { it.financialImpactOmr })
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeClosingPeriods(userId: String): Flow<List<ClosingPeriod>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("closing_periods")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClosingPeriod::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.periodCode }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    fun observeAiCommentaries(userId: String): Flow<List<AiCommentary>> = flow {
        require(userId.isNotBlank())
        val colRef = userDoc(userId).collection("ai_commentary")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiCommentary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, userId)
                }
        )
    }.flowOn(Dispatchers.IO)

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun ensureSeededIfEmpty(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val settingsRef = userDoc(userId).collection("config").document("settings")
        try {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val existingSettings = settingsRef.get().await()
            if (existingSettings.exists()) {
                val loadedTheme = AppThemeMode.safeValueOf(existingSettings.getString("themeId"))
                saveLocalTheme(loadedTheme)
                return@withContext Result.success(Unit)
            }
            seedSampleDataset(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, settingsRef.path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleDataset(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val rootPath = "users/$userId"
        try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val settingsRef = userDoc(uid).collection("config").document("settings")
            batch.set(
                settingsRef,
                mapOf(
                    "userId" to uid,
                    "themeId" to AppThemeMode.EXECUTIVE_NAVY_GOLD.name,
                    "currencyCode" to CurrencyCode.OMR.name,
                    "displayScale" to DisplayScale.MILLIONS.name,
                    "activePeriod" to "2026-11",
                    "confidentialMode" to false,
                    "sampleDataLoaded" to true,
                    "activeRole" to UserRole.CFO.name,
                    "minLiquidityThresholdM" to 6.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            SampleOmanPortfolio.seedProjects(uid).forEach { (docId, p) ->
                batch.set(
                    userDoc(uid).collection("projects").document(docId),
                    mapOf(
                        "userId" to uid,
                        "code" to p.code,
                        "name" to p.name,
                        "entityName" to p.entityName,
                        "propertyType" to p.propertyType,
                        "projectStatus" to p.projectStatus,
                        "gdvOmr" to p.gdvOmr,
                        "contractedSalesOmr" to p.contractedSalesOmr,
                        "collectionsOmr" to p.collectionsOmr,
                        "overdueReceivablesOmr" to p.overdueReceivablesOmr,
                        "approvedBudgetOmr" to p.approvedBudgetOmr,
                        "actualIncurredCostOmr" to p.actualIncurredCostOmr,
                        "committedCostOmr" to p.committedCostOmr,
                        "estimatedCostToCompleteOmr" to p.estimatedCostToCompleteOmr,
                        "physicalProgressPct" to p.physicalProgressPct,
                        "plannedProgressPct" to p.plannedProgressPct,
                        "certifiedProgressPct" to p.certifiedProgressPct,
                        "totalUnits" to p.totalUnits,
                        "soldUnits" to p.soldUnits,
                        "reservedUnits" to p.reservedUnits,
                        "availableUnits" to p.availableUnits,
                        "netSaleableAreaSqm" to p.netSaleableAreaSqm,
                        "debtDrawnOmr" to p.debtDrawnOmr,
                        "facilityLimitOmr" to p.facilityLimitOmr,
                        "dscr" to p.dscr,
                        "delayMonths" to p.delayMonths,
                        "riskRating" to p.riskRating,
                        "expectedHandover" to p.expectedHandover,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            SampleOmanPortfolio.seedGlMappings(uid).forEach { (docId, m) ->
                batch.set(
                    userDoc(uid).collection("gl_mappings").document(docId),
                    mapOf(
                        "userId" to uid,
                        "glCode" to m.glCode,
                        "accountName" to m.accountName,
                        "statementSection" to m.statementSection,
                        "projectCode" to m.projectCode,
                        "allocationRule" to m.allocationRule,
                        "mappingVersion" to m.mappingVersion,
                        "approved" to m.approved,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            SampleOmanPortfolio.seedTbUploads(uid).forEach { (docId, t) ->
                batch.set(
                    userDoc(uid).collection("tb_uploads").document(docId),
                    mapOf(
                        "userId" to uid,
                        "fileName" to t.fileName,
                        "reportingPeriod" to t.reportingPeriod,
                        "entityCode" to t.entityCode,
                        "rowCount" to t.rowCount,
                        "totalDebitOmr" to t.totalDebitOmr,
                        "totalCreditOmr" to t.totalCreditOmr,
                        "unmappedCount" to t.unmappedCount,
                        "balanced" to t.balanced,
                        "status" to t.status,
                        "notes" to t.notes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            SampleOmanPortfolio.seedExceptions(uid).forEach { (docId, ex) ->
                batch.set(
                    userDoc(uid).collection("exceptions").document(docId),
                    mapOf(
                        "userId" to uid,
                        "title" to ex.title,
                        "projectName" to ex.projectName,
                        "category" to ex.category,
                        "severity" to ex.severity,
                        "financialImpactOmr" to ex.financialImpactOmr,
                        "description" to ex.description,
                        "owner" to ex.owner,
                        "mitigationAction" to ex.mitigationAction,
                        "resolutionStatus" to ex.resolutionStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            SampleOmanPortfolio.seedClosingPeriods(uid).forEach { (docId, cp) ->
                batch.set(
                    userDoc(uid).collection("closing_periods").document(docId),
                    mapOf(
                        "userId" to uid,
                        "periodCode" to cp.periodCode,
                        "periodLabel" to cp.periodLabel,
                        "workflowStatus" to cp.workflowStatus,
                        "completedSteps" to cp.completedSteps,
                        "totalSteps" to cp.totalSteps,
                        "controllerReviewer" to cp.controllerReviewer,
                        "cfoApprover" to cp.cfoApprover,
                        "auditNote" to cp.auditNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            saveLocalTheme(AppThemeMode.EXECUTIVE_NAVY_GOLD)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rootPath)
            Result.failure(e)
        }
    }

    suspend fun clearSampleData(userId: String): Result<Unit> {
        val rootPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val collections = listOf("projects", "gl_mappings", "tb_uploads", "exceptions", "closing_periods")
            val batch = db.batch()
            for (col in collections) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.forEach { batch.delete(it.reference) }
            }
            val settingsRef = userDoc(uid).collection("config").document("settings")
            batch.update(
                settingsRef,
                mapOf("sampleDataLoaded" to false, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, rootPath)
            Result.failure(e)
        }
    }

    suspend fun updateSettingsFields(
        userId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("config").document("settings")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = updates.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(payload).await()
            (updates["themeId"] as? String)?.let {
                saveLocalTheme(AppThemeMode.safeValueOf(it))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveTbUploadAndMappings(
        userId: String,
        upload: TbUpload,
        newUnmappedGlCodes: List<Pair<String, String>>
    ): Result<Unit> {
        val uploadPath = "users/$userId/tb_uploads"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val docRef = userDoc(uid).collection("tb_uploads").document()
            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "fileName" to upload.fileName.take(160),
                    "reportingPeriod" to upload.reportingPeriod.take(20),
                    "entityCode" to upload.entityCode.take(40),
                    "rowCount" to upload.rowCount,
                    "totalDebitOmr" to upload.totalDebitOmr,
                    "totalCreditOmr" to upload.totalCreditOmr,
                    "unmappedCount" to upload.unmappedCount,
                    "balanced" to upload.balanced,
                    "status" to upload.status,
                    "notes" to upload.notes.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            newUnmappedGlCodes.forEach { (glCode, desc) ->
                val safeId = "gl_${glCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")}".take(64)
                val mapRef = userDoc(uid).collection("gl_mappings").document(safeId)
                batch.set(
                    mapRef,
                    mapOf(
                        "userId" to uid,
                        "glCode" to glCode.take(32),
                        "accountName" to desc.take(120),
                        "statementSection" to "PL_OPEX",
                        "projectCode" to "CONSOL",
                        "allocationRule" to "Pending Review",
                        "mappingVersion" to 1L,
                        "approved" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, uploadPath)
            Result.failure(e)
        }
    }

    suspend fun approveGlMapping(
        userId: String,
        mappingId: String,
        statementSection: String,
        projectCode: String,
        currentVersion: Long
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("gl_mappings").document(mappingId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(mappingId.isNotBlank())
            docRef.update(
                mapOf(
                    "statementSection" to statementSection,
                    "projectCode" to projectCode.take(32),
                    "mappingVersion" to (currentVersion + 1L),
                    "approved" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateExceptionStatus(
        userId: String,
        exceptionId: String,
        newStatus: String,
        mitigationAction: String
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("exceptions").document(exceptionId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf(
                    "resolutionStatus" to newStatus,
                    "mitigationAction" to mitigationAction.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateClosingPeriodWorkflow(
        userId: String,
        periodId: String,
        workflowStatus: String,
        completedSteps: Long,
        auditNote: String
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("closing_periods").document(periodId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf(
                    "workflowStatus" to workflowStatus,
                    "completedSteps" to completedSteps.coerceIn(0L, 17L),
                    "auditNote" to auditNote.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAiCommentary(
        userId: String,
        periodCode: String,
        title: String,
        promptText: String,
        commentaryBody: String
    ): Result<Unit> {
        val colRef = userDoc(userId).collection("ai_commentary")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "periodCode" to periodCode.take(20),
                    "title" to title.take(140),
                    "promptText" to promptText.take(1000),
                    "commentaryBody" to commentaryBody.take(8000),
                    "editedNotes" to "",
                    "approvalStatus" to "DRAFT",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAiCommentaryApproval(
        userId: String,
        commentaryId: String,
        editedNotes: String,
        approvalStatus: String
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("ai_commentary").document(commentaryId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf(
                    "editedNotes" to editedNotes.take(2000),
                    "approvalStatus" to approvalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProjectMetrics(
        userId: String,
        projectId: String,
        fields: Map<String, Any>
    ): Result<Unit> = batchUpdateProjects(userId, mapOf(projectId to fields))

    suspend fun batchUpdateProjects(
        userId: String,
        updatesByProjectId: Map<String, Map<String, Any>>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (updatesByProjectId.isEmpty()) return@withContext Result.success(Unit)
        val rootPath = "users/$userId/projects"
        try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val allowedKeys = setOf(
                "contractedSalesOmr", "collectionsOmr", "overdueReceivablesOmr",
                "actualIncurredCostOmr", "committedCostOmr", "estimatedCostToCompleteOmr",
                "physicalProgressPct", "plannedProgressPct", "certifiedProgressPct",
                "soldUnits", "reservedUnits", "availableUnits",
                "debtDrawnOmr", "dscr", "delayMonths", "riskRating"
            )
            updatesByProjectId.forEach { (projectId, fields) ->
                val clean = fields.filterKeys { it in allowedKeys }.toMutableMap()
                if (clean.isNotEmpty()) {
                    clean["updatedAt"] = FieldValue.serverTimestamp()
                    batch.update(userDoc(uid).collection("projects").document(projectId), clean)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, rootPath)
            Result.failure(e)
        }
    }
}

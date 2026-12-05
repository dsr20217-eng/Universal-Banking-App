package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.CoreLensRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class CoreLensFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(prefix: String, rawId: Long): String {
        return "${prefix}_$rawId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    }

    fun observeProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRelays(userId: String): Flow<List<CloudRelayEndpoint>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/relayEndpoints"
        emitAll(
            db.collection("users").document(uid).collection("relayEndpoints")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudRelayEndpoint::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeWatchAddresses(userId: String): Flow<List<CloudWatchAddress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/watchAddresses"
        emitAll(
            db.collection("users").document(uid).collection("watchAddresses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudWatchAddress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAlgoFlows(userId: String): Flow<List<CloudAlgoFlow>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/algoFlows"
        emitAll(
            db.collection("users").document(uid).collection("algoFlows")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAlgoFlow::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDispatchLogs(userId: String): Flow<List<CloudDispatchLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/dispatchLogs"
        emitAll(
            db.collection("users").document(uid).collection("dispatchLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudDispatchLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAiInsights(userId: String): Flow<List<CloudAiInsight>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/aiInsights"
        emitAll(
            db.collection("users").document(uid).collection("aiInsights")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAiInsight::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomConnectors(userId: String): Flow<List<CloudCustomConnector>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/customConnectors"
        emitAll(
            db.collection("users").document(uid).collection("customConnectors")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudCustomConnector::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        preferredFiat: String,
        activeEnvironmentId: String
    ): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch." }
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "CoreLens Operator").take(80)
            val safeEmail = (user.email?.takeIf { it.length >= 3 } ?: "$uid@corelens.local").take(200)
            val safeFiat = preferredFiat.ifBlank { "USD" }.take(8)
            val safeEnv = activeEnvironmentId.ifBlank { "mainnet_local" }.take(64)

            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "preferredFiat" to safeFiat,
                        "activeEnvironmentId" to safeEnv,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "preferredFiat" to safeFiat,
                        "activeEnvironmentId" to safeEnv,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun syncAllFromLocal(userId: String, localRepository: CoreLensRepository): Result<Int> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val userDoc = db.collection("users").document(uid)
            var syncedCount = 0

            val relays = localRepository.getRelaysSnapshot()
            for (relay in relays) {
                val docId = sanitizeDocId("relay", relay.id)
                val ref = userDoc.collection("relayEndpoints").document(docId)
                currentPath = ref.path
                val protocol = when (relay.protocolType.uppercase()) {
                    "JSON_RPC", "REST_GET", "REST_POST", "WEBHOOK" -> relay.protocolType.uppercase()
                    else -> "REST_GET"
                }
                val fields = mapOf(
                    "name" to relay.name.ifBlank { "Relay" }.take(120),
                    "chainName" to relay.chainName.ifBlank { "Multi-Chain" }.take(64),
                    "ticker" to relay.ticker.ifBlank { "RPC" }.take(16),
                    "protocolType" to protocol,
                    "endpointUrl" to relay.endpointUrl.ifBlank { "https://mempool.space/api" }.take(500),
                    "probeMethod" to relay.probeMethod.ifBlank { "GET /" }.take(120),
                    "lastStatus" to relay.lastStatus.ifBlank { "Untested" }.take(80),
                    "latencyMs" to (relay.lastLatencyMs ?: 0L).coerceIn(0L, 600_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ref.get().await().exists()) {
                    ref.update(fields).await()
                } else {
                    ref.set(
                        fields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedCount++
            }

            val addresses = localRepository.getWatchAddressesSnapshot()
            for (addr in addresses) {
                val docId = sanitizeDocId("addr", addr.id)
                val ref = userDoc.collection("watchAddresses").document(docId)
                currentPath = ref.path
                val fields = mapOf(
                    "label" to addr.label.ifBlank { "Watch Address" }.take(100),
                    "chainName" to addr.chainName.ifBlank { "Bitcoin" }.take(64),
                    "ticker" to addr.ticker.ifBlank { "BTC" }.take(16),
                    "address" to addr.address.ifBlank { "bc1q_unknown" }.take(200),
                    "formatClassification" to addr.formatClassification.ifBlank { "Standard" }.take(80),
                    "confirmedSatoshis" to addr.confirmedSatoshis.coerceAtLeast(0L),
                    "txCount" to addr.txCount.coerceAtLeast(0).toLong(),
                    "notes" to addr.notes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ref.get().await().exists()) {
                    ref.update(fields).await()
                } else {
                    ref.set(
                        fields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedCount++
            }

            val flows = localRepository.getAlgoFlowsSnapshot()
            for (flowItem in flows) {
                val docId = sanitizeDocId("flow", flowItem.id)
                val ref = userDoc.collection("algoFlows").document(docId)
                currentPath = ref.path
                val category = when (flowItem.category.uppercase()) {
                    "ORACLE", "WATCHLIST", "RELAY", "HYBRID" -> flowItem.category.uppercase()
                    else -> "HYBRID"
                }
                val trigger = when (flowItem.triggerMode.uppercase()) {
                    "MANUAL", "AUTO_60S", "AUTO_300S" -> flowItem.triggerMode.uppercase()
                    else -> "MANUAL"
                }
                val fields = mapOf(
                    "name" to flowItem.name.ifBlank { "AlgoFlow" }.take(120),
                    "description" to flowItem.description.take(600),
                    "category" to category,
                    "stepsCsv" to flowItem.stepsCsv.ifBlank { "FETCH_ORACLE" }.take(400),
                    "mathFormula" to flowItem.mathFormula.take(300),
                    "triggerMode" to trigger,
                    "enabled" to flowItem.isEnabled,
                    "lastRunStatus" to flowItem.lastRunStatus.ifBlank { "Idle" }.take(80),
                    "executionCount" to flowItem.executionCount.coerceAtLeast(0).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ref.get().await().exists()) {
                    ref.update(fields).await()
                } else {
                    ref.set(
                        fields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedCount++
            }

            val connectors = localRepository.getCustomConnectorsSnapshot()
            for (connector in connectors) {
                val docId = sanitizeDocId("conn", connector.id)
                val ref = userDoc.collection("customConnectors").document(docId)
                currentPath = ref.path
                val safeType = when (connector.connectorType.uppercase()) {
                    "WALLET", "WEBHOOK", "RPC_SERVER", "DAPP", "API_SERVICE" -> connector.connectorType.uppercase()
                    else -> "API_SERVICE"
                }
                val fields = mapOf(
                    "name" to connector.name.ifBlank { "Connector" }.take(120),
                    "connectorType" to safeType,
                    "endpointOrAddress" to connector.endpointOrAddress.ifBlank { "unconfigured" }.take(500),
                    "authHeaderName" to connector.authHeaderName.take(80),
                    "chainOrNetwork" to connector.chainOrNetwork.ifBlank { "Multi-Chain" }.take(64),
                    "statusLabel" to connector.statusLabel.ifBlank { "Linked" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (ref.get().await().exists()) {
                    ref.update(fields).await()
                } else {
                    ref.set(
                        fields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncedCount++
            }

            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun logDispatchToCloud(
        userId: String,
        boxType: String,
        subject: String,
        recipientEmail: String,
        targetWebhookUrl: String,
        status: String,
        httpStatusCode: Int
    ): Result<Unit> {
        var docPath = "users/$userId/dispatchLogs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val ref = db.collection("users").document(uid).collection("dispatchLogs").document()
            docPath = ref.path
            val safeBox = if (boxType == "INBOX") "INBOX" else "OUTBOX"
            val safeStatus = when (status.uppercase()) {
                "DRAFT", "SENT_EMAIL", "DELIVERED_WEBHOOK", "WEBHOOK_RESPONSE", "ALGOFLOW_LOG", "FAILED" -> status.uppercase()
                else -> "SENT_EMAIL"
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "boxType" to safeBox,
                    "subject" to subject.ifBlank { "CoreLens Dispatch" }.take(160),
                    "recipientEmail" to recipientEmail.take(200),
                    "targetWebhookUrl" to targetWebhookUrl.take(500),
                    "status" to safeStatus,
                    "httpStatusCode" to httpStatusCode.coerceIn(0, 599).toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAiInsight(
        userId: String,
        topic: String,
        promptSummary: String,
        modelName: String,
        responseMarkdown: String
    ): Result<Unit> {
        var docPath = "users/$userId/aiInsights"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val ref = db.collection("users").document(uid).collection("aiInsights").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "topic" to topic.ifBlank { "CoreLens AI Diagnostic" }.take(120),
                    "promptSummary" to promptSummary.ifBlank { "Telemetry & integration audit" }.take(400),
                    "modelName" to modelName.ifBlank { "gemini-4-hydrogen" }.take(64),
                    "responseMarkdown" to responseMarkdown.ifBlank { "No content" }.take(12_000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAiInsight(userId: String, insightId: String): Result<Unit> {
        val docPath = "users/$userId/aiInsights/$insightId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(insightId.isNotBlank()) { "Insight ID must not be blank" }
            db.collection("users").document(uid)
                .collection("aiInsights").document(insightId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomConnector(userId: String, connectorDocId: String): Result<Unit> {
        val docPath = "users/$userId/customConnectors/$connectorDocId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(connectorDocId.isNotBlank()) { "Connector ID must not be blank" }
            db.collection("users").document(uid)
                .collection("customConnectors").document(connectorDocId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}

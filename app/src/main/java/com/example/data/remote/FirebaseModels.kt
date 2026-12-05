package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredFiat: String = "USD",
    val activeEnvironmentId: String = "mainnet_local",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRelayEndpoint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val chainName: String = "",
    val ticker: String = "",
    val protocolType: String = "REST_GET",
    val endpointUrl: String = "",
    val probeMethod: String = "",
    val lastStatus: String = "Untested",
    val latencyMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWatchAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val chainName: String = "",
    val ticker: String = "",
    val address: String = "",
    val formatClassification: String = "",
    val confirmedSatoshis: Long = 0L,
    val txCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAlgoFlow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "ORACLE",
    val stepsCsv: String = "",
    val mathFormula: String = "",
    val triggerMode: String = "MANUAL",
    val enabled: Boolean = true,
    val lastRunStatus: String = "Idle",
    val executionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDispatchLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val boxType: String = "OUTBOX",
    val subject: String = "",
    val recipientEmail: String = "",
    val targetWebhookUrl: String = "",
    val status: String = "SENT_EMAIL",
    val httpStatusCode: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAiInsight(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val promptSummary: String = "",
    val modelName: String = "gemini-4-hydrogen",
    val responseMarkdown: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCustomConnector(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val connectorType: String = "WALLET",
    val endpointOrAddress: String = "",
    val authHeaderName: String = "",
    val chainOrNetwork: String = "Multi-Chain",
    val statusLabel: String = "Linked",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

package com.example.core

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Redacts sensitive clinical, laboratory, medication, or raw PII fragments from exception messages
 * before writing diagnostics to Logcat.
 */
fun redactSensitiveMedicalText(raw: String): String {
    if (raw.isBlank()) return raw
    val emailPattern = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    val medicalFieldPattern = Regex(
        "(?i)(labResultsSummary|dermatologistDiagnosis|medicalContext|prescribedMedications|confirmedDeficiencies|ferritin|minoxidil|finasteride)\\s*[:=]\\s*[^,;}\\]]+"
    )
    return raw
        .replace(medicalFieldPattern) { match ->
            val key = match.value.substringBefore(":").substringBefore("=").trim()
            if (emailPattern.containsMatchIn(match.value)) {
                "$key=[REDACTED_CLINICAL_DATA] ([REDACTED_EMAIL])"
            } else {
                "$key=[REDACTED_CLINICAL_DATA]"
            }
        }
        .replace(emailPattern, "[REDACTED_EMAIL]")
}

/**
 * Masks an email address (`p***u@gmail.com`) for privacy-safe diagnostic logging.
 */
fun maskEmailForLogs(email: String?): String? {
    if (email.isNullOrBlank()) return null
    val parts = email.split("@")
    if (parts.size != 2) return "[REDACTED_EMAIL]"
    val local = parts[0]
    val domain = parts[1]
    val maskedLocal = when {
        local.length <= 2 -> "${local.first()}***"
        else -> "${local.first()}***${local.last()}"
    }
    return "$maskedLocal@$domain"
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try {
        FirebaseAuth.getInstance()
    } catch (_: Exception) {
        null
    }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", maskEmailForLogs(provider.email))
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", maskEmailForLogs(currentUser?.email))
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val sanitizedMessage = redactSensitiveMedicalText(rootError.message ?: rootError.toString())

    val errorInfoJson = JSONObject().apply {
        put("error", sanitizedMessage)
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

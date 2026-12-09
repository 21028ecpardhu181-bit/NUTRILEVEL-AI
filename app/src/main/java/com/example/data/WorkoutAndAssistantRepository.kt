package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.AssistantChatMessage
import com.example.domain.BodyMetricLog
import com.example.domain.EvaluatedQuestMission
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.QuestHistoryRecord
import com.example.domain.QuestPeriodType
import com.example.domain.QuestStatus
import com.example.domain.RpgGamificationEngine
import com.example.domain.RpgQuestCode
import com.example.domain.SmartGroceryItem
import com.example.domain.WorkoutSessionLog
import com.example.domain.XpSource
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class WorkoutAndAssistantRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance(Locale.US)
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    fun observeWorkoutLogs(userId: String): Flow<List<WorkoutSessionLog>> =
        db.collection("users").document(userId)
            .collection("workout_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(90)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkoutSessionLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeBodyMetrics(userId: String): Flow<List<BodyMetricLog>> =
        db.collection("users").document(userId)
            .collection("body_metrics")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(90)
            .snapshots()
            .map { snap ->
                snap.toObjects(BodyMetricLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeAssistantMessages(userId: String): Flow<List<AssistantChatMessage>> =
        db.collection("users").document(userId)
            .collection("assistant_messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.toObjects(AssistantChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeQuestHistory(userId: String): Flow<List<QuestHistoryRecord>> =
        db.collection("users").document(userId)
            .collection("quest_history")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuestHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeGroceryItems(userId: String): Flow<List<SmartGroceryItem>> =
        db.collection("users").document(userId)
            .collection("grocery_items")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(SmartGroceryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeNotificationPreferences(userId: String): Flow<NotificationPreferencesDoc> =
        db.collection("users").document(userId)
            .collection("health_profile")
            .document("notifications")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(NotificationPreferencesDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: NotificationPreferencesDoc(userId = userId)
                } else {
                    NotificationPreferencesDoc(userId = userId)
                }
            }

    /**
     * Claims verified XP for a completed Daily Quest or Weekly Challenge.
     * Enforces:
     * 1. Activity verification (`mission.isActivityVerified == true`)
     * 2. Health safety guardrails (`mission.healthyGuardrailPassed == true`)
     * 3. Deterministic anti-duplication document IDs (`{periodKey}_{questCode}` and `qxp_{periodKey}_{questCode}`)
     */
    suspend fun claimVerifiedQuestMission(
        userId: String,
        mission: EvaluatedQuestMission
    ): Result<Int> {
        val recordId = RpgGamificationEngine.deterministicRecordId(mission.periodKey, mission.code)
        val xpEventId = RpgGamificationEngine.deterministicXpEventId(mission.periodKey, mission.code)
        val path = "users/$userId/quest_history/$recordId"

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            if (!mission.isActivityVerified) {
                return Result.failure(IllegalStateException("Mission activity has not been verified yet."))
            }
            if (!mission.healthyGuardrailPassed) {
                return Result.failure(
                    IllegalStateException(
                        mission.guardrailWarning ?: "Health safety guardrail blocked XP claim."
                    )
                )
            }

            val userRef = db.collection("users").document(uid)
            val questRef = userRef.collection("quest_history").document(recordId)
            val existingSnap = questRef.get().await()
            if (existingSnap.exists()) {
                return Result.failure(
                    IllegalStateException("Duplicate XP prevented: ${mission.code.title} was already recorded for ${mission.periodKey}.")
                )
            }

            val xpAward = mission.xpReward
            val record = QuestHistoryRecord(
                id = recordId,
                userId = uid,
                periodKey = mission.periodKey,
                questCode = mission.code.name,
                questTitle = mission.code.title,
                periodType = mission.code.periodType.name,
                status = QuestStatus.COMPLETED.name,
                xpAwarded = xpAward,
                attributeTarget = mission.code.attribute.name,
                verifiedActivitySummary = mission.verifiedSummary,
                healthyGuardrailPassed = true,
                completedAtEpochMs = System.currentTimeMillis()
            )

            val xpSource = if (mission.code.periodType == QuestPeriodType.WEEKLY) {
                XpSource.WEEKLY_CHALLENGE_CLEAR
            } else {
                XpSource.DAILY_QUEST_CLEAR
            }

            val batch = db.batch()
            batch.set(questRef, record.toCreateMap(uid))
            batch.update(
                userRef,
                mapOf(
                    "totalXp" to FieldValue.increment(xpAward.toLong()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("xp_events").document(xpEventId),
                mapOf(
                    "userId" to uid,
                    "source" to xpSource.name,
                    "title" to "${mission.code.title} (${mission.periodKey})",
                    "xpDelta" to xpAward,
                    "dateKey" to currentDateKey(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(xpAward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Records a legitimate missed-task / scheduled rest-day state (`status = MISSED`, `xpAwarded = 0`)
     * so users are never pressured into unhealthy overtraining or fake logging.
     */
    suspend fun markQuestMissionMissed(
        userId: String,
        code: RpgQuestCode,
        periodKey: String,
        missedReason: String
    ): Result<Unit> {
        val recordId = RpgGamificationEngine.deterministicRecordId(periodKey, code)
        val path = "users/$userId/quest_history/$recordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val questRef = db.collection("users").document(uid)
                .collection("quest_history").document(recordId)
            val existingSnap = questRef.get().await()
            if (existingSnap.exists()) {
                return Result.failure(IllegalStateException("This mission is already recorded for $periodKey."))
            }

            val record = QuestHistoryRecord(
                id = recordId,
                userId = uid,
                periodKey = periodKey,
                questCode = code.name,
                questTitle = code.title,
                periodType = code.periodType.name,
                status = QuestStatus.MISSED.name,
                xpAwarded = 0,
                attributeTarget = code.attribute.name,
                verifiedActivitySummary = missedReason.ifBlank { "Legitimate rest day / missed task logged" },
                healthyGuardrailPassed = true,
                completedAtEpochMs = System.currentTimeMillis()
            )
            questRef.set(record.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logWorkoutSession(
        userId: String,
        session: WorkoutSessionLog
    ): Result<Int> {
        val isNew = session.id.isBlank()
        val workoutId = if (isNew) "wk_${UUID.randomUUID().toString().take(12)}" else session.id
        val path = "users/$userId/workout_logs/$workoutId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val workoutRef = userRef.collection("workout_logs").document(workoutId)

            if (isNew) {
                val xpAward = 45
                val batch = db.batch()
                batch.set(workoutRef, session.toCreateMap(uid))
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "wkxp_${UUID.randomUUID().toString().take(10)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.WORKOUT_COMPLETE.name,
                        "title" to "Completed Workout: ${session.workoutTitle.take(45)}",
                        "xpDelta" to xpAward,
                        "dateKey" to currentDateKey(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(xpAward)
            } else {
                workoutRef.update(session.toUpdateMap()).await()
                Result.success(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutSession(userId: String, workoutId: String): Result<Unit> {
        val path = "users/$userId/workout_logs/$workoutId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("workout_logs").document(workoutId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun logBodyMetricCheckin(
        userId: String,
        metric: BodyMetricLog
    ): Result<Int> {
        val isNew = metric.id.isBlank()
        val metricId = if (isNew) "bm_${UUID.randomUUID().toString().take(12)}" else metric.id
        val path = "users/$userId/body_metrics/$metricId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val metricRef = userRef.collection("body_metrics").document(metricId)

            if (isNew) {
                val xpAward = 20
                val batch = db.batch()
                batch.set(metricRef, metric.toCreateMap(uid))
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "bmxp_${UUID.randomUUID().toString().take(10)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.BODY_METRIC_LOG.name,
                        "title" to "Logged Lean Body Check-In (${metric.weightKg} kg, ${metric.bodyFatPercent}% BF)",
                        "xpDelta" to xpAward,
                        "dateKey" to currentDateKey(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(xpAward)
            } else {
                metricRef.update(metric.toUpdateMap()).await()
                Result.success(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBodyMetric(userId: String, metricId: String): Result<Unit> {
        val path = "users/$userId/body_metrics/$metricId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("body_metrics").document(metricId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAssistantMessage(
        userId: String,
        message: AssistantChatMessage
    ): Result<Unit> {
        val msgId = if (message.id.isBlank()) "msg_${UUID.randomUUID().toString().take(12)}" else message.id
        val path = "users/$userId/assistant_messages/$msgId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("assistant_messages").document(msgId)
                .set(message.toCreateMap(uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAssistantHistory(userId: String, messages: List<AssistantChatMessage>): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            messages.forEach { msg ->
                if (msg.id.isNotBlank()) {
                    batch.delete(userRef.collection("assistant_messages").document(msg.id))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/assistant_messages")
            Result.failure(e)
        }
    }

    suspend fun replaceGroceryList(
        userId: String,
        existingItems: List<SmartGroceryItem>,
        newItems: List<SmartGroceryItem>
    ): Result<Int> {
        val path = "users/$userId/grocery_items"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val colRef = db.collection("users").document(uid).collection("grocery_items")
            val batch = db.batch()
            existingItems.forEach { old ->
                if (old.id.isNotBlank()) {
                    batch.delete(colRef.document(old.id))
                }
            }
            newItems.forEach { item ->
                val itemId = item.id.ifBlank { "groc_${UUID.randomUUID().toString().take(12)}" }
                batch.set(colRef.document(itemId), item.toCreateMap(uid))
            }
            batch.commit().await()
            Result.success(newItems.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertGroceryItem(
        userId: String,
        item: SmartGroceryItem
    ): Result<Unit> {
        val isNew = item.id.isBlank()
        val itemId = if (isNew) "groc_${UUID.randomUUID().toString().take(12)}" else item.id
        val path = "users/$userId/grocery_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
                .collection("grocery_items").document(itemId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(item.toUpdateMap()).await()
            } else {
                docRef.set(item.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroceryItem(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/grocery_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("grocery_items").document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNotificationPreferences(
        userId: String,
        prefs: NotificationPreferencesDoc
    ): Result<Unit> {
        val path = "users/$userId/health_profile/notifications"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
                .collection("health_profile").document("notifications")
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(prefs.toUpdateMap()).await()
            } else {
                docRef.set(prefs.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

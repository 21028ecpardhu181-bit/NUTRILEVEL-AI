package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.HairJournalEntry
import com.example.domain.HairTreatmentRecord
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
import java.util.Date
import java.util.Locale
import java.util.UUID

class HairHealthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun observeHairJournal(userId: String): Flow<List<HairJournalEntry>> =
        db.collection("users").document(userId)
            .collection("hair_journal")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snap ->
                snap.toObjects(HairJournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeHairTreatments(userId: String): Flow<List<HairTreatmentRecord>> =
        db.collection("users").document(userId)
            .collection("hair_treatments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(HairTreatmentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun saveHairJournalEntry(
        userId: String,
        entry: HairJournalEntry
    ): Result<Int> {
        val isNew = entry.id.isBlank()
        val entryId = if (isNew) "hjournal_${UUID.randomUUID().toString().take(12)}" else entry.id
        val path = "users/$userId/hair_journal/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            val entryRef = userRef.collection("hair_journal").document(entryId)

            if (isNew) {
                val xpAward = 25
                val batch = db.batch()
                batch.set(entryRef, entry.toCreateMap(uid))
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "hjxp_${UUID.randomUUID().toString().take(10)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.HAIR_JOURNAL_LOG.name,
                        "title" to "Logged Hair Progress Journal (${entry.dateKey})",
                        "xpDelta" to xpAward,
                        "dateKey" to currentDateKey(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(xpAward)
            } else {
                entryRef.update(entry.toUpdateMap()).await()
                Result.success(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHairJournalEntry(userId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/hair_journal/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("hair_journal").document(entryId)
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

    suspend fun saveHairTreatment(
        userId: String,
        record: HairTreatmentRecord
    ): Result<Unit> {
        val isNew = record.id.isBlank()
        val treatmentId = if (isNew) "htreat_${UUID.randomUUID().toString().take(12)}" else record.id
        val path = "users/$userId/hair_treatments/$treatmentId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val ref = db.collection("users").document(uid)
                .collection("hair_treatments").document(treatmentId)

            if (isNew) {
                ref.set(record.toCreateMap(uid)).await()
            } else {
                ref.update(record.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTreatmentCompletionForDate(
        userId: String,
        record: HairTreatmentRecord,
        dateKey: String
    ): Result<Int> {
        val path = "users/$userId/hair_treatments/${record.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val wasCompleted = record.completedDates.contains(dateKey)
            val updatedDates = if (wasCompleted) {
                record.completedDates - dateKey
            } else {
                (record.completedDates + dateKey).distinct()
            }
            val updatedRecord = record.copy(completedDates = updatedDates)
            val userRef = db.collection("users").document(uid)
            val treatRef = userRef.collection("hair_treatments").document(record.id)

            if (!wasCompleted) {
                val xpAward = 20
                val batch = db.batch()
                batch.update(treatRef, updatedRecord.toUpdateMap())
                batch.update(
                    userRef,
                    mapOf(
                        "totalXp" to FieldValue.increment(xpAward.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val eventId = "txp_${UUID.randomUUID().toString().take(10)}"
                batch.set(
                    userRef.collection("xp_events").document(eventId),
                    mapOf(
                        "userId" to uid,
                        "source" to XpSource.TREATMENT_ADHERENCE.name,
                        "title" to "Completed prescribed ${record.productName.take(36)}",
                        "xpDelta" to xpAward,
                        "dateKey" to dateKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(xpAward)
            } else {
                treatRef.update(updatedRecord.toUpdateMap()).await()
                Result.success(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHairTreatment(userId: String, treatmentId: String): Result<Unit> {
        val path = "users/$userId/hair_treatments/$treatmentId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid)
                .collection("hair_treatments").document(treatmentId)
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
}

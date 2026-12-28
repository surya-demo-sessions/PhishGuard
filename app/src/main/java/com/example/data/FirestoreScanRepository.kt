package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.BrandFindingType
import com.example.model.UrlScanResult
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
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

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val auth = FirebaseAuth.getInstance()
  val currentUser = auth.currentUser

  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudScanRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val sourceType: String = "URL",
  val originalInput: String = "",
  val normalizedUrl: String = "",
  val host: String = "",
  val riskScore: Long = 0L,
  val riskLevel: String = "LOW",
  val mlConfidencePercent: Long = 0L,
  val indicatorCount: Long = 0L,
  val summaryLine: String = "",
  val brandSummary: String? = null,
  val reputationStatus: String = "",
  val scannedAtMillis: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toEntity(): ScanRecordEntity {
    val stableLongId = (id.hashCode().toLong() and 0x7FFFFFFFL).let { if (it == 0L) 1L else it }
    return ScanRecordEntity(
      id = stableLongId,
      sourceType = sourceType,
      originalInput = originalInput,
      normalizedUrl = normalizedUrl,
      host = host,
      riskScore = riskScore.toInt().coerceIn(0, 100),
      riskLevel = riskLevel,
      mlConfidencePercent = mlConfidencePercent.toInt().coerceIn(0, 100),
      indicatorCount = indicatorCount.toInt().coerceAtLeast(0),
      summaryLine = summaryLine,
      indicatorsJson = "[]",
      brandSummary = brandSummary,
      reputationStatus = reputationStatus,
      scannedAtMillis = scannedAtMillis,
    )
  }
}

class CloudScanRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun scansCollection(userId: String) =
    db.collection("users").document(userId).collection("scans")

  fun observeScans(userId: String): Flow<List<CloudScanRecord>> {
    val path = "users/$userId/scans"
    return scansCollection(userId)
      .orderBy("scannedAtMillis", Query.Direction.DESCENDING)
      .snapshots()
      .map { snapshot ->
        snapshot.toObjects(
          CloudScanRecord::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
          handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
      }
  }

  suspend fun saveUrlScan(userId: String, result: UrlScanResult): Result<String> {
    var docPath = "users/$userId/scans"
    return try {
      val uid =
        auth.currentUser?.uid
          ?: throw IllegalStateException("User must be signed in with Google before saving scans.")
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

      val summaryLine =
        when {
          result.brandFinding != null &&
            result.brandFinding.findingType != BrandFindingType.OFFICIAL_MATCH ->
            "Possible ${result.brandFinding.brandName} lookalike"
          result.indicators.isNotEmpty() -> result.indicators.first().title
          else -> "No major URL warning signs detected"
        }.take(500)

      val docRef = scansCollection(uid).document()
      docPath = docRef.path

      val rawInput = result.originalInput.trim().ifEmpty { result.parsedUrl.normalizedUrl }.take(2048)
      val payload =
        mapOf(
            "userId" to uid,
            "sourceType" to result.sourceType.name,
            "originalInput" to rawInput,
            "normalizedUrl" to result.parsedUrl.normalizedUrl.take(2048),
            "host" to result.parsedUrl.host.ifBlank { rawInput.take(40) }.take(300),
            "riskScore" to result.riskScore.coerceIn(0, 100).toLong(),
            "riskLevel" to result.riskLevel.name,
            "mlConfidencePercent" to result.mlPrediction.confidencePercent.coerceIn(0, 100).toLong(),
            "indicatorCount" to result.indicators.size.coerceIn(0, 100).toLong(),
            "summaryLine" to summaryLine,
            "brandSummary" to
              result.brandFinding?.let { "${it.brandName}: ${it.findingType.label}".take(200) },
            "reputationStatus" to result.reputation.statusLabel.take(200),
            "scannedAtMillis" to result.scannedAtMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteScan(userId: String, docId: String): Result<Unit> {
    val docPath = "users/$userId/scans/$docId"
    return try {
      val uid =
        auth.currentUser?.uid
          ?: throw IllegalStateException("User must be signed in with Google before deleting.")
      check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
      require(docId.isNotBlank()) { "Scan document ID must not be blank." }
      scansCollection(uid).document(docId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun clearAllScans(userId: String): Result<Unit> {
    val path = "users/$userId/scans"
    return try {
      val uid =
        auth.currentUser?.uid
          ?: throw IllegalStateException("User must be signed in with Google before clearing.")
      check(uid == userId) { "Signed-in user changed; refusing cross-user clear." }
      val snapshot = scansCollection(uid).get().await()
      snapshot.documents.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it.reference) }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}

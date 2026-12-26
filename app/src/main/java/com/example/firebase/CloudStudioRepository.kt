package com.example.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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

/**
 * Authenticated Cloud Firestore repository scoped exclusively to /users/{uid}/...
 * Always uses the named database ID from R.string.firestore_database_id.
 */
class CloudStudioRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google to access cloud storage.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    // --------------------------------------------------------- Projects

    fun observeProjects(): Flow<List<CloudProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            userRoot(uid).collection("projects")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun fetchProjectsOnce(): List<CloudProject> {
        val uid = requireUserId()
        val snap = userRoot(uid).collection("projects").get().await()
        return snap.toObjects(
            CloudProject::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
    }

    suspend fun fetchPresetsOnce(): List<CloudPreset> {
        val uid = requireUserId()
        val snap = userRoot(uid).collection("presets").get().await()
        return snap.toObjects(
            CloudPreset::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
    }

    fun observePresets(): Flow<List<CloudPreset>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/presets"
        emitAll(
            userRoot(uid).collection("presets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudPreset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun upsertProject(
        projectId: String,
        name: String,
        lineCount: Long,
        durationMs: Long,
        speakerGainsJson: String = "{}",
        linesJson: String = "[]",
        rulesJson: String = "[]",
    ): Result<Unit> {
        val safeId = sanitizeDocId(projectId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("projects").document(safeId)
            docPath = ref.path
            val safeName = name.trim().take(120).ifBlank { "Untitled session" }
            val safeLines = lineCount.coerceIn(0L, 5000L)
            val safeDur = durationMs.coerceIn(0L, 43_200_000L)
            val safeGains = speakerGainsJson.take(10_000).ifBlank { "{}" }
            val safeLinesJson = linesJson.take(200_000).ifBlank { "[]" }
            val safeRulesJson = rulesJson.take(50_000).ifBlank { "[]" }
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "lineCount" to safeLines,
                        "durationMs" to safeDur,
                        "speakerGainsJson" to safeGains,
                        "linesJson" to safeLinesJson,
                        "rulesJson" to safeRulesJson,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "lineCount" to safeLines,
                        "durationMs" to safeDur,
                        "speakerGainsJson" to safeGains,
                        "linesJson" to safeLinesJson,
                        "rulesJson" to safeRulesJson,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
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

    suspend fun deleteProject(projectId: String): Result<Unit> {
        val safeId = sanitizeDocId(projectId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/projects/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("projects").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- Custom Presets

    suspend fun upsertPreset(
        presetId: String,
        name: String,
        description: String,
        voiceId: String,
        preferredLocale: String,
        ratePercent: Int,
        pitchPercent: Int,
        volumePercent: Int,
    ): Result<Unit> {
        val safeId = sanitizeDocId(presetId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/presets/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("presets").document(safeId)
            docPath = ref.path
            val data = mapOf(
                "name" to name.trim().take(120).ifBlank { "Custom Preset" },
                "description" to description.trim().take(300),
                "voiceId" to voiceId.trim().take(160),
                "preferredLocale" to preferredLocale.trim().take(40).ifBlank { "en-US" },
                "ratePercent" to ratePercent.coerceIn(-50, 100).toLong(),
                "pitchPercent" to pitchPercent.coerceIn(-50, 50).toLong(),
                "volumePercent" to volumePercent.coerceIn(-50, 50).toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(data).await()
            } else {
                ref.set(data + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePreset(presetId: String): Result<Unit> {
        val safeId = sanitizeDocId(presetId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/presets/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("presets").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- Transcripts

    fun observeTranscripts(): Flow<List<TranscriptRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/transcripts"
        emitAll(
            userRoot(uid).collection("transcripts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        TranscriptRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveTranscript(
        transcriptId: String,
        title: String,
        mimeType: String,
        transcriptText: String,
        durationMs: Long,
        modelId: String,
    ): Result<Unit> {
        val safeId = sanitizeDocId(transcriptId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/transcripts/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("transcripts").document(safeId)
            docPath = ref.path
            val safeText = transcriptText.trim().take(50_000)
            require(safeText.isNotEmpty()) { "Transcript text cannot be empty." }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(160).ifBlank { "Transcription" },
                    "mimeType" to mimeType.trim().take(80).ifBlank { "audio/wav" },
                    "transcriptText" to safeText,
                    "durationMs" to durationMs.coerceIn(0L, 43_200_000L),
                    "modelId" to modelId.trim().take(80).ifBlank { "gemini-4-hydrogen" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTranscript(transcriptId: String): Result<Unit> {
        val safeId = sanitizeDocId(transcriptId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/transcripts/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("transcripts").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- Music Tracks

    fun observeMusicTracks(): Flow<List<MusicTrackRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/musicTracks"
        emitAll(
            userRoot(uid).collection("musicTracks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MusicTrackRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveMusicTrack(
        trackId: String,
        title: String,
        prompt: String,
        modelId: String,
        mimeType: String,
        durationMs: Long,
    ): Result<Unit> {
        val safeId = sanitizeDocId(trackId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/musicTracks/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("musicTracks").document(safeId)
            docPath = ref.path
            val safePrompt = prompt.trim().take(2000)
            require(safePrompt.isNotEmpty()) { "Prompt cannot be empty." }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(160).ifBlank { "Generated Track" },
                    "prompt" to safePrompt,
                    "modelId" to modelId.trim().take(80).ifBlank { "lyria-4" },
                    "mimeType" to mimeType.trim().take(80).ifBlank { "audio/wav" },
                    "durationMs" to durationMs.coerceIn(0L, 43_200_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMusicTrack(trackId: String): Result<Unit> {
        val safeId = sanitizeDocId(trackId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/musicTracks/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("musicTracks").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- History

    fun observeHistory(): Flow<List<SynthesisHistoryRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/history"
        emitAll(
            userRoot(uid).collection("history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SynthesisHistoryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveHistoryRecord(
        itemId: String,
        title: String,
        textPreview: String,
        voiceLabel: String,
        mode: String,
        durationMs: Long,
        wordCount: Long,
    ): Result<Unit> {
        val safeId = sanitizeDocId(itemId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/history/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("history").document(safeId)
            docPath = ref.path
            val safeMode = mode.takeIf { it in listOf("single", "dialogue", "project") } ?: "single"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(160).ifBlank { "Studio Clip" },
                    "textPreview" to textPreview.trim().take(500),
                    "voiceLabel" to voiceLabel.trim().take(160).ifBlank { "System Voice" },
                    "mode" to safeMode,
                    "durationMs" to durationMs.coerceIn(0L, 43_200_000L),
                    "wordCount" to wordCount.coerceIn(0L, 500_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- Voice Embeddings

    fun observeEmbeddings(): Flow<List<CloudVoiceEmbedding>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/embeddings"
        emitAll(
            userRoot(uid).collection("embeddings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudVoiceEmbedding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun fetchEmbeddingsOnce(): List<CloudVoiceEmbedding> {
        val uid = requireUserId()
        val snap = userRoot(uid).collection("embeddings").get().await()
        return snap.toObjects(
            CloudVoiceEmbedding::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
    }

    suspend fun upsertEmbedding(
        embeddingId: String,
        label: String,
        embeddingHash: String,
        qualityScore: Int,
        profileJson: String,
    ): Result<Unit> {
        val safeId = sanitizeDocId(embeddingId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/embeddings/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("embeddings").document(safeId)
            docPath = ref.path
            val safeJson = profileJson.take(50_000)
            require(safeJson.isNotEmpty()) { "Embedding JSON cannot be empty." }
            val data = mapOf(
                "label" to label.trim().take(120).ifBlank { "Voice Sample" },
                "embeddingHash" to embeddingHash.trim().take(128),
                "qualityScore" to qualityScore.coerceIn(0, 100).toLong(),
                "profileJson" to safeJson,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(data).await()
            } else {
                ref.set(data + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEmbedding(embeddingId: String): Result<Unit> {
        val safeId = sanitizeDocId(embeddingId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/embeddings/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("embeddings").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --------------------------------------------------------- Custom Speaker Models

    fun observeSpeakerModels(): Flow<List<CloudSpeakerModel>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/speakerModels"
        emitAll(
            userRoot(uid).collection("speakerModels")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CloudSpeakerModel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val loggable = fsErr ?: (error as? Exception)
                    if (loggable != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(loggable, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun fetchSpeakerModelsOnce(): List<CloudSpeakerModel> {
        val uid = requireUserId()
        val snap = userRoot(uid).collection("speakerModels").get().await()
        return snap.toObjects(
            CloudSpeakerModel::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )
    }

    suspend fun upsertSpeakerModel(
        modelId: String,
        name: String,
        similarityScore: Int,
        sampleCount: Int,
        version: Int,
        modelJson: String,
    ): Result<Unit> {
        val safeId = sanitizeDocId(modelId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/speakerModels/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("speakerModels").document(safeId)
            docPath = ref.path
            val safeJson = modelJson.take(80_000)
            require(safeJson.isNotEmpty()) { "Speaker model JSON cannot be empty." }
            val data = mapOf(
                "name" to name.trim().take(120).ifBlank { "Custom Speaker" },
                "similarityScore" to similarityScore.coerceIn(0, 100).toLong(),
                "sampleCount" to sampleCount.coerceIn(0, 50).toLong(),
                "version" to version.coerceIn(1, 999).toLong(),
                "modelJson" to safeJson,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(data).await()
            } else {
                ref.set(data + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSpeakerModel(modelId: String): Result<Unit> {
        val safeId = sanitizeDocId(modelId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/speakerModels/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("speakerModels").document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}



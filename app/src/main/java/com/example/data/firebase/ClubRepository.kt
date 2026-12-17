package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.model.AdminSecurityConfig
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.ClubDesignConfig
import com.example.data.model.ClubInfo
import com.example.data.model.Fixture
import com.example.data.model.FixtureStatus
import com.example.data.model.GalleryAlbum
import com.example.data.model.GalleryPhoto
import com.example.data.model.Game
import com.example.data.model.GameStatus
import com.example.data.model.Member
import com.example.data.model.MemberPosition
import com.example.data.model.MoneyRecord
import com.example.data.model.MoneyRecordType
import com.example.data.model.MoneyStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class SyncSnapshot<T>(
    val items: T,
    val fromCache: Boolean = false,
    val hasPendingWrites: Boolean = false
)

class ClubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        fun createConfiguredFirestore(databaseId: String): FirebaseFirestore {
            val instance = FirebaseFirestore.getInstance(databaseId)
            try {
                val settings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(100L * 1024L * 1024L)
                        }
                    )
                }
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Settings already frozen after first Firestore operation
            }
            return instance
        }
    }

    private suspend fun requireVerifiedAdmin(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with the Admin Google account first.")
        if (GoogleAuthHelper.isVerifiedOwner(user)) return user.uid
        val adminDoc = try {
            db.collection("admins").document(user.uid).get().await()
        } catch (_: Exception) {
            null
        }
        if (adminDoc != null && adminDoc.exists()) return user.uid
        throw SecurityException("Access denied: Only the S.D.Y.C Uparsholi Admin can make changes.")
    }

    private fun handleStreamError(error: Throwable, path: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        return firestoreError ?: error
    }

    // ---- Real-time Streams ----

    fun observeMembers(): Flow<SyncSnapshot<List<Member>>> =
        db.collection("members")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.jerseyNumber }
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "members") }

    fun observeGames(): Flow<SyncSnapshot<List<Game>>> =
        db.collection("games")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Game::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.matchDate }
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "games") }

    fun observeFixtures(): Flow<SyncSnapshot<List<Fixture>>> =
        db.collection("fixtures")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Fixture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.matchDate }
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "fixtures") }

    fun observeMoneyRecords(): Flow<SyncSnapshot<List<MoneyRecord>>> =
        db.collection("money_records")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(MoneyRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.paymentDate }
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "money_records") }

    fun observeGalleryPhotos(): Flow<SyncSnapshot<List<GalleryPhoto>>> =
        db.collection("gallery_photos")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(GalleryPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "gallery_photos") }

    fun observeAnnouncements(): Flow<SyncSnapshot<List<Announcement>>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Announcement> { it.pinned }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                SyncSnapshot(
                    items = list,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "announcements") }

    fun observeClubInfo(): Flow<SyncSnapshot<ClubInfo>> =
        db.collection("club_info").document("profile")
            .snapshots()
            .map { snap ->
                val info = if (snap.exists()) {
                    snap.toObject(ClubInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: ClubInfo()
                } else {
                    ClubInfo()
                }
                SyncSnapshot(
                    items = info,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "club_info/profile") }

    fun observeClubDesign(): Flow<SyncSnapshot<ClubDesignConfig>> =
        db.collection("club_design").document("config")
            .snapshots()
            .map { snap ->
                val design = if (snap.exists()) {
                    snap.toObject(ClubDesignConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.sanitized()
                        ?: ClubDesignConfig()
                } else {
                    ClubDesignConfig()
                }
                SyncSnapshot(
                    items = design,
                    fromCache = snap.metadata.isFromCache,
                    hasPendingWrites = snap.metadata.hasPendingWrites()
                )
            }
            .catch { throw handleStreamError(it, "club_design/config") }

    // ---- Members CRUD (Admin Only) ----

    suspend fun saveMember(member: Member): Result<Unit> {
        val isCreate = member.id.isBlank()
        val path = if (isCreate) "members" else "members/${member.id}"
        return try {
            requireVerifiedAdmin()
            require(member.name.trim().isNotEmpty()) { "Member name is required." }
            require(member.jerseyNumber in 0..99) { "Jersey number must be 0–99." }
            val collection = db.collection("members")
            if (isCreate) {
                collection.document().set(member.toCreateMap()).await()
            } else {
                collection.document(member.id).update(member.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(memberId: String): Result<Unit> {
        val path = "members/$memberId"
        return try {
            requireVerifiedAdmin()
            require(memberId.isNotBlank()) { "Member ID missing." }
            db.collection("members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Games CRUD (Admin Only) ----

    suspend fun saveGame(game: Game): Result<Unit> {
        val isCreate = game.id.isBlank()
        val path = if (isCreate) "games" else "games/${game.id}"
        return try {
            requireVerifiedAdmin()
            require(game.opponent.trim().isNotEmpty()) { "Opponent name is required." }
            require(game.matchDate.trim().isNotEmpty()) { "Match date is required." }
            require(game.venue.trim().isNotEmpty()) { "Venue is required." }
            val collection = db.collection("games")
            if (isCreate) {
                collection.document().set(game.toCreateMap()).await()
            } else {
                collection.document(game.id).update(game.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGame(gameId: String): Result<Unit> {
        val path = "games/$gameId"
        return try {
            requireVerifiedAdmin()
            require(gameId.isNotBlank()) { "Game ID missing." }
            db.collection("games").document(gameId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Fixtures CRUD (Admin Only) ----

    suspend fun saveFixture(fixture: Fixture): Result<Unit> {
        val isCreate = fixture.id.isBlank()
        val path = if (isCreate) "fixtures" else "fixtures/${fixture.id}"
        return try {
            requireVerifiedAdmin()
            require(fixture.opponent.trim().isNotEmpty()) { "Opponent team is required." }
            require(fixture.matchDate.trim().isNotEmpty()) { "Fixture date is required." }
            require(fixture.matchTime.trim().isNotEmpty()) { "Fixture time is required." }
            require(fixture.venue.trim().isNotEmpty()) { "Venue is required." }
            require(fixture.tournament.trim().isNotEmpty()) { "Tournament name is required." }
            val collection = db.collection("fixtures")
            if (isCreate) {
                collection.document().set(fixture.toCreateMap()).await()
            } else {
                collection.document(fixture.id).update(fixture.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFixture(fixtureId: String): Result<Unit> {
        val path = "fixtures/$fixtureId"
        return try {
            requireVerifiedAdmin()
            require(fixtureId.isNotBlank()) { "Fixture ID missing." }
            db.collection("fixtures").document(fixtureId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Money Collection CRUD (Admin Only) ----

    suspend fun saveMoneyRecord(record: MoneyRecord): Result<Unit> {
        val isCreate = record.id.isBlank()
        val path = if (isCreate) "money_records" else "money_records/${record.id}"
        return try {
            requireVerifiedAdmin()
            require(record.memberName.trim().isNotEmpty()) { "Member or source name is required." }
            require(record.amount >= 0.0) { "Amount cannot be negative." }
            require(record.paymentDate.trim().isNotEmpty()) { "Payment date is required." }
            require(record.purpose.trim().isNotEmpty()) { "Purpose is required." }
            val collection = db.collection("money_records")
            if (isCreate) {
                collection.document().set(record.toCreateMap()).await()
            } else {
                collection.document(record.id).update(record.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMoneyRecord(recordId: String): Result<Unit> {
        val path = "money_records/$recordId"
        return try {
            requireVerifiedAdmin()
            require(recordId.isNotBlank()) { "Payment record ID missing." }
            db.collection("money_records").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Gallery CRUD (Admin Only) ----

    suspend fun saveGalleryPhoto(photo: GalleryPhoto): Result<Unit> {
        val isCreate = photo.id.isBlank()
        val path = if (isCreate) "gallery_photos" else "gallery_photos/${photo.id}"
        return try {
            requireVerifiedAdmin()
            require(photo.title.trim().isNotEmpty()) { "Photo title is required." }
            require(!photo.photoBase64.isNullOrBlank() || !photo.photoUrl.isNullOrBlank()) {
                "Please select a photo or provide an image URL."
            }
            val collection = db.collection("gallery_photos")
            if (isCreate) {
                collection.document().set(photo.toCreateMap()).await()
            } else {
                collection.document(photo.id).update(photo.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryPhoto(photoId: String): Result<Unit> {
        val path = "gallery_photos/$photoId"
        return try {
            requireVerifiedAdmin()
            require(photoId.isNotBlank()) { "Photo ID missing." }
            db.collection("gallery_photos").document(photoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Announcements & Notices CRUD (Admin Only) ----

    suspend fun saveAnnouncement(announcement: Announcement): Result<Unit> {
        val isCreate = announcement.id.isBlank()
        val path = if (isCreate) "announcements" else "announcements/${announcement.id}"
        return try {
            requireVerifiedAdmin()
            require(announcement.title.trim().isNotEmpty()) { "Announcement title is required." }
            require(announcement.body.trim().isNotEmpty()) { "Announcement message is required." }
            val collection = db.collection("announcements")
            if (isCreate) {
                collection.document().set(announcement.toCreateMap()).await()
            } else {
                collection.document(announcement.id).update(announcement.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireVerifiedAdmin()
            require(announcementId.isNotBlank()) { "Announcement ID missing." }
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Club Profile (Contact Us & About Our Club) ----

    suspend fun saveClubInfo(clubInfo: ClubInfo): Result<Unit> {
        val path = "club_info/profile"
        return try {
            requireVerifiedAdmin()
            val docRef = db.collection("club_info").document("profile")
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(clubInfo.toSaveMap()).await()
            } else {
                docRef.set(clubInfo.toSaveMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- App Design & Model Configuration (Admin Only) ----

    suspend fun saveClubDesign(config: ClubDesignConfig): Result<Unit> {
        val path = "club_design/config"
        return try {
            requireVerifiedAdmin()
            db.collection("club_design").document("config")
                .set(config.toSaveMap())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Admin Password Security (Admin Only) ----

    suspend fun verifyAndUnlockAdminPassword(password: String): Result<Boolean> {
        val path = "admin_config/security"
        return try {
            requireVerifiedAdmin()
            val docRef = db.collection("admin_config").document("security")
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val config = snapshot.toObject(AdminSecurityConfig::class.java)
                val valid = config != null &&
                    config.salt.isNotBlank() &&
                    config.passwordHash.isNotBlank() &&
                    AdminPasswordHelper.verifyPassword(config.salt, config.passwordHash, password)
                Result.success(valid)
            } else {
                val valid = AdminPasswordHelper.verifyPassword(
                    AdminPasswordHelper.INITIAL_SALT,
                    AdminPasswordHelper.INITIAL_HASH,
                    password
                )
                if (valid) {
                    docRef.set(
                        mapOf(
                            "passwordHash" to AdminPasswordHelper.INITIAL_HASH,
                            "salt" to AdminPasswordHelper.INITIAL_SALT,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(valid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun changeAdminPassword(currentPassword: String, newPassword: String): Result<Unit> {
        val path = "admin_config/security"
        return try {
            requireVerifiedAdmin()
            require(newPassword.length >= 6) { "New password must be at least 6 characters." }
            val verified = verifyAndUnlockAdminPassword(currentPassword).getOrThrow()
            if (!verified) {
                return Result.failure(IllegalArgumentException("Current password is incorrect."))
            }
            val newSalt = AdminPasswordHelper.generateSalt()
            val newHash = AdminPasswordHelper.hashPassword(newSalt, newPassword)
            db.collection("admin_config").document("security")
                .set(
                    mapOf(
                        "passwordHash" to newHash,
                        "salt" to newSalt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Backup Export (Admin Only) ----

    suspend fun exportClubBackupJson(): Result<String> {
        return try {
            requireVerifiedAdmin()
            val membersSnap = db.collection("members").get().await()
            val gamesSnap = db.collection("games").get().await()
            val fixturesSnap = db.collection("fixtures").get().await()
            val moneySnap = db.collection("money_records").get().await()
            val announcementsSnap = db.collection("announcements").get().await()
            val clubInfoSnap = db.collection("club_info").document("profile").get().await()

            val root = JSONObject().apply {
                put("club", "S.D.Y.C Uparsholi")
                put("exportedAtEpochMs", System.currentTimeMillis())
                put("members", JSONArray(membersSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("games", JSONArray(gamesSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("fixtures", JSONArray(fixturesSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("money_records", JSONArray(moneySnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("announcements", JSONArray(announcementsSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("club_info", JSONObject(clubInfoSnap.data ?: emptyMap<String, Any>()))
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "backup")
            Result.failure(e)
        }
    }
}

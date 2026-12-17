package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.GoogleAuthHelper
import com.example.data.ai.AiDesignProposal
import com.example.data.ai.ClubAiService
import com.example.data.firebase.ClubRepository
import com.example.data.firebase.SyncSnapshot
import com.example.data.local.ClubPreferencesDataStore
import com.example.data.local.ClubSettingsState
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.ClubDesignConfig
import com.example.data.model.ClubInfo
import com.example.data.model.Fixture
import com.example.data.model.FixtureStatus
import com.example.data.model.GalleryPhoto
import com.example.data.model.Game
import com.example.data.model.GameStatus
import com.example.data.model.Member
import com.example.data.model.MoneyRecord
import com.example.data.model.MoneyRecordType
import com.example.data.model.MoneyStatus
import com.example.util.ClubNotificationHelper
import com.example.util.ImageCodec
import com.example.util.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MoneySummary(
    val totalCollected: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val netClubFund: Double = 0.0,
    val totalPending: Double = 0.0,
    val monthlyTotals: Map<String, Double> = emptyMap(),
    val yearlyTotals: Map<String, Double> = emptyMap()
)

data class ClubSyncStatus(
    val isOnline: Boolean = true,
    val isUsingCache: Boolean = false,
    val hasPendingWrites: Boolean = false,
    val lastSyncedEpochMs: Long = 0L
)

sealed interface AdminAiUiState {
    data object Idle : AdminAiUiState
    data class Working(val statusText: String, val streamedText: String = "") : AdminAiUiState
    data class ProposalReady(val proposal: AiDesignProposal) : AdminAiUiState
    data class ChatReply(val answerText: String) : AdminAiUiState
    data class Error(val message: String) : AdminAiUiState
}

class ClubViewModel(
    private val repository: ClubRepository,
    private val prefs: ClubPreferencesDataStore,
    private val networkMonitor: NetworkMonitor,
    private val notificationHelper: ClubNotificationHelper
) : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth
    private val aiService: ClubAiService by lazy { ClubAiService() }

    private val _currentUser = MutableStateFlow(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val _aiUiState = MutableStateFlow<AdminAiUiState>(AdminAiUiState.Idle)
    val aiUiState: StateFlow<AdminAiUiState> = _aiUiState.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(false)
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val settingsState: StateFlow<ClubSettingsState> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ClubSettingsState()
    )

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (!GoogleAuthHelper.isVerifiedOwner(user)) {
            _isAdminUnlocked.value = false
            _aiUiState.value = AdminAiUiState.Idle
        }
    }

    // Track known IDs so newly arrived real-time items trigger notifications
    private var initialAnnouncementsLoaded = false
    private var knownAnnouncementIds = setOf<String>()
    private var initialGalleryLoaded = false
    private var knownGalleryIds = setOf<String>()
    private var initialMoneyLoaded = false
    private var knownMoneyIds = setOf<String>()

    init {
        auth.addAuthStateListener(authListener)
    }

    private fun <T> Flow<SyncSnapshot<T>>.toUiStateFlow(
        label: String,
        onNewSnapshot: ((SyncSnapshot<T>) -> Unit)? = null
    ): StateFlow<UiState<T>> =
        this.map<SyncSnapshot<T>, UiState<T>> { snap ->
            onNewSnapshot?.invoke(snap)
            if (!snap.fromCache && isOnline.value) {
                viewModelScope.launch {
                    prefs.updateLastSynced(System.currentTimeMillis())
                }
            }
            UiState.Success(snap.items)
        }.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("ClubVM", "Error observing $label", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _syncFromCache = MutableStateFlow(false)
    private val _hasPendingWrites = MutableStateFlow(false)

    val membersState: StateFlow<UiState<List<Member>>> =
        repository.observeMembers().toUiStateFlow("members") { snap ->
            _syncFromCache.value = snap.fromCache
            _hasPendingWrites.value = snap.hasPendingWrites
        }

    val gamesState: StateFlow<UiState<List<Game>>> =
        repository.observeGames().toUiStateFlow("games")

    val fixturesState: StateFlow<UiState<List<Fixture>>> =
        repository.observeFixtures().toUiStateFlow("fixtures")

    val moneyRecordsState: StateFlow<UiState<List<MoneyRecord>>> =
        repository.observeMoneyRecords().toUiStateFlow("money records") { snap ->
            val currentIds = snap.items.map { it.id }.toSet()
            if (!initialMoneyLoaded) {
                initialMoneyLoaded = true
                knownMoneyIds = currentIds
            } else {
                val added = snap.items.filter { it.id !in knownMoneyIds }
                knownMoneyIds = currentIds
                if (added.isNotEmpty() && settingsState.value.notifyFinance) {
                    val item = added.first()
                    notificationHelper.notifyClubUpdate(
                        title = "Money Collection Update",
                        body = "${item.memberName}: ₹${item.amount.toInt()} (${item.purpose})",
                        notificationId = 4001 + item.id.hashCode()
                    )
                }
            }
        }

    val moneySummaryState: StateFlow<MoneySummary> = moneyRecordsState.map { state ->
        val records = (state as? UiState.Success)?.data ?: emptyList()
        val collected = records
            .filter {
                it.status == MoneyStatus.PAID.name &&
                    (it.recordType == MoneyRecordType.CONTRIBUTION.name ||
                        it.recordType == MoneyRecordType.SPONSORSHIP.name)
            }
            .sumOf { it.amount }
        val expenses = records
            .filter { it.status == MoneyStatus.PAID.name && it.recordType == MoneyRecordType.EXPENSE.name }
            .sumOf { it.amount }
        val pending = records
            .filter { it.status == MoneyStatus.PENDING.name }
            .sumOf { it.amount }

        val monthly = records
            .filter {
                it.status == MoneyStatus.PAID.name &&
                    it.recordType != MoneyRecordType.EXPENSE.name &&
                    it.monthYear.isNotBlank()
            }
            .groupBy { it.monthYear }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toSortedMap(reverseOrder())

        val yearly = records
            .filter {
                it.status == MoneyStatus.PAID.name &&
                    it.recordType != MoneyRecordType.EXPENSE.name &&
                    it.monthYear.length >= 4
            }
            .groupBy { it.monthYear.take(4) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .toSortedMap(reverseOrder())

        MoneySummary(
            totalCollected = collected,
            totalExpenses = expenses,
            netClubFund = collected - expenses,
            totalPending = pending,
            monthlyTotals = monthly,
            yearlyTotals = yearly
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MoneySummary())

    val galleryState: StateFlow<UiState<List<GalleryPhoto>>> =
        repository.observeGalleryPhotos().toUiStateFlow("gallery photos") { snap ->
            val currentIds = snap.items.map { it.id }.toSet()
            if (!initialGalleryLoaded) {
                initialGalleryLoaded = true
                knownGalleryIds = currentIds
            } else {
                val added = snap.items.filter { it.id !in knownGalleryIds }
                knownGalleryIds = currentIds
                if (added.isNotEmpty() && settingsState.value.notifyGallery) {
                    val photo = added.first()
                    notificationHelper.notifyClubUpdate(
                        title = "New Club Photo • ${photo.album}",
                        body = photo.title,
                        notificationId = 3001 + photo.id.hashCode()
                    )
                }
            }
        }

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repository.observeAnnouncements().toUiStateFlow("announcements") { snap ->
            val currentIds = snap.items.map { it.id }.toSet()
            if (!initialAnnouncementsLoaded) {
                initialAnnouncementsLoaded = true
                knownAnnouncementIds = currentIds
            } else {
                val added = snap.items.filter { it.id !in knownAnnouncementIds }
                knownAnnouncementIds = currentIds
                if (added.isNotEmpty()) {
                    val notice = added.first()
                    val cat = AnnouncementCategory.fromRaw(notice.category)
                    val allowed = when (cat) {
                        AnnouncementCategory.MATCH -> settingsState.value.notifyMatches
                        AnnouncementCategory.FINANCE -> settingsState.value.notifyFinance
                        AnnouncementCategory.GALLERY -> settingsState.value.notifyGallery
                        else -> settingsState.value.notifyNotices
                    }
                    if (allowed) {
                        notificationHelper.notifyClubUpdate(
                            title = "S.D.Y.C Uparsholi • ${notice.title}",
                            body = notice.body,
                            notificationId = 2001 + notice.id.hashCode()
                        )
                    }
                }
            }
        }

    val clubInfoState: StateFlow<UiState<ClubInfo>> =
        repository.observeClubInfo().toUiStateFlow("club profile")

    val clubDesignState: StateFlow<UiState<ClubDesignConfig>> =
        repository.observeClubDesign().toUiStateFlow("app design")

    val syncStatus: StateFlow<ClubSyncStatus> = combine(
        isOnline,
        _syncFromCache,
        _hasPendingWrites,
        settingsState
    ) { online, fromCache, pending, settings ->
        ClubSyncStatus(
            isOnline = online,
            isUsingCache = fromCache || !online,
            hasPendingWrites = pending,
            lastSyncedEpochMs = settings.lastSyncedEpochMs
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ClubSyncStatus())

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    // ---- Admin Unlock & Password Management ----

    fun unlockAdminWithPassword(password: String, onResult: (Boolean, String?) -> Unit) {
        val user = auth.currentUser
        if (!GoogleAuthHelper.isVerifiedOwner(user)) {
            onResult(false, "Please sign in with the verified Admin Google account (${GoogleAuthHelper.OWNER_EMAIL}) first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.verifyAndUnlockAdminPassword(password)
            _isBusy.value = false
            result.fold(
                onSuccess = { valid ->
                    _isAdminUnlocked.value = valid
                    if (valid) {
                        emitMessage("Admin mode unlocked for S.D.Y.C Uparsholi")
                        onResult(true, null)
                    } else {
                        onResult(false, "Incorrect Admin password.")
                    }
                },
                onFailure = { err ->
                    onResult(false, err.localizedMessage ?: "Verification failed.")
                }
            )
        }
    }

    fun lockAdminSession() {
        _isAdminUnlocked.value = false
        _aiUiState.value = AdminAiUiState.Idle
    }

    fun changeAdminPassword(
        currentPassword: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (!_isAdminUnlocked.value) {
            onResult(false, "Only unlocked Admin can change the password.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.changeAdminPassword(currentPassword, newPassword)
            _isBusy.value = false
            result.fold(
                onSuccess = {
                    emitMessage("Admin password updated securely.")
                    onResult(true, "Password updated successfully.")
                },
                onFailure = { err ->
                    onResult(false, err.localizedMessage ?: "Could not update password.")
                }
            )
        }
    }

    // ---- Mutations (Admin Only) ----

    fun saveMember(member: Member, onDone: () -> Unit = {}) {
        runMutation("Member saved") {
            repository.saveMember(member)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteMember(memberId: String) {
        runMutation("Member removed") {
            repository.deleteMember(memberId)
        }
    }

    fun saveGame(game: Game, onDone: () -> Unit = {}) {
        runMutation("Match record saved") {
            val res = repository.saveGame(game)
            if (res.isSuccess && game.id.isBlank() && settingsState.value.notifyMatches) {
                notificationHelper.notifyClubUpdate(
                    title = "Match Update: S.D.Y.C vs ${game.opponent}",
                    body = "${GameStatus.fromRaw(game.status).label} • ${game.venue} (${game.matchDate})",
                    notificationId = 1001 + game.opponent.hashCode()
                )
            }
            res
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteGame(gameId: String) {
        runMutation("Match record deleted") {
            repository.deleteGame(gameId)
        }
    }

    fun saveFixture(fixture: Fixture, onDone: () -> Unit = {}) {
        runMutation("Fixture saved") {
            val res = repository.saveFixture(fixture)
            if (res.isSuccess && fixture.id.isBlank() && settingsState.value.notifyFixtures) {
                notificationHelper.notifyClubUpdate(
                    title = "New Fixture: vs ${fixture.opponent}",
                    body = "${fixture.matchDate} at ${fixture.matchTime} • ${fixture.venue}",
                    notificationId = 1501 + fixture.opponent.hashCode()
                )
            }
            res
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteFixture(fixtureId: String) {
        runMutation("Fixture deleted") {
            repository.deleteFixture(fixtureId)
        }
    }

    fun sendFixtureReminder(fixture: Fixture) {
        if (!notificationHelper.hasNotificationPermission()) {
            emitMessage("Please enable notifications in Settings to receive fixture reminders.")
            return
        }
        notificationHelper.notifyClubUpdate(
            title = "Match Reminder: S.D.Y.C vs ${fixture.opponent}",
            body = "${fixture.tournament} • ${fixture.matchDate} at ${fixture.matchTime} (${fixture.venue})",
            notificationId = 5000 + fixture.id.hashCode()
        )
        emitMessage("Fixture reminder sent for vs ${fixture.opponent}")
    }

    fun saveMoneyRecord(record: MoneyRecord, onDone: () -> Unit = {}) {
        runMutation("Payment record saved") {
            repository.saveMoneyRecord(record)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteMoneyRecord(recordId: String) {
        runMutation("Payment record deleted") {
            repository.deleteMoneyRecord(recordId)
        }
    }

    fun saveGalleryPhoto(photo: GalleryPhoto, onDone: () -> Unit = {}) {
        runMutation("Photo uploaded to ${photo.album}") {
            repository.saveGalleryPhoto(photo)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteGalleryPhoto(photoId: String) {
        runMutation("Photo deleted") {
            repository.deleteGalleryPhoto(photoId)
        }
    }

    fun downloadGalleryPhoto(context: Context, photo: GalleryPhoto) {
        viewModelScope.launch {
            val base64 = photo.photoBase64
            if (base64.isNullOrBlank()) {
                emitMessage("Photo available via external link: ${photo.photoUrl ?: "N/A"}")
                return@launch
            }
            val result = ImageCodec.saveBase64ImageToPictures(context, base64, photo.title)
            result.fold(
                onSuccess = { msg -> emitMessage(msg) },
                onFailure = { err -> emitMessage(err.localizedMessage ?: "Failed to save photo") }
            )
        }
    }

    fun saveAnnouncement(announcement: Announcement, onDone: () -> Unit = {}) {
        runMutation("Announcement published") {
            repository.saveAnnouncement(announcement)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun deleteAnnouncement(announcementId: String) {
        runMutation("Announcement deleted") {
            repository.deleteAnnouncement(announcementId)
        }
    }

    fun saveClubInfo(clubInfo: ClubInfo, onDone: () -> Unit = {}) {
        runMutation("Club details updated") {
            repository.saveClubInfo(clubInfo)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    // ---- Admin-Only AI Design & Club Studio ----

    private fun isVerifiedAdminSession(): Boolean =
        _isAdminUnlocked.value && GoogleAuthHelper.isVerifiedOwner(auth.currentUser)

    fun clearAiState() {
        _aiUiState.value = AdminAiUiState.Idle
    }

    fun runAiDesignBuilder(prompt: String, attachedBitmap: Bitmap? = null) {
        if (!isVerifiedAdminSession()) {
            _aiUiState.value = AdminAiUiState.Error("Admin authentication required to use AI Studio.")
            return
        }
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            emitMessage("Please enter a design or club content instruction for AI.")
            return
        }
        val currentDesign = (clubDesignState.value as? UiState.Success)?.data ?: ClubDesignConfig()
        val currentInfo = (clubInfoState.value as? UiState.Success)?.data ?: ClubInfo()

        viewModelScope.launch {
            _aiUiState.value = AdminAiUiState.Working("AI Architect is analyzing your app...")
            try {
                val proposal = aiService.generateDesignAndModelProposal(
                    prompt = cleanPrompt,
                    currentDesign = currentDesign,
                    currentInfo = currentInfo,
                    attachedBitmap = attachedBitmap,
                    onStatusProgress = { progress ->
                        _aiUiState.value = AdminAiUiState.Working(progress)
                    }
                )
                _aiUiState.value = AdminAiUiState.ProposalReady(proposal)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ClubVM", "AI design generation failed", e)
                _aiUiState.value = AdminAiUiState.Error(
                    e.localizedMessage ?: "AI could not generate the design right now. Please try again."
                )
            }
        }
    }

    fun runAiAdvisorChat(prompt: String, attachedBitmap: Bitmap? = null) {
        if (!isVerifiedAdminSession()) {
            _aiUiState.value = AdminAiUiState.Error("Admin authentication required to use AI Studio.")
            return
        }
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            emitMessage("Please enter a question for the AI Club Advisor.")
            return
        }
        val currentDesign = (clubDesignState.value as? UiState.Success)?.data ?: ClubDesignConfig()
        val currentInfo = (clubInfoState.value as? UiState.Success)?.data ?: ClubInfo()
        val memberCount = (membersState.value as? UiState.Success)?.data?.size ?: 0
        val gameCount = (gamesState.value as? UiState.Success)?.data?.size ?: 0
        val fixtureCount = (fixturesState.value as? UiState.Success)?.data?.size ?: 0
        val netFund = moneySummaryState.value.netClubFund.toLong()
        val contextSummary = "Members: $memberCount, Games: $gameCount, Fixtures: $fixtureCount, Net Club Fund: ₹$netFund"

        viewModelScope.launch {
            _aiUiState.value = AdminAiUiState.Working("Thinking...", "")
            try {
                val finalAnswer = aiService.streamClubAdvisorResponse(
                    prompt = cleanPrompt,
                    currentDesign = currentDesign,
                    currentInfo = currentInfo,
                    clubContextSummary = contextSummary,
                    attachedBitmap = attachedBitmap,
                    onChunk = { partial ->
                        _aiUiState.value = AdminAiUiState.Working("Streaming response...", partial)
                    }
                )
                _aiUiState.value = AdminAiUiState.ChatReply(
                    finalAnswer.ifBlank { "No response received." }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("ClubVM", "AI advisor chat failed", e)
                _aiUiState.value = AdminAiUiState.Error(
                    e.localizedMessage ?: "AI Advisor request failed. Please try again."
                )
            }
        }
    }

    fun applyAiProposal(proposal: AiDesignProposal) {
        if (!isVerifiedAdminSession()) {
            emitMessage("Only unlocked Admin can apply AI changes.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val errors = mutableListOf<String>()
            val appliedParts = mutableListOf<String>()

            proposal.updatedDesign?.let { design ->
                repository.saveClubDesign(design).fold(
                    onSuccess = { appliedParts.add("app design") },
                    onFailure = { errors.add("Design: ${it.localizedMessage ?: "failed"}") }
                )
            }
            proposal.updatedClubInfo?.let { info ->
                repository.saveClubInfo(info).fold(
                    onSuccess = { appliedParts.add("club profile") },
                    onFailure = { errors.add("Club info: ${it.localizedMessage ?: "failed"}") }
                )
            }
            proposal.draftAnnouncement?.let { notice ->
                repository.saveAnnouncement(notice).fold(
                    onSuccess = { appliedParts.add("announcement") },
                    onFailure = { errors.add("Announcement: ${it.localizedMessage ?: "failed"}") }
                )
            }
            proposal.draftFixture?.let { fixture ->
                repository.saveFixture(fixture).fold(
                    onSuccess = { appliedParts.add("fixture") },
                    onFailure = { errors.add("Fixture: ${it.localizedMessage ?: "failed"}") }
                )
            }
            proposal.draftGame?.let { game ->
                repository.saveGame(game).fold(
                    onSuccess = { appliedParts.add("match record") },
                    onFailure = { errors.add("Game: ${it.localizedMessage ?: "failed"}") }
                )
            }

            _isBusy.value = false
            if (errors.isEmpty()) {
                val summary = if (appliedParts.isEmpty()) {
                    "No model changes to apply."
                } else {
                    "Applied & synced live: ${appliedParts.joinToString(", ")}"
                }
                emitMessage(summary)
                _aiUiState.value = AdminAiUiState.Idle
            } else {
                emitMessage("Some updates failed: ${errors.joinToString("; ")}")
            }
        }
    }

    fun saveClubDesign(config: ClubDesignConfig, onDone: () -> Unit = {}) {
        runMutation("Live app design updated & synced") {
            repository.saveClubDesign(config)
        }.invokeOnCompletion { if (it == null) onDone() }
    }

    fun resetClubDesignToDefault() {
        runMutation("Restored default S.D.Y.C Uparsholi theme & layout") {
            repository.saveClubDesign(ClubDesignConfig())
        }
    }

    fun exportBackup(onJsonReady: (String) -> Unit) {
        if (!_isAdminUnlocked.value) {
            emitMessage("Admin login required to export club backup.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.exportClubBackupJson()
            _isBusy.value = false
            result.fold(
                onSuccess = { json -> onJsonReady(json) },
                onFailure = { err -> emitMessage(err.localizedMessage ?: "Backup failed") }
            )
        }
    }

    // ---- Preferences ----

    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { prefs.setDarkMode(enabled) }
    fun setNotifyMatches(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyMatches(enabled) }
    fun setNotifyFixtures(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyFixtures(enabled) }
    fun setNotifyGallery(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyGallery(enabled) }
    fun setNotifyNotices(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyNotices(enabled) }
    fun setNotifyFinance(enabled: Boolean) = viewModelScope.launch { prefs.setNotifyFinance(enabled) }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) =
        viewModelScope.launch {
            if (!_isAdminUnlocked.value) {
                emitMessage("View-only mode: Admin login required to edit.")
                return@launch
            }
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.fold(
                onSuccess = { emitMessage(successMessage) },
                onFailure = { err -> emitMessage(err.localizedMessage ?: "Operation failed") }
            )
        }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        networkMonitor.release()
    }
}

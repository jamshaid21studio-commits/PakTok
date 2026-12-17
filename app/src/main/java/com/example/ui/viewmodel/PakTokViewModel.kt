package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.PakTokRepository
import com.example.data.model.AppNotification
import com.example.data.model.FeedPost
import com.example.data.model.FeedTab
import com.example.data.model.GiftOption
import com.example.data.model.UserProfile
import com.example.data.model.UserVideo
import com.example.data.model.VideoComment
import com.example.data.model.WalletTransaction
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class PakTokViewModel(
    private val repository: PakTokRepository,
    private val currentUserId: String,
    authDisplayName: String?,
    initialPhoneNumber: String? = null,
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _soundEnabled = MutableStateFlow(false)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _selectedUploadSound = MutableStateFlow("Original Awaz (Apni)")
    val selectedUploadSound: StateFlow<String> = _selectedUploadSound.asStateFlow()

    private val _selectedFeedTab = MutableStateFlow(FeedTab.FOR_YOU)
    val selectedFeedTab: StateFlow<FeedTab> = _selectedFeedTab.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, authDisplayName, initialPhoneNumber)
                .onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Profile initialization failed")
                }
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(profile ?: UserProfile(userId = currentUserId))
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val userVideosFlow = repository.observeUserVideos(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing videos", firestoreError ?: error)
            emit(emptyList())
        }

    val userVideosState: StateFlow<List<UserVideo>> = userVideosFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val allFeedPosts: StateFlow<List<FeedPost>> = combine(
        userVideosFlow,
        profileState,
    ) { uploaded, profState ->
        val profileHandle = (profState as? UiState.Success)?.data?.username?.ifBlank { "@creator" } ?: "@creator"
        val profileVerified = (profState as? UiState.Success)?.data?.blueTickVerified ?: true

        uploaded.map { vid ->
            FeedPost(
                id = vid.id,
                creatorHandle = vid.creatorHandle.ifEmpty { profileHandle },
                creatorVerified = profileVerified,
                avatarUrl = "",
                title = vid.title,
                hashtags = vid.hashtags,
                soundLabel = vid.soundLabel,
                videoUri = vid.videoUri,
                likesCount = vid.likesCount,
                commentsCount = vid.commentsCount,
                likedByMe = vid.likedByMe,
                followingCreator = false,
                isUserUploaded = true,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val feedPosts: StateFlow<List<FeedPost>> = combine(
        allFeedPosts,
        _selectedFeedTab,
    ) { posts, tab ->
        when (tab) {
            FeedTab.FOR_YOU -> posts
            FeedTab.FOLLOWING -> posts.filter { it.followingCreator }
            FeedTab.FRIENDS -> posts.filter { it.followingCreator && it.likedByMe }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val commentsState: StateFlow<List<VideoComment>> = repository.observeComments(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing comments", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val transactionsState: StateFlow<List<WalletTransaction>> = repository.observeTransactions(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing transactions", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val notificationsState: StateFlow<List<AppNotification>> = repository.observeNotifications(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing notifications", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    val unreadNotificationsCount: StateFlow<Int> = notificationsState
        .map { list -> list.count { it.unread } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0,
        )

    fun selectFeedTab(tab: FeedTab) {
        _selectedFeedTab.value = tab
    }

    fun enableSound() {
        _soundEnabled.value = true
    }

    fun toggleSound() {
        _soundEnabled.value = !_soundEnabled.value
    }

    fun selectSoundForUpload(soundLabel: String) {
        _selectedUploadSound.value = soundLabel
    }

    fun markNotificationsRead() {
        val unreadIds = notificationsState.value.filter { it.unread }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    private fun currentProfileOrNull(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun saveAccount(
        displayName: String,
        username: String,
        phoneNumber: String,
        paymentMethod: String,
        paymentNumber: String,
        bio: String,
        onComplete: () -> Unit,
    ) {
        if (paymentNumber.isNotBlank() && paymentNumber.trim().length < 10) {
            _toastEvents.tryEmit("Sahi payout number likho! Ex: 03001234567")
            return
        }
        viewModelScope.launch {
            repository.saveAccountDetails(
                userId = currentUserId,
                displayName = displayName,
                username = username,
                phoneNumber = phoneNumber,
                bio = bio,
                paymentMethod = if (paymentNumber.isBlank()) "" else paymentMethod,
                paymentNumber = paymentNumber,
            ).onSuccess {
                _toastEvents.tryEmit("Mubarak! Account save ho gaya")
                onComplete()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Account save nahi ho saka")
            }
        }
    }

    fun savePrivacy(
        videoVisibility: String,
        comments: String,
        downloadAllowed: Boolean,
        giftsFrom: String,
        messagesFrom: String,
        accountPrivate: Boolean,
        onComplete: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.savePrivacySettings(
                userId = currentUserId,
                videoVisibility = videoVisibility,
                comments = comments,
                downloadAllowed = downloadAllowed,
                giftsFrom = giftsFrom,
                messagesFrom = messagesFrom,
                accountPrivate = accountPrivate,
            ).onSuccess {
                _toastEvents.tryEmit("Privacy Settings save ho gayi")
                onComplete()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Privacy update fail hui")
            }
        }
    }

    fun claimDailyReward() {
        val profile = currentProfileOrNull() ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (profile.lastDailyClaimDay == today) {
            _toastEvents.tryEmit("Aaj ka reward le liya! Kal aana")
            return
        }
        viewModelScope.launch {
            repository.updateWalletAndRecordTransaction(
                userId = currentUserId,
                newCoins = profile.coins + 50L,
                newTotalEarned = profile.totalEarned + 50L,
                txType = "DAILY_REWARD",
                deltaCoins = 50L,
                description = "Daily Reward claimed (+50 Coins)",
                lastDailyClaimDay = today,
                notificationTitle = "Daily Reward Claimed!",
                notificationType = "WALLET",
            ).onSuccess {
                _toastEvents.tryEmit("50 FREE Coins mil gaye!")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Reward claim fail hua")
            }
        }
    }

    fun likePost(post: FeedPost, forceDoubleTap: Boolean = false) {
        val profile = currentProfileOrNull() ?: return
        if (forceDoubleTap && !_soundEnabled.value) {
            _soundEnabled.value = true
        }
        viewModelScope.launch {
            val nextLiked = if (forceDoubleTap) true else !post.likedByMe
            val delta = if (nextLiked && !post.likedByMe) 1L else if (!nextLiked && post.likedByMe) -1L else 0L
            val newLikes = (post.likesCount + delta).coerceAtLeast(0L)
            repository.updateUserVideoCounts(
                userId = currentUserId,
                videoId = post.id,
                likesCount = newLikes,
                commentsCount = post.commentsCount,
                likedByMe = nextLiked,
            )
            if (delta > 0L) {
                repository.updateWalletAndRecordTransaction(
                    userId = currentUserId,
                    newCoins = profile.coins + 2L,
                    newTotalEarned = profile.totalEarned + 2L,
                    txType = "LIKE_BONUS",
                    deltaCoins = 2L,
                    description = "Liked ${post.title.take(30)}",
                    newLikesCount = profile.likesCount + 1L,
                )
            }
        }
    }

    fun postComment(post: FeedPost, commentText: String) {
        val profile = currentProfileOrNull() ?: return
        val trimmed = commentText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.addComment(
                userId = currentUserId,
                videoId = post.id,
                authorHandle = profile.username,
                text = trimmed,
            ).onSuccess {
                repository.updateUserVideoCounts(
                    userId = currentUserId,
                    videoId = post.id,
                    likesCount = post.likesCount,
                    commentsCount = post.commentsCount + 1L,
                    likedByMe = post.likedByMe,
                )
                repository.updateWalletAndRecordTransaction(
                    userId = currentUserId,
                    newCoins = profile.coins + 5L,
                    newTotalEarned = profile.totalEarned + 5L,
                    txType = "COMMENT_BONUS",
                    deltaCoins = 5L,
                    description = "Commented on ${post.creatorHandle}",
                    notificationTitle = "New Comment (+5 Coins)",
                    notificationType = "COMMENT",
                )
                _toastEvents.tryEmit("Comment post ho gaya! +5 Coins")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Comment fail hua")
            }
        }
    }

    fun sendGift(gift: GiftOption, onSuccess: () -> Unit) {
        val profile = currentProfileOrNull() ?: return
        if (profile.coins < gift.costCoins) {
            _toastEvents.tryEmit("Coins kam hain! Abhi ${profile.coins} Coins hain.")
            return
        }
        viewModelScope.launch {
            repository.updateWalletAndRecordTransaction(
                userId = currentUserId,
                newCoins = profile.coins - gift.costCoins,
                newTotalEarned = profile.totalEarned,
                txType = "GIFT_SENT",
                deltaCoins = -gift.costCoins,
                description = "Sent ${gift.emoji} ${gift.label} gift",
                notificationTitle = "Gift Sent",
                notificationType = "GIFT",
            ).onSuccess {
                _toastEvents.tryEmit("Wah! ${gift.emoji} ${gift.label} Gift bhej diya!")
                onSuccess()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Gift send nahi ho saka")
            }
        }
    }

    fun buyCoins(amount: Long) {
        val profile = currentProfileOrNull() ?: return
        if (amount <= 0L) return
        viewModelScope.launch {
            repository.updateWalletAndRecordTransaction(
                userId = currentUserId,
                newCoins = profile.coins + amount,
                newTotalEarned = profile.totalEarned,
                txType = "COINS_BOUGHT",
                deltaCoins = amount,
                description = "Added $amount Coins to wallet",
                notificationTitle = "Coins Added",
                notificationType = "WALLET",
            ).onSuccess {
                _toastEvents.tryEmit("$amount Coins add ho gaye!")
            }
        }
    }

    fun withdrawCoins(onNeedAccount: () -> Unit, onSuccess: () -> Unit) {
        val profile = currentProfileOrNull() ?: return
        if (profile.paymentNumber.isBlank() || profile.paymentMethod.isBlank()) {
            _toastEvents.tryEmit("Pehle Mera Account me JazzCash / Easypaisa number lagao.")
            onNeedAccount()
            return
        }
        if (profile.coins < 1000L) {
            _toastEvents.tryEmit("Withdraw ke liye 1000 Coins chahiye! Abhi ${profile.coins} hain.")
            return
        }
        val payoutAmount = profile.coins
        viewModelScope.launch {
            repository.updateWalletAndRecordTransaction(
                userId = currentUserId,
                newCoins = 0L,
                newTotalEarned = profile.totalEarned,
                txType = "WITHDRAW",
                deltaCoins = -payoutAmount,
                description = "Withdrew Rs.$payoutAmount to ${profile.paymentMethod} (${profile.paymentNumber})",
                notificationTitle = "Withdraw Successful!",
                notificationType = "WALLET",
            ).onSuccess {
                _toastEvents.tryEmit("Mubarak! Rs.$payoutAmount ${profile.paymentMethod} (${profile.paymentNumber}) pe bhej diye!")
                onSuccess()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Withdraw fail hua")
            }
        }
    }

    fun addLiveGift(amount: Long) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.updateWalletAndRecordTransaction(
                userId = currentUserId,
                newCoins = profile.coins + amount,
                newTotalEarned = profile.totalEarned + amount,
                txType = "LIVE_GIFT",
                deltaCoins = amount,
                description = "Received $amount Coins LIVE gift",
                notificationTitle = "LIVE Gift Received!",
                notificationType = "GIFT",
            ).onSuccess {
                _toastEvents.tryEmit("$amount Coins ka LIVE Gift mila!")
            }
        }
    }

    fun uploadNewVideo(
        title: String,
        hashtags: String,
        soundLabel: String,
        localVideoUri: String,
        onUploaded: () -> Unit,
    ) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.uploadVideo(
                userId = currentUserId,
                title = title,
                hashtags = hashtags,
                soundLabel = soundLabel,
                creatorHandle = profile.username,
                videoUri = localVideoUri,
                currentCoins = profile.coins,
                currentTotalEarned = profile.totalEarned,
            ).onSuccess {
                _selectedFeedTab.value = FeedTab.FOR_YOU
                _toastEvents.tryEmit("Video Post Ho Gayi! +20 Coins")
                onUploaded()
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Upload fail hua")
            }
        }
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "PakTokVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

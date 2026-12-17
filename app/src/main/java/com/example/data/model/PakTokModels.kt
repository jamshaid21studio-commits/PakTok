package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FeedTab(val label: String) {
    FOLLOWING("Following"),
    FRIENDS("Friends"),
    FOR_YOU("For You"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val phoneNumber: String = "",
    val bio: String = "",
    val paymentMethod: String = "",
    val paymentNumber: String = "",
    val coins: Long = 100L,
    val totalEarned: Long = 0L,
    val lastDailyClaimDay: String = "",
    val blueTickVerified: Boolean = true,
    val followingCount: Long = 0L,
    val followersCount: Long = 0L,
    val likesCount: Long = 0L,
    val privacyVideoVisibility: String = "Sub Log",
    val privacyComments: String = "Sub Log",
    val privacyDownloadAllowed: Boolean = true,
    val privacyGiftsFrom: String = "Sub Log",
    val privacyMessagesFrom: String = "Sub Log",
    val privacyAccountPrivate: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserVideo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val hashtags: String = "",
    val soundLabel: String = "",
    val creatorHandle: String = "",
    val videoUri: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val likedByMe: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "DAILY_REWARD",
    val amountCoins: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val notifType: String = "WELCOME",
    val title: String = "",
    val message: String = "",
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class FeedPost(
    val id: String,
    val creatorHandle: String,
    val creatorVerified: Boolean,
    val avatarUrl: String,
    val title: String,
    val hashtags: String,
    val soundLabel: String,
    val videoUri: String,
    val likesCount: Long,
    val commentsCount: Long,
    val likedByMe: Boolean,
    val followingCreator: Boolean,
    val isUserUploaded: Boolean,
)

data class SoundTrack(
    val id: String,
    val category: String,
    val name: String,
    val artist: String,
    val uses: String,
)

data class GiftOption(
    val id: String,
    val emoji: String,
    val label: String,
    val costCoins: Long,
)

object StarterData {
    val soundCategories: List<Pair<String, String>> = listOf(
        "all" to "Sab",
        "naat" to "Naat",
        "hamd" to "Hamd",
        "qawali" to "Qawali",
        "nasheed" to "Nasheed",
        "islamic" to "Islamic",
        "punjabi" to "Punjabi",
        "urdu" to "Urdu Song",
        "english" to "English",
        "funny" to "Funny",
    )

    val soundLibrary: List<SoundTrack> = listOf(
        SoundTrack("s1", "naat", "Mustafa Jaan e Rehmat", "Naat", "125K"),
        SoundTrack("s2", "naat", "Mere Nabi Pyare Nabi", "Naat", "98K"),
        SoundTrack("s3", "naat", "Balaghal Ula Bi Kamalihi", "Naat", "210K"),
        SoundTrack("s4", "naat", "Faslon Ko Takalluf", "Naat", "45K"),
        SoundTrack("s5", "naat", "Koi Saleeqa Hai Arzoo Ka", "Naat", "67K"),
        SoundTrack("s6", "naat", "Mere Aaqa Aao Ke Muddat Hui", "Naat", "54K"),
        SoundTrack("s7", "hamd", "Allah Hoo Allah Hoo", "Hamd", "180K"),
        SoundTrack("s8", "hamd", "Tu Kuja Man Kuja", "Hamd", "120K"),
        SoundTrack("s9", "hamd", "Ya Rab Meri Soi Hui Taqdeer Jaga De", "Hamd", "90K"),
        SoundTrack("s10", "qawali", "Allah Hoo", "Nusrat Fateh Ali Khan", "500K"),
        SoundTrack("s11", "qawali", "Dum Mast Qalandar", "Nusrat Fateh Ali Khan", "380K"),
        SoundTrack("s12", "qawali", "Mera Piya Ghar Aaya", "Nusrat Fateh Ali Khan", "290K"),
        SoundTrack("s13", "qawali", "Tumhe Dillagi Bhool Jani", "Rahat Fateh", "150K"),
        SoundTrack("s14", "qawali", "Sanson Ki Mala", "Nusrat Fateh Ali Khan", "220K"),
        SoundTrack("s15", "qawali", "Aaj Rang Hai", "Qawali", "110K"),
        SoundTrack("s16", "nasheed", "Labbaik Allahumma Labbaik", "Nasheed", "300K"),
        SoundTrack("s17", "nasheed", "Muhammad Nabina", "Nasheed", "140K"),
        SoundTrack("s18", "nasheed", "Ya Nabi Salam Alaika", "Nasheed", "200K"),
        SoundTrack("s19", "islamic", "Azaan - Beautiful Azaan", "Islamic", "250K"),
        SoundTrack("s20", "islamic", "Quran Tilawat - Surah Rahman", "Islamic", "400K"),
        SoundTrack("s21", "islamic", "Durood Sharif", "Islamic", "350K"),
        SoundTrack("s22", "punjabi", "Punjabi Beat - Sidhu Moose Wala", "Punjabi", "1M"),
        SoundTrack("s23", "punjabi", "295 - Sidhu Moose Wala", "Punjabi", "800K"),
        SoundTrack("s24", "punjabi", "Levels - Sidhu Moose Wala", "Punjabi", "700K"),
        SoundTrack("s25", "punjabi", "Challa - Gurdas Maan", "Punjabi", "450K"),
        SoundTrack("s26", "punjabi", "Billo - Shubh", "Punjabi", "500K"),
        SoundTrack("s27", "punjabi", "Dhol Beat - Shaadi", "Punjabi", "600K"),
        SoundTrack("s28", "urdu", "Tere Bin - Atif Aslam", "Urdu Song", "800K"),
        SoundTrack("s29", "urdu", "O Re Piya - Rahat Fateh", "Urdu Song", "600K"),
        SoundTrack("s30", "urdu", "Pasoori - Coke Studio", "Urdu Song", "900K"),
        SoundTrack("s31", "urdu", "Kahani Suno - Kaifi Khalil", "Urdu Song", "750K"),
        SoundTrack("s32", "urdu", "Mera Dil - Bilal Saeed", "Urdu Song", "400K"),
        SoundTrack("s33", "urdu", "Baazi - Arooj Aftab", "Urdu Song", "200K"),
        SoundTrack("s34", "english", "Shape Of You - Ed Sheeran", "English", "1.2M"),
        SoundTrack("s35", "english", "Calm Down - Rema", "English", "900K"),
        SoundTrack("s36", "english", "Perfect - Ed Sheeran", "English", "700K"),
        SoundTrack("s37", "funny", "Meme Sound - Oh No", "Funny", "300K"),
        SoundTrack("s38", "funny", "Viral Laugh", "Funny", "120K"),
        SoundTrack("s39", "funny", "Funny Dhol - Meme", "Funny", "180K"),
        SoundTrack("s40", "funny", "Aray Bhai Bhai Sound", "Funny", "250K"),
    )

    val giftCatalog: List<GiftOption> = listOf(
        GiftOption("rose", "🌹", "Rose", 10L),
        GiftOption("dil", "❤️", "Dil", 50L),
        GiftOption("fire", "🔥", "Fire", 100L),
        GiftOption("crown", "👑", "Crown", 500L),
        GiftOption("car", "🚗", "Car", 1000L),
        GiftOption("diamond", "💎", "Diamond", 5000L),
    )
}

package com.socialbazar.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.socialbazar.app.data.model.AlertItem
import com.socialbazar.app.data.model.HomeFeed
import com.socialbazar.app.data.model.LeaderboardEntry
import com.socialbazar.app.data.model.PageSubmission
import com.socialbazar.app.data.model.Review
import com.socialbazar.app.data.model.ShopPage
import com.socialbazar.app.data.model.SortOption
import com.socialbazar.app.data.model.SubmissionStatus
import com.socialbazar.app.data.model.UserProfile
import com.socialbazar.app.data.model.VerificationBadge
import com.socialbazar.app.data.paging.PagesPagingSource
import com.socialbazar.app.util.FacebookUrlNormalizer
import com.socialbazar.app.util.GamificationCalculator
import com.socialbazar.app.util.ProcessedProofImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class BazarRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {

    /**
     * Single-document read cost optimization: fetches pre-computed `meta/home_feed`.
     * Returns an empty fallback feed if the document hasn't been seeded yet.
     */
    suspend fun fetchHomeFeed(): HomeFeed {
        return try {
            val snap = firestore.collection("meta").document("home_feed").get().await()
            if (snap.exists()) {
                snap.toObject(HomeFeed::class.java) ?: HomeFeed()
            } else {
                HomeFeed()
            }
        } catch (_: Exception) {
            HomeFeed()
        }
    }

    fun pagedPages(
        searchQuery: String,
        category: String?,
        subCategory: String?,
        tag: String?,
        sortOption: SortOption,
        azLetter: String?
    ): Flow<PagingData<ShopPage>> {
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = {
                PagesPagingSource(
                    firestore = firestore,
                    searchQuery = searchQuery,
                    category = category,
                    subCategory = subCategory,
                    tag = tag,
                    sortOption = sortOption,
                    azLetter = azLetter
                )
            }
        ).flow
    }

    suspend fun getPageDetail(pageId: String): ShopPage? {
        return try {
            val snap = firestore.collection("pages").document(pageId).get().await()
            snap.toObject(ShopPage::class.java)?.copy(id = snap.id)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getReviewsForPage(pageId: String): List<Review> {
        return try {
            firestore.collection("pages").document(pageId)
                .collection("reviews")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(Review::class.java)?.copy(id = it.id) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * O(1) duplicate check against `page_slugs/{normalizedFbKey}`.
     * Returns existing `pageId` if found, null otherwise.
     */
    suspend fun checkExistingPageByUrl(rawFbUrl: String): String? {
        val key = FacebookUrlNormalizer.normalizeToKey(rawFbUrl)
        if (key.isEmpty()) return null
        return try {
            val snap = firestore.collection("page_slugs").document(key).get().await()
            if (snap.exists()) snap.getString("pageId") else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun submitNewPage(
        userId: String,
        pageName: String,
        facebookUrl: String,
        category: String,
        subCategory: String,
        tags: List<String>,
        location: String,
        phone: String,
        description: String,
        coverBytes: ByteArray?
    ): Result<String> = runCatching {
        val key = FacebookUrlNormalizer.normalizeToKey(facebookUrl)
        require(key.isNotEmpty()) { "Invalid Facebook URL." }

        val submissionId = UUID.randomUUID().toString()
        var coverUrl = ""
        if (coverBytes != null) {
            val ref = storage.reference.child("page_covers/$submissionId.webp")
            ref.putBytes(coverBytes, StorageMetadata.Builder().setContentType("image/webp").build()).await()
            coverUrl = ref.downloadUrl.await().toString()
        }

        val submission = mapOf(
            "id" to submissionId,
            "userId" to userId,
            "pageName" to pageName.trim(),
            "facebookUrl" to facebookUrl.trim(),
            "normalizedFbKey" to key,
            "category" to category,
            "subCategory" to subCategory,
            "tags" to tags.map { it.trim() }.filter { it.isNotEmpty() },
            "location" to location.trim(),
            "phone" to phone.trim(),
            "description" to description.trim(),
            "coverImageUrl" to coverUrl,
            "status" to SubmissionStatus.PENDING.name,
            "createdAt" to Timestamp.now()
        )
        firestore.collection("page_submissions").document(submissionId).set(submission).await()
        submissionId
    }

    /**
     * Publishes a review instantly. If a processed proof image is attached, uploads it to
     * private admin-only Storage path `proofs/{YYYY-MM}/{reviewId}.webp` with SHA-256 metadata.
     */
    suspend fun submitReview(
        pageId: String,
        userId: String,
        userName: String,
        rating: Int,
        comment: String,
        proof: ProcessedProofImage?
    ): Result<VerificationBadge> = runCatching {
        val reviewId = UUID.randomUUID().toString()
        var proofPath: String? = null
        var badge = VerificationBadge.UNCONFIRMED

        if (proof != null) {
            val yearMonth = SimpleDateFormat("yyyy-MM", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Dhaka")
            }.format(Date())
            proofPath = "proofs/$yearMonth/$reviewId.webp"

            val metadata = StorageMetadata.Builder()
                .setContentType("image/webp")
                .setCustomMetadata("sha256", proof.sha256Hex)
                .setCustomMetadata("uploadedBy", userId)
                .build()

            storage.reference.child(proofPath).putBytes(proof.webpBytes, metadata).await()
            badge = VerificationBadge.PROOF_PENDING
        }

        val reviewData = hashMapOf(
            "id" to reviewId,
            "pageId" to pageId,
            "userId" to userId,
            "userName" to userName.ifBlank { "Member" },
            "rating" to rating.coerceIn(1, 5),
            "comment" to comment.trim(),
            "verificationStatus" to badge.name,
            "proofStoragePath" to proofPath,
            "proofSha256" to proof?.sha256Hex,
            "createdAt" to Timestamp.now()
        )

        firestore.collection("pages").document(pageId)
            .collection("reviews").document(reviewId)
            .set(reviewData)
            .await()

        badge
    }

    suspend fun toggleFavorite(userId: String, page: ShopPage, isCurrentlyFavorite: Boolean) {
        val ref = firestore.collection("users").document(userId)
            .collection("favorites").document(page.id)
        if (isCurrentlyFavorite) {
            ref.delete().await()
        } else {
            ref.set(
                mapOf(
                    "pageId" to page.id,
                    "name" to page.name,
                    "category" to page.category,
                    "weightedRating" to page.weightedRating,
                    "reviewCount" to page.reviewCount,
                    "savedAt" to Timestamp.now()
                )
            ).await()
        }
    }

    suspend fun isFavorite(userId: String, pageId: String): Boolean {
        return try {
            firestore.collection("users").document(userId)
                .collection("favorites").document(pageId)
                .get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchFavorites(userId: String): List<ShopPage> {
        return try {
            firestore.collection("users").document(userId)
                .collection("favorites")
                .orderBy("savedAt", Query.Direction.DESCENDING)
                .get().await()
                .documents.mapNotNull { doc ->
                    ShopPage(
                        id = doc.getString("pageId") ?: doc.id,
                        name = doc.getString("name") ?: "",
                        category = doc.getString("category") ?: "",
                        weightedRating = doc.getDouble("weightedRating") ?: 0.0,
                        reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt()
                    )
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun submitReport(userId: String, pageId: String, reason: String) {
        val data = mapOf(
            "userId" to userId,
            "pageId" to pageId,
            "reason" to reason.trim(),
            "status" to "OPEN",
            "createdAt" to Timestamp.now()
        )
        firestore.collection("reports").add(data).await()
    }

    suspend fun fetchAlerts(userId: String): List<AlertItem> {
        return try {
            firestore.collection("users").document(userId)
                .collection("alerts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get().await()
                .documents.mapNotNull { it.toObject(AlertItem::class.java)?.copy(id = it.id) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchUserProfile(userId: String): UserProfile? {
        return try {
            firestore.collection("users").document(userId).get().await()
                .toObject(UserProfile::class.java)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchMySubmissions(userId: String): List<PageSubmission> {
        return try {
            firestore.collection("page_submissions")
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get().await()
                .documents.mapNotNull { it.toObject(PageSubmission::class.java)?.copy(id = it.id) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchLeaderboardPreview(): List<LeaderboardEntry> {
        return try {
            firestore.collection("users")
                .orderBy("points", Query.Direction.DESCENDING)
                .limit(5)
                .get().await()
                .documents.mapIndexed { idx, doc ->
                    val pts = (doc.getLong("points") ?: 0L).toInt()
                    LeaderboardEntry(
                        rank = idx + 1,
                        displayName = doc.getString("displayName") ?: "Member",
                        points = pts,
                        level = GamificationCalculator.computeLevel(pts).level
                    )
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Records a rewarded ad completion UI event (production validates server-side via Asia/Dhaka date).
     */
    suspend fun recordRewardedAdWatch(userId: String, currentCount: Int): Result<Int> = runCatching {
        require(currentCount < GamificationCalculator.MAX_DAILY_REWARDED_ADS) {
            "Daily rewarded ad limit reached."
        }
        val ref = firestore.collection("users").document(userId)
        ref.update(
            mapOf(
                "rewardedAdsToday" to FieldValue.increment(1),
                "points" to FieldValue.increment(GamificationCalculator.POINTS_REWARDED_AD.toLong())
            )
        ).await()
        currentCount + 1
    }
}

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
     * Gracefully falls back to querying live `pages` collection (limit 20) when
     * `meta/home_feed` does not exist yet or is empty (e.g., fresh Spark-plan setup).
     */
    suspend fun fetchHomeFeed(): HomeFeed {
        return try {
            val snap = firestore.collection("meta").document("home_feed").get().await()
            if (snap.exists()) {
                val feed = snap.toObject(HomeFeed::class.java)
                if (feed != null && !isFeedEmpty(feed)) {
                    return feed
                }
            }
            fetchFallbackHomeFeedFromPages()
        } catch (_: Exception) {
            fetchFallbackHomeFeedFromPages()
        }
    }

    private fun isFeedEmpty(feed: HomeFeed): Boolean {
        return feed.topRated.isEmpty() &&
            feed.mostLiked.isEmpty() &&
            feed.sponsored.isEmpty() &&
            feed.newEmerging.isEmpty() &&
            feed.recommended.isEmpty()
    }

    private suspend fun fetchFallbackHomeFeedFromPages(): HomeFeed {
        return try {
            val docs = firestore.collection("pages")
                .limit(20)
                .get()
                .await()
                .documents
                .filter {
                    val status = it.getString("status")?.lowercase(Locale.US) ?: "approved"
                    status != "suspended" && status != "rejected"
                }

            val pages = docs.mapNotNull { doc ->
                val page = doc.toObject(ShopPage::class.java)?.copy(id = doc.id)
                if (page != null && page.category.isBlank()) {
                    page.copy(
                        category = doc.getString("categoryName") ?: "",
                        subCategory = doc.getString("subCategoryName") ?: "",
                        normalizedFbKey = doc.getString("slug") ?: page.normalizedFbKey
                    )
                } else {
                    page
                }
            }

            if (pages.isEmpty()) return HomeFeed()

            val topRated = pages.sortedByDescending { it.weightedRating }.take(15)
            val mostLiked = pages.sortedByDescending { it.reviewCount }.take(15)
            val sponsored = pages.filter { it.isSponsored }.take(15)
            val newEmerging = pages.take(15)

            HomeFeed(
                topRated = topRated,
                mostLiked = mostLiked,
                sponsored = sponsored,
                newEmerging = newEmerging,
                recommended = topRated,
                updatedAt = Timestamp.now()
            )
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
            if (!snap.exists()) return null
            val page = snap.toObject(ShopPage::class.java)?.copy(id = snap.id) ?: return null
            if (page.category.isBlank()) {
                page.copy(
                    category = snap.getString("categoryName") ?: "",
                    subCategory = snap.getString("subCategoryName") ?: "",
                    normalizedFbKey = snap.getString("slug") ?: page.normalizedFbKey
                )
            } else {
                page
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads public reviews from top-level `reviews` (Spark-plan & Cloud Functions schema)
     * and gracefully merges any legacy `pages/{pageId}/reviews` documents.
     */
    suspend fun getReviewsForPage(pageId: String): List<Review> {
        val merged = linkedMapOf<String, Review>()

        try {
            val topLevel = firestore.collection("reviews")
                .whereEqualTo("pageId", pageId)
                .whereEqualTo("visibility", "public")
                .limit(50)
                .get()
                .await()
            topLevel.documents.forEach { doc ->
                val review = doc.toObject(Review::class.java)?.copy(
                    id = doc.id,
                    userName = doc.getString("userName")
                        ?: doc.getString("authorLabel")
                        ?: "Member"
                )
                if (review != null) merged[doc.id] = review
            }
        } catch (_: Exception) {
            // Fall through to legacy subcollection check
        }

        try {
            val legacy = firestore.collection("pages").document(pageId)
                .collection("reviews")
                .limit(50)
                .get()
                .await()
            legacy.documents.forEach { doc ->
                if (!merged.containsKey(doc.id)) {
                    val review = doc.toObject(Review::class.java)?.copy(id = doc.id)
                    if (review != null) merged[doc.id] = review
                }
            }
        } catch (_: Exception) {
            // Ignore legacy subcollection errors
        }

        return merged.values.sortedByDescending { it.createdAt?.seconds ?: 0L }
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

        val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }
        val submission = mapOf(
            "id" to submissionId,
            "userId" to userId,
            "submittedBy" to userId,
            "pageName" to pageName.trim(),
            "facebookUrl" to facebookUrl.trim(),
            "normalizedUrl" to facebookUrl.trim(),
            "normalizedFbKey" to key,
            "slug" to key,
            "category" to category,
            "categoryName" to category,
            "subCategory" to subCategory,
            "subCategoryName" to subCategory,
            "tags" to cleanTags,
            "location" to location.trim(),
            "phone" to phone.trim(),
            "description" to description.trim(),
            "coverImageUrl" to coverUrl,
            "status" to "pending",
            "createdAt" to Timestamp.now(),
            "submittedAt" to Timestamp.now()
        )
        firestore.collection("page_submissions").document(submissionId).set(submission).await()
        submissionId
    }

    /**
     * Publishes a review instantly to top-level `reviews/{reviewId}` (matching Spark-plan
     * firestore.rules and the Admin Moderation Queue). If a processed proof image is attached,
     * uploads it to private admin-only Storage path `proofs/{YYYY-MM}/{reviewId}.webp`.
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

        val displayName = userName.ifBlank { "Member" }
        val reviewData = hashMapOf(
            "id" to reviewId,
            "pageId" to pageId,
            "userId" to userId,
            "authorUid" to userId,
            "userName" to displayName,
            "authorLabel" to displayName,
            "rating" to rating.coerceIn(1, 5),
            "comment" to comment.trim(),
            "visibility" to "public",
            "status" to if (proof != null) "pending" else "approved",
            "verificationStatus" to badge.name,
            "proofStoragePath" to proofPath,
            "proofPath" to (proofPath ?: ""),
            "proofSha256" to proof?.sha256Hex,
            "proofHash" to (proof?.sha256Hex ?: ""),
            "proofSizeKb" to ((proof?.webpBytes?.size ?: 0) / 1024),
            "exifStripped" to true,
            "createdAt" to Timestamp.now()
        )

        firestore.collection("reviews").document(reviewId)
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
            "reportedBy" to userId,
            "pageId" to pageId,
            "targetType" to "page",
            "targetId" to pageId,
            "targetTitle" to pageId,
            "reason" to reason.trim(),
            "details" to reason.trim(),
            "status" to "open",
            "createdAt" to Timestamp.now()
        )
        firestore.collection("disputes").add(data).await()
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
                .get().await()
                .documents.mapNotNull { doc ->
                    val statusRaw = doc.getString("status")?.uppercase(Locale.US) ?: "PENDING"
                    val parsedStatus = runCatching { SubmissionStatus.valueOf(statusRaw) }
                        .getOrDefault(SubmissionStatus.PENDING)
                    doc.toObject(PageSubmission::class.java)?.copy(
                        id = doc.id,
                        status = parsedStatus
                    )
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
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
     * Records a rewarded ad completion event.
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

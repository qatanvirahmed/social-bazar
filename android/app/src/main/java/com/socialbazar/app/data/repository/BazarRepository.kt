package com.socialbazar.app.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.socialbazar.app.data.firebase.FirebaseConfig
import com.socialbazar.app.data.model.*
import com.socialbazar.app.data.paging.PagesPagingSource
import com.socialbazar.app.data.paging.toBazarPage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Live Firebase repository (asia-southeast1) featuring:
 * - Stale-while-revalidate Home feed (`meta/home_feed` + 50 MB offline cache)
 * - Targeted `addSnapshotListener` flows ONLY on PageDetail reviews, Alerts, and MySubmissions
 * - Optional `logoUrl` / `imageUrl` persistence in page submissions
 */
class BazarRepository {

    private val auth get() = FirebaseConfig.auth
    private val firestore get() = FirebaseConfig.firestore
    private val functions get() = FirebaseConfig.functions
    private val storage get() = FirebaseConfig.storage

    @Volatile
    private var cachedPages: List<BazarPage> = emptyList()

    val currentUser: FirebaseUser? get() = auth.currentUser
    fun isGuest(): Boolean = auth.currentUser == null

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        requireNotNull(result.user) { "Sign-in succeeded but user record is missing." }
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<FirebaseUser> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = requireNotNull(result.user) { "Account creation failed." }
        firestore.collection("users").document(user.uid).set(
            mapOf(
                "displayName" to name.trim(),
                "email" to email.trim(),
                "level" to 1,
                "xp" to 0,
                "createdAtMillis" to System.currentTimeMillis()
            )
        ).await()
        user
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() = auth.signOut()

    /**
     * Stale-while-revalidate Home feed:
     * 1. Emits local 50 MB cache immediately (instant first frame, shimmer only if cache is empty).
     * 2. Revalidates `meta/home_feed` timestamp and fetches fresh approved pages from server.
     */
    fun observeHomeFeedSwr(): Flow<Result<HomeFeedData>> = flow {
        val cachedFeed = runCatching { loadHomeFeedFromSource(Source.CACHE) }.getOrNull()
        if (cachedFeed != null && cachedFeed.topRated.isNotEmpty()) {
            emit(Result.success(cachedFeed))
        }
        val freshResult = runCatching {
            // Check lightweight meta/home_feed doc for cache busting metadata
            runCatching { firestore.collection("meta").document("home_feed").get(Source.SERVER).await() }
            loadHomeFeedFromSource(Source.SERVER)
        }
        if (freshResult.isSuccess || cachedFeed == null || cachedFeed.topRated.isEmpty()) {
            emit(freshResult)
        }
    }

    suspend fun fetchHomeFeed(): Result<HomeFeedData> = runCatching {
        loadHomeFeedFromSource(Source.DEFAULT)
    }

    private suspend fun loadHomeFeedFromSource(source: Source): HomeFeedData {
        val base = firestore.collection("pages").whereEqualTo("status", "approved")
        val allSnap = base.limit(60).get(source).await()
        val pages = allSnap.documents.mapNotNull { it.toBazarPage() }
        if (pages.isNotEmpty()) cachedPages = pages

        val topRated = pages.sortedByDescending { it.averageRating }.take(10)
        val sponsored = pages.filter { it.isSponsored }.take(6)
        val mostLiked = pages.sortedByDescending { it.likesCount }.take(10)
        val newEmerging = pages.filter { it.isNewEmerging }.ifEmpty {
            pages.sortedByDescending { it.createdAtMillis }
        }.take(10)
        val recommended = topRated.take(8)

        return HomeFeedData(
            topRated = topRated,
            sponsored = sponsored,
            mostLiked = mostLiked,
            newEmerging = newEmerging,
            recommended = recommended
        )
    }

    fun getLocalCachedPages(): List<BazarPage> = cachedPages

    fun getAllPagesFlow(
        searchQuery: String,
        sortOption: PageSortOption,
        verifiedOnly: Boolean,
        categoryFilter: String?
    ): Flow<PagingData<BazarPage>> {
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = {
                PagesPagingSource(
                    firestore = firestore,
                    searchQuery = searchQuery,
                    sortOption = sortOption,
                    verifiedOnly = verifiedOnly,
                    categoryFilter = categoryFilter
                )
            }
        ).flow
    }

    suspend fun fetchTrendingPages(limit: Int = 24): Result<List<BazarPage>> = runCatching {
        val docs = firestore.collection("pages")
            .whereEqualTo("status", "approved")
            .orderBy("likesCount", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get().await()
        val list = docs.documents.mapIndexedNotNull { idx, doc ->
            doc.toBazarPage()?.copy(isTrending = true, trendingRank = idx + 1)
        }
        if (list.isNotEmpty()) cachedPages = (cachedPages + list).distinctBy { it.id }
        list
    }

    suspend fun fetchPageDetail(pageId: String): Result<BazarPage> = runCatching {
        val doc = firestore.collection("pages").document(pageId).get().await()
        requireNotNull(doc.toBazarPage()) { "Page not found." }
    }

    /** Targeted realtime listener for active PageDetail reviews (properly detached via awaitClose). */
    fun observePageReviews(pageId: String): Flow<Result<List<Review>>> = callbackFlow {
        val registration = firestore.collection("pages").document(pageId)
            .collection("reviews")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val rawTrust = doc.getString("trustStatus") ?: ""
                    Review(
                        id = doc.id,
                        pageId = pageId,
                        authorUid = doc.getString("authorUid") ?: "",
                        authorName = doc.getString("authorName") ?: "Verified Shopper",
                        authorLevel = (doc.getLong("authorLevel") ?: 1L).toInt(),
                        rating = (doc.getLong("rating") ?: 0L).toInt(),
                        comment = doc.getString("comment") ?: "",
                        trustStatus = runCatching { TrustStatus.valueOf(rawTrust) }
                            .getOrDefault(TrustStatus.UNCONFIRMED),
                        hasProofAttached = doc.getBoolean("hasProofAttached") ?: false,
                        createdAtMillis = doc.getLong("createdAtMillis") ?: 0L,
                        helpfulCount = (doc.getLong("helpfulCount") ?: 0L).toInt()
                    )
                } ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { registration.remove() }
    }

    /** O(1) duplicate detection via deterministic normalized key lookup in Firestore `pageKeys`. */
    suspend fun checkDuplicatePage(facebookUrl: String, phone: String): Result<DuplicateMatch?> = runCatching {
        val normalizedUrl = normalizeKey(facebookUrl)
        if (normalizedUrl.isNotEmpty()) {
            val keyDoc = firestore.collection("pageKeys").document("url_$normalizedUrl").get().await()
            if (keyDoc.exists()) {
                return@runCatching DuplicateMatch(
                    existingPageId = keyDoc.getString("pageId") ?: "",
                    existingPageName = keyDoc.getString("pageName") ?: "Existing Page",
                    matchedBy = "Facebook URL"
                )
            }
        }
        val cleanPhone = phone.filter { it.isDigit() }
        if (cleanPhone.length >= 10) {
            val phoneDoc = firestore.collection("pageKeys").document("phone_$cleanPhone").get().await()
            if (phoneDoc.exists()) {
                return@runCatching DuplicateMatch(
                    existingPageId = phoneDoc.getString("pageId") ?: "",
                    existingPageName = phoneDoc.getString("pageName") ?: "Existing Page",
                    matchedBy = "Phone number"
                )
            }
        }
        null
    }

    suspend fun submitNewPage(
        name: String,
        facebookUrl: String,
        phone: String,
        whatsapp: String,
        categoryPath: List<String>,
        tags: List<String>,
        location: String,
        description: String,
        optionalLogoUrl: String = ""
    ): Result<String> = runCatching {
        val uid = requireNotNull(auth.currentUser?.uid) { "Please sign in to submit a page." }
        val cleanLogo = optionalLogoUrl.trim()
        val payload = hashMapOf<String, Any>(
            "name" to name.trim(),
            "facebookUrl" to facebookUrl.trim(),
            "phone" to phone.trim(),
            "whatsapp" to whatsapp.trim(),
            "categoryPath" to categoryPath,
            "tags" to tags,
            "location" to location.trim().ifBlank { "Dhaka" },
            "description" to description.trim(),
            "submittedBy" to uid,
            "status" to "pending",
            "createdAtMillis" to System.currentTimeMillis()
        )
        if (cleanLogo.isNotEmpty()) {
            payload["logoUrl"] = cleanLogo
            payload["imageUrl"] = cleanLogo
        }
        val ref = firestore.collection("pageSubmissions").add(payload).await()
        ref.id
    }

    suspend fun submitReview(
        pageId: String,
        rating: Int,
        comment: String,
        proofWebpBytes: ByteArray?
    ): Result<String> = runCatching {
        val user = requireNotNull(auth.currentUser) { "Please sign in to write a review." }
        var proofStoragePath: String? = null
        if (proofWebpBytes != null) {
            val path = "review_proofs/$pageId/${user.uid}_${System.currentTimeMillis()}.webp"
            storage.reference.child(path).putBytes(proofWebpBytes).await()
            proofStoragePath = path
        }
        val trust = if (proofStoragePath != null) TrustStatus.SUBMITTED_PROOF else TrustStatus.UNCONFIRMED
        val doc = firestore.collection("pages").document(pageId)
            .collection("reviews")
            .add(
                mapOf(
                    "authorUid" to user.uid,
                    "authorName" to (user.displayName ?: user.email?.substringBefore("@") ?: "Shopper"),
                    "rating" to rating,
                    "comment" to comment.trim(),
                    "trustStatus" to trust.name,
                    "hasProofAttached" to (proofStoragePath != null),
                    "proofStoragePath" to proofStoragePath,
                    "createdAtMillis" to System.currentTimeMillis(),
                    "helpfulCount" to 0
                )
            ).await()
        doc.id
    }

    suspend fun toggleFavorite(pageId: String, makeFavorite: Boolean): Result<Unit> = runCatching {
        val uid = requireNotNull(auth.currentUser?.uid) { "Please sign in to save favorites." }
        val ref = firestore.collection("users").document(uid).collection("favorites").document(pageId)
        if (makeFavorite) {
            ref.set(mapOf("pageId" to pageId, "savedAtMillis" to System.currentTimeMillis())).await()
        } else {
            ref.delete().await()
        }
    }

    suspend fun fetchFavorites(): Result<List<BazarPage>> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching emptyList()
        val favDocs = firestore.collection("users").document(uid)
            .collection("favorites")
            .orderBy("savedAtMillis", Query.Direction.DESCENDING)
            .get().await()

        favDocs.documents.mapNotNull { fav ->
            val pageDoc = firestore.collection("pages").document(fav.id).get().await()
            pageDoc.toBazarPage()
        }
    }

    suspend fun submitDispute(pageId: String, reason: String, details: String): Result<Unit> = runCatching {
        val uid = requireNotNull(auth.currentUser?.uid) { "Please sign in to file a dispute." }
        firestore.collection("disputes").add(
            mapOf(
                "pageId" to pageId,
                "reporterUid" to uid,
                "reason" to reason,
                "details" to details.trim(),
                "status" to "open",
                "createdAtMillis" to System.currentTimeMillis()
            )
        ).await()
    }

    /** Targeted realtime listener for active Alerts screen (properly detached via awaitClose). */
    fun observeAlerts(): Flow<Result<List<AlertItem>>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }
        val registration = firestore.collection("users").document(uid)
            .collection("alerts")
            .orderBy("timestampMillis", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.map { doc ->
                    AlertItem(
                        id = doc.id,
                        title = doc.getString("title") ?: "Update",
                        body = doc.getString("body") ?: "",
                        timestampMillis = doc.getLong("timestampMillis") ?: 0L,
                        isUnread = doc.getBoolean("isUnread") ?: false,
                        targetPageId = doc.getString("targetPageId")
                    )
                } ?: emptyList()
                trySend(Result.success(items))
            }
        awaitClose { registration.remove() }
    }

    /** Targeted realtime listener for active MySubmissions list (properly detached via awaitClose). */
    fun observeMySubmissions(): Flow<Result<List<SubmissionItem>>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(Result.success(emptyList()))
            close()
            return@callbackFlow
        }
        val registration = firestore.collection("pageSubmissions")
            .whereEqualTo("submittedBy", uid)
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.map { doc ->
                    @Suppress("UNCHECKED_CAST")
                    val cats = (doc.get("categoryPath") as? List<String>) ?: emptyList()
                    val statusStr = (doc.getString("status") ?: "pending").uppercase(Locale.ROOT)
                    SubmissionItem(
                        id = doc.id,
                        pageName = doc.getString("name") ?: "Untitled Page",
                        categoryBreadcrumb = if (cats.isEmpty()) "General" else cats.joinToString(" > "),
                        logoUrl = doc.getString("logoUrl") ?: doc.getString("imageUrl") ?: "",
                        status = when (statusStr) {
                            "APPROVED" -> SubmissionStatus.APPROVED
                            "NEEDS_INFO" -> SubmissionStatus.NEEDS_INFO
                            "REJECTED" -> SubmissionStatus.REJECTED
                            else -> SubmissionStatus.PENDING
                        },
                        submittedAtMillis = doc.getLong("createdAtMillis") ?: 0L,
                        note = doc.getString("moderatorNote") ?: ""
                    )
                } ?: emptyList()
                trySend(Result.success(items))
            }
        awaitClose { registration.remove() }
    }

    suspend fun claimRewardedAdXp(): Result<Int> = runCatching {
        val response = functions.getHttpsCallable("claimRewardedAdXp").call().await()
        val map = response.getData() as? Map<*, *>
        (map?.get("newXp") as? Number)?.toInt() ?: 0
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = requireNotNull(auth.currentUser) { "Not signed in." }
        functions.getHttpsCallable("deleteUserAccount").call().await()
        user.delete().await()
    }

    private fun normalizeKey(url: String): String {
        return url.trim().lowercase(Locale.ROOT)
            .removePrefix("https://").removePrefix("http://")
            .removePrefix("www.").removePrefix("m.")
            .substringBefore("?")
            .trimEnd('/')
            .replace(Regex("[^a-z0-9]"), "_")
            .take(80)
    }
}

package com.socialbazar.app.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.socialbazar.app.data.model.BazarPage
import com.socialbazar.app.data.model.PageSortOption
import com.socialbazar.app.data.model.TrustStatus
import kotlinx.coroutines.tasks.await

class PagesPagingSource(
    private val firestore: FirebaseFirestore,
    private val searchQuery: String,
    private val sortOption: PageSortOption,
    private val verifiedOnly: Boolean,
    private val categoryFilter: String?
) : PagingSource<DocumentSnapshot, BazarPage>() {

    override fun getRefreshKey(state: PagingState<DocumentSnapshot, BazarPage>): DocumentSnapshot? = null

    override suspend fun load(params: LoadParams<DocumentSnapshot>): LoadResult<DocumentSnapshot, BazarPage> {
        return try {
            var query: Query = firestore.collection("pages")
                .whereEqualTo("status", "approved")

            if (!categoryFilter.isNullOrBlank() && categoryFilter != "All") {
                query = query.whereArrayContains("categoryPath", categoryFilter.substringAfterLast(">").trim())
            }
            if (verifiedOnly) {
                query = query.whereEqualTo("trustStatus", TrustStatus.VERIFIED_REVIEW.name)
            }

            query = when (sortOption) {
                PageSortOption.TOP_RATED, PageSortOption.RECOMMENDED ->
                    query.orderBy("averageRating", Query.Direction.DESCENDING)
                PageSortOption.MOST_LIKED ->
                    query.orderBy("likesCount", Query.Direction.DESCENDING)
                PageSortOption.NEWEST ->
                    query.orderBy("createdAtMillis", Query.Direction.DESCENDING)
                PageSortOption.ALPHABETICAL ->
                    query.orderBy("nameLower", Query.Direction.ASCENDING)
            }

            val pageSize = params.loadSize.coerceIn(10, 40)
            query = query.limit(pageSize.toLong())
            params.key?.let { query = query.startAfter(it) }

            val snapshot = query.get().await()
            val mapped = snapshot.documents.mapNotNull { it.toBazarPage() }.let { list ->
                val q = searchQuery.trim().lowercase()
                if (q.isEmpty()) list
                else list.filter {
                    it.name.lowercase().contains(q) ||
                        it.handle.lowercase().contains(q) ||
                        it.location.lowercase().contains(q) ||
                        it.categoryBreadcrumb.lowercase().contains(q)
                }
            }
            val nextKey = if (snapshot.documents.size < pageSize) null else snapshot.documents.lastOrNull()
            LoadResult.Page(data = mapped, prevKey = null, nextKey = nextKey)
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

internal fun DocumentSnapshot.toBazarPage(): BazarPage? {
    val name = getString("name") ?: return null
    val rawTrust = getString("trustStatus") ?: ""
    val reviewCount = (getLong("reviewCount") ?: 0L).toInt()
    val trust = runCatching { TrustStatus.valueOf(rawTrust) }.getOrElse {
        if (reviewCount == 0) TrustStatus.NO_REVIEW else TrustStatus.UNCONFIRMED
    }
    @Suppress("UNCHECKED_CAST")
    val categories = (get("categoryPath") as? List<String>) ?: emptyList()
    @Suppress("UNCHECKED_CAST")
    val tags = (get("tags") as? List<String>) ?: emptyList()
    @Suppress("UNCHECKED_CAST")
    val rawBreakdown = (get("ratingBreakdown") as? Map<String, Number>) ?: emptyMap()
    val breakdown = rawBreakdown.mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v.toInt() } }.toMap()
    val resolvedLogo = getString("logoUrl") ?: getString("imageUrl") ?: ""

    return BazarPage(
        id = id,
        name = name,
        handle = getString("handle") ?: "",
        location = getString("location") ?: "Dhaka",
        facebookUrl = getString("facebookUrl") ?: "",
        phone = getString("phone") ?: "",
        whatsapp = getString("whatsapp") ?: "",
        categoryPath = categories,
        tags = tags,
        description = getString("description") ?: "",
        coverImageUrl = getString("coverImageUrl") ?: "",
        logoUrl = resolvedLogo,
        imageUrl = getString("imageUrl") ?: resolvedLogo,
        averageRating = getDouble("averageRating") ?: 0.0,
        reviewCount = reviewCount,
        likesCount = (getLong("likesCount") ?: 0L).toInt(),
        ratingBreakdown = breakdown,
        trustStatus = trust,
        isSponsored = getBoolean("isSponsored") ?: false,
        isTrending = getBoolean("isTrending") ?: false,
        trendingRank = (getLong("trendingRank") ?: 0L).toInt(),
        isNewEmerging = getBoolean("isNewEmerging") ?: getBoolean("isNewAndEmerging") ?: false,
        createdAtMillis = getLong("createdAtMillis") ?: 0L,
        normalizedUrlKey = getString("normalizedUrlKey") ?: ""
    )
}

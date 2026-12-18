package com.socialbazar.app.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.socialbazar.app.data.model.ShopPage
import com.socialbazar.app.data.model.SortOption
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Paging 3 PagingSource over Firestore `pages` collection.
 * Supports category -> subCategory -> tag filters, sorting, A–Z quick jump prefix,
 * and client-side fallback when Spark-plan composite indexes are not deployed yet.
 */
class PagesPagingSource(
    private val firestore: FirebaseFirestore,
    private val searchQuery: String,
    private val category: String?,
    private val subCategory: String?,
    private val tag: String?,
    private val sortOption: SortOption,
    private val azLetter: String?
) : PagingSource<DocumentSnapshot, ShopPage>() {

    override fun getRefreshKey(state: PagingState<DocumentSnapshot, ShopPage>): DocumentSnapshot? = null

    override suspend fun load(params: LoadParams<DocumentSnapshot>): LoadResult<DocumentSnapshot, ShopPage> {
        return try {
            var query: Query = firestore.collection("pages")
                .whereEqualTo("status", "approved")

            if (!category.isNullOrBlank()) {
                query = query.whereEqualTo("category", category)
            }
            if (!subCategory.isNullOrBlank()) {
                query = query.whereEqualTo("subCategory", subCategory)
            }
            if (!tag.isNullOrBlank()) {
                query = query.whereArrayContains("tags", tag)
            }

            query = when {
                !azLetter.isNullOrBlank() -> {
                    val start = azLetter.uppercase(Locale.US)
                    val end = start + "\uf8ff"
                    query.orderBy("name", Query.Direction.ASCENDING)
                        .startAt(start)
                        .endAt(end)
                }
                sortOption == SortOption.TOP_RATED ->
                    query.orderBy("weightedRating", Query.Direction.DESCENDING)
                sortOption == SortOption.MOST_REVIEWED ->
                    query.orderBy("reviewCount", Query.Direction.DESCENDING)
                sortOption == SortOption.NEWEST ->
                    query.orderBy("createdAt", Query.Direction.DESCENDING)
                else ->
                    query.orderBy("name", Query.Direction.ASCENDING)
            }

            query = query.limit(params.loadSize.toLong())
            params.key?.let { lastDoc ->
                query = query.startAfter(lastDoc)
            }

            val snapshot = query.get().await()
            val items = applyClientFilters(snapshot.documents.mapNotNull(::mapDocToShopPage))

            val nextKey = if (snapshot.documents.size < params.loadSize) null else snapshot.documents.lastOrNull()
            LoadResult.Page(
                data = items,
                prevKey = null,
                nextKey = nextKey
            )
        } catch (_: Exception) {
            // Fallback for fresh Spark-plan Firestore before composite indexes are built
            loadFallbackWithoutCompositeIndexes()
        }
    }

    private suspend fun loadFallbackWithoutCompositeIndexes(): LoadResult<DocumentSnapshot, ShopPage> {
        return try {
            val snapshot = firestore.collection("pages")
                .limit(50)
                .get()
                .await()

            val active = snapshot.documents
                .filter {
                    val st = it.getString("status")?.lowercase(Locale.US) ?: "approved"
                    st != "suspended" && st != "rejected"
                }
                .mapNotNull(::mapDocToShopPage)

            val filtered = applyClientFilters(active).let { list ->
                when (sortOption) {
                    SortOption.TOP_RATED -> list.sortedByDescending { it.weightedRating }
                    SortOption.MOST_REVIEWED -> list.sortedByDescending { it.reviewCount }
                    SortOption.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    SortOption.A_Z -> list.sortedBy { it.name.lowercase(Locale.US) }
                }
            }

            LoadResult.Page(
                data = filtered,
                prevKey = null,
                nextKey = null
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    private fun mapDocToShopPage(doc: DocumentSnapshot): ShopPage? {
        val page = doc.toObject(ShopPage::class.java)?.copy(id = doc.id) ?: return null
        return if (page.category.isBlank()) {
            page.copy(
                category = doc.getString("categoryName") ?: "",
                subCategory = doc.getString("subCategoryName") ?: "",
                normalizedFbKey = doc.getString("slug") ?: page.normalizedFbKey
            )
        } else {
            page
        }
    }

    private fun applyClientFilters(list: List<ShopPage>): List<ShopPage> {
        var result = list
        if (!category.isNullOrBlank()) {
            result = result.filter { it.category.equals(category, ignoreCase = true) }
        }
        if (!subCategory.isNullOrBlank()) {
            result = result.filter { it.subCategory.equals(subCategory, ignoreCase = true) }
        }
        if (!tag.isNullOrBlank()) {
            result = result.filter { it.tags.any { t -> t.equals(tag, ignoreCase = true) } }
        }
        if (!azLetter.isNullOrBlank()) {
            val prefix = azLetter.uppercase(Locale.US)
            result = result.filter { it.name.uppercase(Locale.US).startsWith(prefix) }
        }
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase(Locale.US)
            result = result.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.tags.any { t -> t.lowercase(Locale.US).contains(q) } ||
                    it.category.lowercase(Locale.US).contains(q)
            }
        }
        return result
    }
}

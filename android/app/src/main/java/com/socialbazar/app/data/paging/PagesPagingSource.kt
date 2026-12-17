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
 * and client-side substring filtering for the active page query.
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
            val items = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ShopPage::class.java)?.copy(id = doc.id)
            }.let { list ->
                if (searchQuery.isBlank()) list
                else {
                    val q = searchQuery.trim().lowercase(Locale.US)
                    list.filter {
                        it.name.lowercase(Locale.US).contains(q) ||
                            it.tags.any { t -> t.lowercase(Locale.US).contains(q) } ||
                            it.category.lowercase(Locale.US).contains(q)
                    }
                }
            }

            val nextKey = if (snapshot.documents.size < params.loadSize) null else snapshot.documents.lastOrNull()
            LoadResult.Page(
                data = items,
                prevKey = null,
                nextKey = nextKey
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }
}

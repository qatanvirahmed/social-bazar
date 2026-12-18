package com.socialbazar.app.data.model

import androidx.compose.runtime.Immutable
import com.google.firebase.firestore.PropertyName

enum class TrustStatus {
    VERIFIED_REVIEW,
    SUBMITTED_PROOF,
    UNCONFIRMED,
    NO_REVIEW
}

enum class PageSortOption(val label: String) {
    MOST_LIKED("Most Liked"),
    TOP_RATED("Top Rated"),
    RECOMMENDED("Recommended"),
    NEWEST("Newest"),
    ALPHABETICAL("A - Z")
}

enum class SubmissionStatus(val label: String) {
    APPROVED("Approved"),
    PENDING("Pending Review"),
    NEEDS_INFO("Needs Info"),
    REJECTED("Rejected")
}

object AppCategories {
    val ALL_13: List<String> = listOf(
        "All",
        "Restaurants",
        "Fashion",
        "Electronics",
        "Beauty & Skincare",
        "Books & Stationery",
        "Groceries",
        "Travel",
        "Home & Decor",
        "Baby & Kids",
        "Health & Wellness",
        "Gadgets",
        "Sports & Fitness"
    )

    val SUBCATEGORIES: Map<String, List<String>> = mapOf(
        "Restaurants" to listOf("Fast Food", "Homemade", "Desserts & Bakery", "Cafe"),
        "Fashion" to listOf("Women", "Men", "Saree & Ethnic", "Footwear"),
        "Electronics" to listOf("Mobile & Accessories", "Computers", "Home Appliances"),
        "Beauty & Skincare" to listOf("Skincare", "Makeup", "Organic Haircare"),
        "Books & Stationery" to listOf("Academic", "Novels", "Art Supplies"),
        "Groceries" to listOf("Organic Food", "Fresh Produce", "Dry Goods"),
        "Travel" to listOf("Tour Packages", "Resorts", "Visa & Ticketing"),
        "Home & Decor" to listOf("Furniture", "Handicrafts", "Lighting"),
        "Baby & Kids" to listOf("Toys & Educational", "Baby Apparel", "Gear"),
        "Health & Wellness" to listOf("Supplements", "Fitness Gear", "Personal Care"),
        "Gadgets" to listOf("Smartwatches", "Audio", "Cameras"),
        "Sports & Fitness" to listOf("Jerseys", "Gym Equipment", "Outdoor")
    )
}

@Immutable
data class BazarPage(
    val id: String = "",
    val name: String = "",
    val handle: String = "",
    val location: String = "Dhaka",
    val facebookUrl: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val categoryPath: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val description: String = "",
    val coverImageUrl: String = "",
    val logoUrl: String = "",
    val imageUrl: String = "",
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val likesCount: Int = 0,
    val ratingBreakdown: Map<Int, Int> = emptyMap(),
    val trustStatus: TrustStatus = TrustStatus.NO_REVIEW,
    @get:PropertyName("isSponsored")
    @set:PropertyName("isSponsored")
    var isSponsored: Boolean = false,
    @get:PropertyName("isTrending")
    @set:PropertyName("isTrending")
    var isTrending: Boolean = false,
    val trendingRank: Int = 0,
    @get:PropertyName("isNewEmerging")
    @set:PropertyName("isNewEmerging")
    var isNewEmerging: Boolean = false,
    val createdAtMillis: Long = 0L,
    val normalizedUrlKey: String = ""
) {
    val primaryCategory: String
        get() = categoryPath.firstOrNull() ?: "General"

    val categoryBreadcrumb: String
        get() = if (categoryPath.isEmpty()) "General" else categoryPath.joinToString(" > ")

    val hasReviews: Boolean
        get() = reviewCount > 0

    val formattedLikes: String
        get() = if (likesCount >= 1000) "${likesCount / 1000}k Like" else "$likesCount Like"

    val firstLetter: Char
        get() = name.trim().firstOrNull()?.uppercaseChar()?.let {
            if (it in 'A'..'Z') it else '#'
        } ?: '#'
}

@Immutable
data class Review(
    val id: String = "",
    val pageId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorLevel: Int = 1,
    val rating: Int = 0,
    val comment: String = "",
    val trustStatus: TrustStatus = TrustStatus.UNCONFIRMED,
    val hasProofAttached: Boolean = false,
    val createdAtMillis: Long = 0L,
    val helpfulCount: Int = 0
)

@Immutable
data class SubmissionItem(
    val id: String = "",
    val pageName: String = "",
    val categoryBreadcrumb: String = "",
    val logoUrl: String = "",
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val submittedAtMillis: Long = 0L,
    val note: String = ""
)

@Immutable
data class AlertItem(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val timestampMillis: Long = 0L,
    val isUnread: Boolean = true,
    val targetPageId: String? = null
)

@Immutable
data class DuplicateMatch(
    val existingPageId: String,
    val existingPageName: String,
    val matchedBy: String
)

@Immutable
data class HomeFeedData(
    val topRated: List<BazarPage> = emptyList(),
    val sponsored: List<BazarPage> = emptyList(),
    val mostLiked: List<BazarPage> = emptyList(),
    val newEmerging: List<BazarPage> = emptyList(),
    val recommended: List<BazarPage> = emptyList(),
    val categories: List<String> = AppCategories.ALL_13
)

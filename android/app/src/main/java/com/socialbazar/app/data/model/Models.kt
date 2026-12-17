package com.socialbazar.app.data.model

import com.google.firebase.Timestamp

enum class VerificationBadge {
    PROOF_PENDING,
    VERIFIED,
    UNCONFIRMED
}

enum class SubmissionStatus {
    PENDING,
    APPROVED,
    REJECTED
}

enum class SortOption {
    TOP_RATED,
    MOST_REVIEWED,
    NEWEST,
    A_Z
}

data class ShopPage(
    val id: String = "",
    val name: String = "",
    val normalizedFbKey: String = "",
    val facebookUrl: String = "",
    val category: String = "",
    val subCategory: String = "",
    val tags: List<String> = emptyList(),
    val coverImageUrl: String = "",
    val location: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val description: String = "",
    val weightedRating: Double = 0.0,
    val reviewCount: Int = 0,
    val likesCount: Int = 0,
    val isSponsored: Boolean = false,
    val createdAt: Timestamp? = null,
    val ratingDistribution: Map<String, Int> = emptyMap()
) {
    /** Explicitly prevents displaying "0.0" when there are no reviews yet. */
    val hasReviews: Boolean get() = reviewCount > 0
}

data class Review(
    val id: String = "",
    val pageId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val verificationStatus: VerificationBadge = VerificationBadge.UNCONFIRMED,
    val proofStoragePath: String? = null,
    val proofSha256: String? = null,
    val createdAt: Timestamp? = null
)

data class HomeFeed(
    val topRated: List<ShopPage> = emptyList(),
    val mostLiked: List<ShopPage> = emptyList(),
    val sponsored: List<ShopPage> = emptyList(),
    val newEmerging: List<ShopPage> = emptyList(),
    val recommended: List<ShopPage> = emptyList(),
    val updatedAt: Timestamp? = null
)

data class PageSubmission(
    val id: String = "",
    val userId: String = "",
    val pageName: String = "",
    val facebookUrl: String = "",
    val normalizedFbKey: String = "",
    val category: String = "",
    val subCategory: String = "",
    val tags: List<String> = emptyList(),
    val location: String = "",
    val phone: String = "",
    val description: String = "",
    val coverImageUrl: String = "",
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val rejectionReason: String = "",
    val createdAt: Timestamp? = null
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val points: Int = 0,
    val verifiedReviews: Int = 0,
    val rejectedProofs: Int = 0,
    val approvedPages: Int = 0,
    val monthlyRank: Int? = null,
    val rewardedAdsToday: Int = 0,
    val hasFacebookNoEmail: Boolean = false
)

data class LeaderboardEntry(
    val rank: Int = 0,
    val displayName: String = "",
    val points: Int = 0,
    val level: Int = 1
)

data class AlertItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val isRead: Boolean = false,
    val createdAt: Timestamp? = null
)

data class CategoryNode(
    val name: String,
    val subCategories: Map<String, List<String>>
)

object TaxonomyCatalog {
    val categories: List<CategoryNode> = listOf(
        CategoryNode(
            name = "Fashion",
            subCategories = mapOf(
                "Saree" to listOf("Jamdani", "Muslin", "Katan", "Cotton"),
                "Panjabi" to listOf("Eid Collection", "Cotton", "Premium"),
                "Footwear" to listOf("Leather", "Sneakers", "Sandals")
            )
        ),
        CategoryNode(
            name = "Food & Bakery",
            subCategories = mapOf(
                "Homemade" to listOf("Cakes", "Biryani", "Desserts"),
                "Organic" to listOf("Honey", "Ghee", "Spices")
            )
        ),
        CategoryNode(
            name = "Electronics",
            subCategories = mapOf(
                "Gadgets" to listOf("Audio", "Smartwatch", "Cables"),
                "Laptops" to listOf("Used", "Gaming", "Accessories")
            )
        ),
        CategoryNode(
            name = "Beauty & Care",
            subCategories = mapOf(
                "Skincare" to listOf("Authentic", "K-Beauty", "Organic"),
                "Makeup" to listOf("Lipstick", "Bridal", "Tools")
            )
        )
    )
}

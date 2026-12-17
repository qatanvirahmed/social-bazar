package com.socialbazar.app.util

/**
 * Balanced Gamification Point Model:
 * - Approved unique new page submission: +50 pts
 * - Verified review: +25 pts (+10 on proof submit, +15 on admin approve; -10 deduction if fake/rejected)
 * - Unconfirmed review (no proof): +5 pts (daily cap: 5/day for points)
 * - Daily Rewarded Ad: +5 pts/ad (max 3/day server-side using Asia/Dhaka date)
 *
 * Levels: L1 (0-99), L2 (100-299), L3 (300-699), L4 (700-1499), L5 (1500+)
 */
object GamificationCalculator {

    const val POINTS_APPROVED_PAGE = 50
    const val POINTS_PROOF_SUBMIT = 10
    const val POINTS_PROOF_VERIFIED_BONUS = 15
    const val POINTS_FAKE_PROOF_PENALTY = -10
    const val POINTS_UNCONFIRMED_REVIEW = 5
    const val POINTS_REWARDED_AD = 5
    const val MAX_DAILY_REWARDED_ADS = 3
    const val MAX_DAILY_UNCONFIRMED_REVIEWS = 5

    data class LevelInfo(
        val level: Int,
        val minPoints: Int,
        val nextLevelPoints: Int?,
        val progressFraction: Float
    )

    fun computeLevel(points: Int): LevelInfo {
        val safePts = points.coerceAtLeast(0)
        return when {
            safePts < 100 -> LevelInfo(1, 0, 100, safePts / 100f)
            safePts < 300 -> LevelInfo(2, 100, 300, (safePts - 100) / 200f)
            safePts < 700 -> LevelInfo(3, 300, 700, (safePts - 300) / 400f)
            safePts < 1500 -> LevelInfo(4, 700, 1500, (safePts - 700) / 800f)
            else -> LevelInfo(5, 1500, null, 1f)
        }
    }

    fun isTrustedReviewer(verifiedReviews: Int, rejectedProofs: Int): Boolean {
        return verifiedReviews >= 5 && rejectedProofs == 0
    }

    fun isTopContributor(approvedPages: Int, monthlyRank: Int?): Boolean {
        return approvedPages >= 5 || (monthlyRank != null && monthlyRank in 1..10)
    }
}

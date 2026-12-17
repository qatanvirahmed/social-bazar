package com.socialbazar.app.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"

    // Bottom nav destinations
    const val HOME = "home"
    const val TRENDING = "trending"
    const val ALERTS = "alerts"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"

    // Detail & action destinations
    const val ALL_PAGES = "all_pages"
    const val PAGE_DETAIL = "page_detail/{pageId}"
    const val SUBMIT_PAGE = "submit_page"
    const val WRITE_REVIEW = "write_review/{pageId}/{pageName}"

    fun pageDetail(pageId: String) = "page_detail/$pageId"
    fun writeReview(pageId: String, pageName: String): String {
        val safeName = android.net.Uri.encode(pageName)
        return "write_review/$pageId/$safeName"
    }
}

package com.socialbazar.app.ui.navigation

object NavRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val HOME = "home"
    const val ALL_PAGES = "all_pages"
    const val ALL_PAGES_WITH_CAT = "all_pages?category={category}"
    const val ALL_CATEGORIES = "all_categories"
    const val SEARCH = "search"
    const val TRENDING = "trending"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val PAGE_DETAIL = "page/{pageId}"
    const val SUBMIT_PAGE = "submit_page"
    const val WRITE_REVIEW = "write_review/{pageId}"
    const val ALERTS = "alerts"

    fun pageDetail(pageId: String) = "page/$pageId"
    fun writeReview(pageId: String) = "write_review/$pageId"
    fun allPages(category: String? = null) =
        if (category.isNullOrBlank()) ALL_PAGES else "all_pages?category=${java.net.URLEncoder.encode(category, "UTF-8")}"

    // EXACTLY 4 tabs show the bottom bar: Home, Trending, Favorite, My Profile
    val bottomBarRoutes = setOf(HOME, TRENDING, FAVORITES, PROFILE)
}

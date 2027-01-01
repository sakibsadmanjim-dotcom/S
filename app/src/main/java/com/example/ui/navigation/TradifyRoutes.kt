package com.example.ui.navigation

object TradifyRoutes {
    const val DASHBOARD = "dashboard"
    const val ADD = "add"
    const val ADD_PATTERN = "add?tradeId={tradeId}&presetDate={presetDate}"
    const val CALENDAR = "calendar"
    const val ANALYTICS = "analytics"
    const val HISTORY = "history"
    const val STRATEGIES = "strategies"
    const val GALLERY = "gallery"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"
    const val TRADE_DETAILS_PATTERN = "trade/{tradeId}"

    fun addRoute(tradeId: Long? = null, presetDate: Long? = null): String {
        val params = mutableListOf<String>()
        if (tradeId != null && tradeId > 0L) params.add("tradeId=$tradeId")
        if (presetDate != null && presetDate > 0L) params.add("presetDate=$presetDate")
        return if (params.isEmpty()) ADD else "$ADD?${params.joinToString("&")}"
    }

    fun tradeDetailsRoute(tradeId: Long): String = "trade/$tradeId"
}

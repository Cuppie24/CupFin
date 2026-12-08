package com.cuppie.cupfin.data

/** HANDOFF §10a: the eight account icons, in the editor's order. Accounts store the key. */
object AccountIcons {
    val paths: Map<String, String> = linkedMapOf(
        "wallet" to "M3 7a2 2 0 0 1 2-2h13v4M3 7v11a2 2 0 0 0 2 2h15V9H5a2 2 0 0 1-2-2zM16 14h.01",
        "cash" to "M2 7h20v10H2zM12 9.5a2.5 2.5 0 1 1 0 5a2.5 2.5 0 1 1 0-5M6 12h.01M18 12h.01",
        "card" to "M3 5h18a1 1 0 0 1 1 1v12a1 1 0 0 1-1 1H3a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1zM2 10h20M6 15h4",
        "bank" to "M3 9l9-5 9 5M5 10v7M9.7 10v7M14.3 10v7M19 10v7M3 20h18",
        "phone" to "M8 2h8a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2zM11 18h2",
        "pct" to "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18M9 15l6-6M9.5 9.5h.01M14.5 14.5h.01",
        "safe" to "M4 3h16a1 1 0 0 1 1 1v15a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM12 8.5a3 3 0 1 1 0 6a3 3 0 1 1 0-6M12 11.5h.01M6 20v2M18 20v2",
        "chart" to "M3 20h18M5 16l4.5-4.5 3.5 3.5 6.5-6.5M15 8.5h4.5V13",
    )

    operator fun get(key: String): String = paths[key] ?: paths.getValue("wallet")
}

/** Fresh install and Удалить все данные: one cash account, the main one (HANDOFF §12c). */
const val CASH_NAME = "Наличные"

/** HANDOFF §10a: what a transfer shows for an account deleted for good. */
const val DELETED_ACCOUNT = "Удалённый счёт"

package com.example.kbt_kval_darbs.ui.navigation

import com.example.kbt_kval_darbs.R

enum class AppDestinations(
    val labelRes: Int,
    val icon: Int,
    val showInNavBar: Boolean = true
) {
    HOME(
        R.string.flower_title,
        R.drawable.ic_home,
        showInNavBar = true
    ),

    NEW(
        R.string.nav_new_entry,
        R.drawable.ic_add_note_google,
        showInNavBar = true
    ),

    STORED(
        R.string.nav_entries,
        R.drawable.ic_book_google,
        showInNavBar = true
    ),

    COMPLETE(
        R.string.complete_entry_title,
        R.drawable.ic_check_circle,
        showInNavBar = false
    ),

    STATISTICS(R.string.nav_stats, R.drawable.ic_line_graph),

    SETTINGS(
        R.string.nav_settings,
        R.drawable.ic_settings_google,
        showInNavBar = true
    )
}

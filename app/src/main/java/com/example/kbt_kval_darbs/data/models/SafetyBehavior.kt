package com.example.kbt_kval_darbs.data.models

import com.example.kbt_kval_darbs.R

enum class SafetyBehavior(
    val labelRes: Int
) {
    CHECKED_SYMPTOMS_ONLINE(R.string.behavior_checked_online),
    CHECKED_BODY(R.string.behavior_checked_body),
    SOUGHT_REASSURANCE(R.string.behavior_sought_reassurance),
    AVOIDED_ACTIVITY(R.string.behavior_avoided_activity),
    CONTINUED_NORMAL(R.string.behavior_continued_normal),
    OTHER(R.string.behavior_other)
}

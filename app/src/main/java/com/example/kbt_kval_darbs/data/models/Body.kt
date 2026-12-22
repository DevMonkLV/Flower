package com.example.kbt_kval_darbs.data.models

import com.example.kbt_kval_darbs.R

enum class Body(
    val labelRes: Int
) {
    HEAD(R.string.body_part_head),
    NECK(R.string.body_part_neck),
    CHEST(R.string.body_part_chest),
    STOMACH(R.string.body_part_stomach),
    RIGHT_ARM(R.string.body_part_right_arm),
    LEFT_ARM(R.string.body_part_left_arm),
    RIGHT_LEG(R.string.body_part_right_leg),
    LEFT_LEG(R.string.body_part_left_leg)
}

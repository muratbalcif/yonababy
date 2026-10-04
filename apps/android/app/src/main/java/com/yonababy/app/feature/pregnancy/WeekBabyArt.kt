package com.yonababy.app.feature.pregnancy

import com.yonababy.app.R

fun weekBabyAsset(week: Int): String? = if (week in 2..41) "week_baby_$week" else null

fun weekBabyDrawable(week: Int): Int? = when (week) {
    2 -> R.drawable.week_baby_2
    3 -> R.drawable.week_baby_3
    4 -> R.drawable.week_baby_4
    5 -> R.drawable.week_baby_5
    6 -> R.drawable.week_baby_6
    7 -> R.drawable.week_baby_7
    8 -> R.drawable.week_baby_8
    9 -> R.drawable.week_baby_9
    10 -> R.drawable.week_baby_10
    11 -> R.drawable.week_baby_11
    12 -> R.drawable.week_baby_12
    13 -> R.drawable.week_baby_13
    14 -> R.drawable.week_baby_14
    15 -> R.drawable.week_baby_15
    16 -> R.drawable.week_baby_16
    17 -> R.drawable.week_baby_17
    18 -> R.drawable.week_baby_18
    19 -> R.drawable.week_baby_19
    20 -> R.drawable.week_baby_20
    21 -> R.drawable.week_baby_21
    22 -> R.drawable.week_baby_22
    23 -> R.drawable.week_baby_23
    24 -> R.drawable.week_baby_24
    25 -> R.drawable.week_baby_25
    26 -> R.drawable.week_baby_26
    27 -> R.drawable.week_baby_27
    28 -> R.drawable.week_baby_28
    29 -> R.drawable.week_baby_29
    30 -> R.drawable.week_baby_30
    31 -> R.drawable.week_baby_31
    32 -> R.drawable.week_baby_32
    33 -> R.drawable.week_baby_33
    34 -> R.drawable.week_baby_34
    35 -> R.drawable.week_baby_35
    36 -> R.drawable.week_baby_36
    37 -> R.drawable.week_baby_37
    38 -> R.drawable.week_baby_38
    39 -> R.drawable.week_baby_39
    40 -> R.drawable.week_baby_40
    41 -> R.drawable.week_baby_41
    else -> null
}

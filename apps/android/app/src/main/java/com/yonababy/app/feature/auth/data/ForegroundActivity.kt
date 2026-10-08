package com.yonababy.app.feature.auth.data

import android.app.Activity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForegroundActivity @Inject constructor() {
    var current: Activity? = null
}

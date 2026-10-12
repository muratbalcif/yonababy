package com.yonababy.wear

import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester

object WatchSurfaceRefresh {
    fun push(context: Context) {
        runCatching { TileService.getUpdater(context).requestUpdate(PregnancyTileService::class.java) }
        listOf(
            WeekComplicationService::class.java,
            RemainingComplicationService::class.java,
            ProgressComplicationService::class.java,
        ).forEach { type ->
            runCatching {
                ComplicationDataSourceUpdateRequester
                    .create(context, ComponentName(context, type))
                    .requestUpdateAll()
            }
        }
    }
}

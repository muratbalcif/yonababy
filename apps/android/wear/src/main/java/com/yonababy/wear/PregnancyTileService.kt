package com.yonababy.wear

import android.content.Intent
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.yonababy.core.watchface.WatchSummaryKind
import com.yonababy.core.watchface.watchSummary
import com.google.common.util.concurrent.ListenableFuture

class PregnancyTileService : TileService() {
    override fun onTileRequest(requestParams: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val summary = watchSummary(WatchDiskStore(filesDir).read().face)
        val title = when (summary.kind) {
            WatchSummaryKind.Pregnant -> summary.weekTitle.orEmpty()
            WatchSummaryKind.Born -> getString(R.string.watch_birth_title)
            WatchSummaryKind.NeedsDate -> getString(R.string.when_pregnancy_date_added_phone_week)
            WatchSummaryKind.Empty -> getString(R.string.not_synced_yet)
        }
        val detail = when (summary.kind) {
            WatchSummaryKind.Pregnant -> summary.remaining.orEmpty()
            else -> ""
        }
        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES)
            .setTileTimeline(
                TimelineBuilders.Timeline.fromLayoutElement(
                    column(title, detail),
                ),
            )
            .build()
        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> {
        return Futures.immediateFuture(ResourceBuilders.Resources.Builder().setVersion(RESOURCES).build())
    }

    private fun column(title: String, detail: String): LayoutElementBuilders.LayoutElement {
        val open = ModifiersBuilders.Clickable.Builder()
            .setId("open")
            .setOnClick(launchApp())
            .build()
        val column = LayoutElementBuilders.Column.Builder()
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(open).build())
            .setWidth(DimensionBuilders.expand())
            .addContent(text(title, 16f))
        if (detail.isNotBlank()) column.addContent(text(detail, 12f))
        return column.build()
    }

    private fun text(value: String, size: Float): LayoutElementBuilders.LayoutElement {
        return LayoutElementBuilders.Text.Builder()
            .setText(value)
            .setMaxLines(2)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(DimensionBuilders.sp(size))
                    .setColor(ColorBuilders.argb(0xFF8C306D.toInt()))
                    .build(),
            )
            .build()
    }

    private fun launchApp(): ActionBuilders.Action {
        val activity = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(packageName)
            .setClassName(WatchActivity::class.java.name)
            .build()
        return ActionBuilders.LaunchAction.Builder().setAndroidActivity(activity).build()
    }

    private companion object {
        const val RESOURCES = "1"
    }
}

fun openWatchIntent(context: android.content.Context): Intent {
    return Intent(context, WatchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

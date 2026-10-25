package com.yonababy.wear

import com.yonababy.core.watchface.localization.localized

import android.app.PendingIntent
import android.content.Context
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import com.yonababy.core.watchface.WatchSummary
import com.yonababy.core.watchface.WatchSummaryKind
import com.yonababy.core.watchface.watchSummary

class WeekComplicationService : ComplicationDataSourceService() {
    override fun onComplicationRequest(request: ComplicationRequest, listener: ComplicationRequestListener) {
        listener.onComplicationData(weekData(this, watchSummary(WatchDiskStore(filesDir).read().face)))
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData {
        return shortText(this, "24", getString(R.string.watch_complication_week))
    }
}

class RemainingComplicationService : ComplicationDataSourceService() {
    override fun onComplicationRequest(request: ComplicationRequest, listener: ComplicationRequestListener) {
        listener.onComplicationData(remainingData(this, watchSummary(WatchDiskStore(filesDir).read().face)))
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData {
        return shortText(this, "90", getString(R.string.watch_complication_remaining))
    }
}

class ProgressComplicationService : ComplicationDataSourceService() {
    override fun onComplicationRequest(request: ComplicationRequest, listener: ComplicationRequestListener) {
        listener.onComplicationData(progressData(this, watchSummary(WatchDiskStore(filesDir).read().face)))
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData {
        return ranged(this, 61, getString(R.string.watch_complication_progress))
    }
}

private fun weekData(context: Context, summary: WatchSummary): ComplicationData {
    val number = summary.weekNumber
    if (summary.kind != WatchSummaryKind.Pregnant || number.isNullOrBlank()) return NoDataComplicationData()
    return shortText(context, number, context.getString(R.string.watch_complication_week))
}

private fun remainingData(context: Context, summary: WatchSummary): ComplicationData {
    val days = summary.daysRemaining
    if (summary.kind != WatchSummaryKind.Pregnant || days == null) return NoDataComplicationData()
    return shortText(context, days.toString(), context.getString(R.string.watch_complication_remaining))
}

private fun progressData(context: Context, summary: WatchSummary): ComplicationData {
    if (summary.kind != WatchSummaryKind.Pregnant) return NoDataComplicationData()
    return ranged(context, summary.progressPercent, context.getString(R.string.watch_complication_progress))
}

private fun shortText(context: Context, value: String, label: String): ComplicationData {
    return ShortTextComplicationData.Builder(
        PlainComplicationText.Builder(value).build(),
        PlainComplicationText.Builder(label).build(),
    ).setTitle(PlainComplicationText.Builder(label).build())
        .setTapAction(open(context))
        .build()
}

private fun ranged(context: Context, percent: Int, label: String): ComplicationData {
    return RangedValueComplicationData.Builder(
        value = percent.toFloat(),
        min = 0f,
        max = 100f,
        contentDescription = PlainComplicationText.Builder(label).build(),
    ).setText(PlainComplicationText.Builder(localized("loc_watchscreens_", percent)).build())
        .setTapAction(open(context))
        .build()
}

private fun open(context: Context): PendingIntent {
    return PendingIntent.getActivity(
        context,
        0,
        openWatchIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

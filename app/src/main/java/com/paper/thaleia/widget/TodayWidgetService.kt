package com.paper.thaleia.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

/** Supplies the scrollable label list for the tall widget on Android 11 and older. */
class TodayWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory =
        TodayWidgetFactory(applicationContext)
}

private class TodayWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {
    private var rows: List<WidgetRow> = emptyList()
    private var style: WidgetStyle = widgetStyleFor(AppSkin.DEFAULT, isNightTheme(context))

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val loaded = runBlocking(Dispatchers.IO) {
            val settingsStore = SettingsStore(context)
            val loadedStyle = widgetStyleFor(settingsStore.loadSkin(), isNightTheme(context))
            val repository = TodayWidgetProvider.createRepository(context)
            val entry = repository.getDayEntry(LocalDate.now())
            val categoryOrder = settingsStore.loadVisibleCategoryOrder()
            val catalog = settingsStore.loadCustomLogCatalog()
            Pair(buildWidgetRows(context, entry, categoryOrder, catalog), loadedStyle)
        }
        rows = loaded.first
        style = loaded.second
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = rows.getOrNull(position) ?: return null
        return when (row) {
            is WidgetRow.Header -> widgetHeaderViews(context, row.title, style)
            is WidgetRow.Label -> widgetLabelViews(context, row, style).apply {
                setOnClickFillInIntent(com.paper.thaleia.R.id.widget_list_item, labelFillInIntent(row))
            }
        }
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true

    override fun onDestroy() {
        rows = emptyList()
    }
}

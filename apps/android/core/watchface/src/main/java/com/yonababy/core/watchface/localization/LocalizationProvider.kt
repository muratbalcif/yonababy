package com.yonababy.core.watchface.localization

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/** Providers start before Application.onCreate and its injected model instances. */
class LocalizationProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = requireNotNull(context).applicationContext
        LocalizedStrings.resolver = StringResolver { key, arguments ->
            val resource = app.resources.getIdentifier(key, "string", app.packageName)
            require(resource != 0) { "Missing localized resource: $key" }
            if (arguments.isEmpty()) app.getString(resource) else app.getString(resource, *arguments)
        }
        return true
    }
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}

package com.yonababy.app.feature.prenatal.presentation

import com.yonababy.app.feature.prenatal.model.PrenatalItem
import com.yonababy.app.feature.prenatal.model.PrenatalWrite

interface PrenatalActions {
    fun load()
    fun save(item: PrenatalItem, body: PrenatalWrite)
    fun addCustom(title: String)
    fun remove(item: PrenatalItem)
    fun attach(item: PrenatalItem, bytes: ByteArray, mimeType: String, fileName: String)
}

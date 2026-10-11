package com.yonababy.app.feature.hospitalbag.presentation

import com.yonababy.app.feature.hospitalbag.model.HospitalBagItem
import com.yonababy.app.feature.hospitalbag.state.HospitalBagPage

interface HospitalBagActions {
    fun load()
    fun togglePacked(item: HospitalBagItem)
    fun setStatus(item: HospitalBagItem, status: String)
    fun saveDetails(item: HospitalBagItem, quantity: Int, note: String)
    fun addCustom(categoryId: String, name: String, quantity: Int)
    fun remove(item: HospitalBagItem)
    fun askReset(open: Boolean)
    fun reset()
    fun selectPage(page: HospitalBagPage)
    fun openList(code: String)
    fun closeList()
    fun applyList(code: String, itemIds: List<String>?)
}

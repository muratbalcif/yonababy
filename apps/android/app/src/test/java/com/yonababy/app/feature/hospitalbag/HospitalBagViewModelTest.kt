package com.yonababy.app.feature.hospitalbag

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.hospitalbag.domain.repository.HospitalBagRepository
import com.yonababy.app.feature.hospitalbag.model.HospitalBag
import com.yonababy.app.feature.hospitalbag.model.HospitalBagCategory
import com.yonababy.app.feature.hospitalbag.model.HospitalBagItem
import com.yonababy.app.feature.hospitalbag.model.HospitalBagApply
import com.yonababy.app.feature.hospitalbag.model.HospitalBagGuide
import com.yonababy.app.feature.hospitalbag.model.HospitalBagList
import com.yonababy.app.feature.hospitalbag.model.HospitalBagListDetail
import com.yonababy.app.feature.hospitalbag.model.HospitalBagWrite
import com.yonababy.app.feature.hospitalbag.viewmodel.HospitalBagViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HospitalBagViewModelTest {
    private val item = HospitalBagItem(id = null, templateItemId = "gown", nameTr = "Gecelik", status = "NOT_STARTED", quantity = 2)
    private val bag = HospitalBag(packedCount = 0, totalCount = 1, categories = listOf(HospitalBagCategory(id = "mother", nameTr = "Anne için", items = listOf(item))))
    private val repo = FakeBag(bag)
    private val model = HospitalBagViewModel(repo)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun failedPackDoesNotLookComplete() {
        model.load()
        repo.fail = true
        model.togglePacked(item)
        assertEquals(0, model.state.value.bag?.packedCount)
        assertEquals("NOT_STARTED", model.state.value.bag?.categories?.first()?.items?.first()?.status)
        assertEquals("olmadı", model.state.value.error)
    }

    @Test
    fun successfulPackUsesTheServerBag() {
        model.load()
        repo.next = bag.copy(packedCount = 1, categories = listOf(bag.categories.first().copy(items = listOf(item.copy(id = "row", status = "PACKED")))))
        model.togglePacked(item)
        assertEquals(1, model.state.value.bag?.packedCount)
        assertNull(model.state.value.error)
    }
}

private class FakeBag(var bag: HospitalBag) : HospitalBagRepository {
    var fail = false
    var next: HospitalBag? = null
    override suspend fun load() = bag
    override suspend fun add(body: HospitalBagWrite): HospitalBag = reply()
    override suspend fun update(id: String, body: HospitalBagWrite) = reply()
    override suspend fun remove(id: String) = reply()
    override suspend fun reset() = reply()
    override suspend fun lists() = emptyList<HospitalBagList>()
    override suspend fun list(code: String) = HospitalBagListDetail(code = code)
    override suspend fun applyList(code: String, itemIds: List<String>?) = HospitalBagApply(bag = reply())
    override suspend fun guides() = emptyList<HospitalBagGuide>()
    private fun reply(): HospitalBag {
        if (fail) throw ApiException(400, "olmadı")
        return next ?: bag
    }
}

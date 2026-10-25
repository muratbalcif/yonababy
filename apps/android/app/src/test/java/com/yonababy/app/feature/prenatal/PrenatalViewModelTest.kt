package com.yonababy.app.feature.prenatal

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.prenatal.domain.repository.PrenatalRepository
import com.yonababy.app.feature.prenatal.model.PrenatalBoard
import com.yonababy.app.feature.prenatal.model.PrenatalItem
import com.yonababy.app.feature.prenatal.model.PrenatalWrite
import com.yonababy.app.feature.prenatal.model.prenatalKindLabel
import com.yonababy.app.feature.prenatal.model.prenatalScreeningNote
import com.yonababy.app.feature.prenatal.viewmodel.PrenatalViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrenatalViewModelTest {
    private val item = PrenatalItem(id = "row", definitionId = "combined", titleTr = "İkili tarama", status = "NOT_PLANNED", alternative = true, testKind = "SCREENING", mandatory = false)
    private val board = PrenatalBoard(week = 12, day = 2, calendar = listOf(item), upcoming = listOf(item))
    private val repo = FakePrenatal(board)
    private val model = PrenatalViewModel(repo)

    @Before fun setUp() { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun failedSaveKeepsThePreviousPlan() {
        model.load()
        repo.fail = true
        model.save(item, PrenatalWrite(status = "COMPLETED"))
        assertEquals("NOT_PLANNED", model.state.value.board?.calendar?.first()?.status)
        assertEquals("olmadı", model.state.value.error)
    }

    @Test
    fun screeningCopyDoesNotCallTheTestRequired() {
        val label = prenatalKindLabel("SCREENING", false)
        val note = prenatalScreeningNote(item, false)
        assertFalse(label.contains("Zorunlu"))
        assertFalse(note.contains("Zorunlu"))
        assertFalse(item.mandatory)
    }
}

private class FakePrenatal(var board: PrenatalBoard) : PrenatalRepository {
    var fail = false
    override suspend fun load() = board
    override suspend fun add(body: PrenatalWrite) = reply()
    override suspend fun update(id: String, body: PrenatalWrite) = reply()
    override suspend fun remove(id: String) = reply()
    override suspend fun attach(id: String, bytes: ByteArray, mimeType: String, fileName: String) = reply()
    private fun reply(): PrenatalBoard {
        if (fail) throw ApiException(400, "olmadı")
        return board
    }
}

package com.yonababy.app

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.WeekWire
import com.yonababy.app.api.apiGson
import com.yonababy.app.api.parseErrorMessage
import com.yonababy.app.api.toPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class ApiJsonTest {
    @Test
    fun anErrorArrayBecomesOneMessage() {
        val message = parseErrorMessage("""{"message":["E-posta gerekli","Parola kısa"]}""", "İşlem tamamlanamadı.")
        assertEquals("E-posta gerekli, Parola kısa", message)
    }

    @Test
    fun aDifferentWeekIsRejected() {
        val wire = apiGson.fromJson("""{"week":9,"timing":"current"}""", WeekWire::class.java)
        try {
            wire.toPayload(8)
            fail()
        } catch (error: ApiException) {
            assertEquals("Gelişim notu alınamadı.", error.message)
        }
    }

    @Test
    fun aSizeWithoutASourceIsHidden() {
        val wire = apiGson.fromJson(
            """{"week":8,"timing":"current","size":{"comparisonName":"limon","length":{"value":1.6,"unit":"cm","measurementType":"crown_rump"}}}""",
            WeekWire::class.java,
        )
        assertNull(wire.toPayload(8).size)
    }
}
package com.yonababy.app.feature.auth.data.api

import com.yonababy.app.api.AuthWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.ParameterizedType
import java.lang.reflect.WildcardType

class GuestResponseShrinkTest {
    @Test
    fun guestContinuationCarriesAuthWire() {
        val method = AuthApi::class.java.methods.first { it.name == "guest" }
        val continuation = method.genericParameterTypes.last() as ParameterizedType
        val bound = (continuation.actualTypeArguments.single() as WildcardType).lowerBounds.single()
        assertEquals(AuthWire::class.java, bound)
    }

    @Test
    fun releaseRulesKeepReflectedResponseModels() {
        val rules = listOf(File("proguard-rules.pro"), File("app/proguard-rules.pro")).first { it.exists() }.readText()
        listOf(
            "com.yonababy.app.api.**",
            "com.yonababy.app.feature.hospitalbag.model.**",
            "com.yonababy.app.feature.guide.model.**",
            "com.yonababy.app.feature.journal.data.api.**",
            "com.yonababy.app.feature.birth.data.StoryAccessWire",
        ).forEach { type ->
            assertTrue(rules.contains("-keep,allowobfuscation class $type"))
        }
    }
}

package com.yonababy.core.watchface.localization

import com.yonababy.core.watchface.DhikrClockRules
import com.yonababy.core.watchface.WatchFaceRules
import com.yonababy.core.watchface.dhikrDisplayName
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizedStringsTest {
    private val fixture = ClasspathStringResolver(listOf("localization_fixture.xml"))

    @Test fun positionalArgumentsCanChangeOrder() {
        assertEquals("ikinci · ilk", fixture.resolve("positioned", arrayOf("ilk", "ikinci")))
    }

    @Test fun literalAndFormattedPercentRemainSingleCharacters() {
        assertEquals("50%", fixture.resolve("literal_percent", emptyArray()))
        assertEquals("50%", fixture.resolve("formatted_percent", arrayOf(50)))
    }

    @Test fun nativeEscapesAreDecodedWithoutAndroid() {
        assertEquals("Bebeğin'in \"anı\" defteri\nİkinci satır", fixture.resolve("escaped", emptyArray()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingKeysFailExplicitly() {
        fixture.resolve("missing", emptyArray())
    }

    @Test fun canonicalResourcesServePureDomainModels() {
        assertEquals("Doğuma 12 gün kaldı", WatchFaceRules.remainingLine(12))
        assertEquals("Subhanallah", dhikrDisplayName(DhikrClockRules.names.first()))
    }

    @Test fun resolverCanBeInjectedWithoutAnAndroidContext() {
        val original = LocalizedStrings.resolver
        try {
            LocalizedStrings.resolver = StringResolver { key, args -> "$key:${args.joinToString()}" }
            assertEquals("sample:a, 2", localized("sample", "a", 2))
        } finally {
            LocalizedStrings.resolver = original
        }
    }
}

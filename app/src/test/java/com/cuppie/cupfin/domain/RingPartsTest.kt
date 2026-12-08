package com.cuppie.cupfin.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RingPartsTest {
    private val catalogue = listOf("food", "taxi", "cafe", "health", "gifts", "sport", "edu")
    private fun shares(vararg p: Pair<String, Long>) = categoryShares(mapOf(*p), catalogue::indexOf)

    @Test fun legendIsEveryCategoryLargestFirstTiesInCatalogueOrder() {
        val s = shares("cafe" to 100, "food" to 100, "health" to 300, "edu" to 0)
        assertEquals(listOf("health", "food", "cafe"), s.map { it.first })
    }

    @Test fun everyCategoryGetsItsOwnSegment() {
        val parts = ringParts(shares("food" to 500_000, "taxi" to 300_000, "cafe" to 150_000, "health" to 50_000))
        assertEquals(listOf("food", "taxi", "cafe", "health"), parts.map { it.key })
    }

    @Test fun oneSmallCategoryKeepsItsSegment() {
        val parts = ringParts(shares("food" to 980, "taxi" to 20))
        assertEquals(listOf("food", "taxi"), parts.map { it.key })
    }

    @Test fun severalSmallCategoriesShareOneSegmentAtTheEnd() {
        val parts = ringParts(shares("food" to 900, "taxi" to 50, "gifts" to 20, "sport" to 20, "edu" to 10))
        assertEquals(listOf("food", "taxi", REST_KEY), parts.map { it.key })
        assertEquals(listOf("gifts", "sport", "edu"), parts.last().ids)
        assertEquals(50L, parts.last().amount)
    }

    @Test fun nothingSpentIsNoRing() {
        assertEquals(emptyList<RingPart>(), ringParts(shares()))
    }
}

package com.cuppie.cupfin.domain

/** One ring segment: a single category, or several small ones together (key [REST_KEY]). */
data class RingPart(val key: String, val ids: List<String>, val amount: Long)

/** The ring part that holds several small categories. */
const val REST_KEY = "rest"

/**
 * HANDOFF §8.3: below this share a segment is too small for its own body, percentage or badge
 * (about 11° of the ring).
 */
const val RING_SMALL_SHARE = 0.03

/**
 * The period's categories of one direction, largest first; ties keep the catalogue order ([rank]).
 * Categories with nothing in the period are left out. This is the legend: every category, one row each.
 */
fun categoryShares(amounts: Map<String, Long>, rank: (String) -> Int): List<Pair<String, Long>> =
    amounts.filter { it.value > 0 }.toList().sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { rank(it.first) })

/**
 * HANDOFF §8.3: every category is its own ring segment. Only when two or more are each under
 * [RING_SMALL_SHARE] of the total do those share one segment, last on the ring; a single small one
 * keeps its own. [shares] comes from [categoryShares].
 */
fun ringParts(shares: List<Pair<String, Long>>): List<RingPart> {
    val total = shares.sumOf { it.second }
    if (total <= 0) return emptyList()
    val (big, small) = shares.partition { it.second >= total * RING_SMALL_SHARE }
    if (small.size < 2) return shares.map { (id, v) -> RingPart(id, listOf(id), v) }
    return big.map { (id, v) -> RingPart(id, listOf(id), v) } + RingPart(REST_KEY, small.map { it.first }, small.sumOf { it.second })
}

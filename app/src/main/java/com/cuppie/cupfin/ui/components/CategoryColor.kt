package com.cuppie.cupfin.ui.components

import androidx.compose.ui.graphics.Color
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.data.Category

/** HANDOFF §4.2: the category's colour, used for its icon wherever it appears. */
val Category.tint: Color get() = Color(color)

/** HANDOFF §8.3: a ring segment takes its category's colour, so recolouring a category recolours its segment. */
fun ringColor(slot: Int): Color = Categories[Categories.ringSlots[slot]].tint

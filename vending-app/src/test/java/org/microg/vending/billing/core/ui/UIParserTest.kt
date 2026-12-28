// SPDX-License-Identifier: Apache-2.0

package org.microg.vending.billing.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.microg.vending.billing.proto.AcquireResponse
import org.microg.vending.billing.proto.ContentComponent
import org.microg.vending.billing.proto.PlayTextView
import org.microg.vending.billing.proto.Screen
import org.microg.vending.billing.proto.TextInfo
import org.microg.vending.billing.proto.UiComponents
import org.microg.vending.billing.proto.ViewGroup
import org.microg.vending.billing.proto.ViewInfo

class UIParserTest {
    private fun parse(view: ViewInfo, text: TextInfo = TextInfo()): BComponent {
        val component = ContentComponent(
            viewInfo = view,
            viewGroup = ViewGroup(playTextView = PlayTextView(textInfo = text))
        )
        val screen = Screen(uiComponents = UiComponents(contentComponent2 = listOf(component)))
        val response = AcquireResponse(screen = mapOf("sheet" to screen))
        return parseAcquireResponse(response).screenMap.getValue("sheet").uiComponents!!.contentComponents.single()
    }

    private val explicitSpacing = ViewInfo(
        startMargin = 1f, topMargin = 2f, endMargin = 3f, bottomMargin = 4f,
        startPadding = 5f, topPadding = 6f, endPadding = 7f, bottomPadding = 8f
    )

    @Test
    fun missingTypesPreserveExplicitMarginsAndPadding() {
        val expected = BViewInfo(
            startMargin = 1f, topMargin = 2f, endMargin = 3f, bottomMargin = 4f,
            startPadding = 5f, topPadding = 6f, endPadding = 7f, bottomPadding = 8f
        )
        assertEquals(expected, parse(explicitSpacing).viewInfo)
        assertEquals(expected, parse(explicitSpacing.copy(startMarginType = 0, topPaddingType = 0)).viewInfo)
    }

    @Test
    fun explicitTypesOverrideEachSpacingValueIncludingZeroDp() {
        val view = explicitSpacing.copy(
            startMarginType = 5, topMarginType = 4, endMarginType = 3, bottomMarginType = 2,
            startPaddingType = 1, topPaddingType = 6, endPaddingType = 10, bottomPaddingType = 11
        )
        val expected = BViewInfo(
            startMargin = 16f, topMargin = 12f, endMargin = 8f, bottomMargin = 4f,
            startPadding = 2f, topPadding = 24f, endPadding = 0f, bottomPadding = 6f
        )
        assertEquals(expected, parse(view).viewInfo)
    }

    @Test
    fun missingColorsStayNull() {
        val view = parse(ViewInfo()).viewInfo!!
        assertNull(view.borderColorType)
        assertNull(view.backgroundColorType)
    }

    @Test
    fun enumFieldsUseProtoValuesAndIgnoreUnknownValues() {
        val component = parse(
            ViewInfo(backgroundColorType = 55, borderColorType = 69, gravity = listOf(2, 3, 7, 999)),
            TextInfo(textColorType = 62, textAlignmentType = 2, gravity = listOf(4, 12))
        )
        val view = component.viewInfo!!
        assertEquals(ColorType.YOUTUBE_COMMERCE_NEUTRAL_BLUE_RIPPLE, view.backgroundColorType)
        assertEquals(ColorType.YOUTUBE_COMMERCE_TEAL_3, view.borderColorType)
        assertEquals(listOf(BGravity.CENTER, BGravity.CENTER_HORIZONTAL, BGravity.END), view.gravityList)
        val text = component.viewGroup!!.playTextView!!.textInfo!!
        assertEquals(ColorType.YOUTUBE_COMMERCE_NEUTRAL_BLUE_2, text.colorType)
        assertEquals(TextAlignmentType.TEXT_ALIGNMENT_CENTER, text.textAlignmentType)
        assertEquals(listOf(BGravity.CENTER_VERTICAL, BGravity.RIGHT), text.gravityList)
    }

    @Test
    fun unknownColorAndAlignmentDoNotCrashTheSheet() {
        val component = parse(
            ViewInfo(backgroundColorType = 999, borderColorType = -1),
            TextInfo(textColorType = 999, textAlignmentType = -1)
        )
        assertEquals(BViewInfo(), component.viewInfo)
        assertEquals(BTextInfo(), component.viewGroup!!.playTextView!!.textInfo)
    }
}

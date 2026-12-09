package com.example.presentation.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleSpringAndSwitchPhysicsTest {

    @Test
    fun `bellCurveStretch hits exact zero at endpoints, one at midpoint, and is symmetric`() {
        assertEquals(0f, bellCurveStretch(-0.1f), 1e-5f)
        assertEquals(0f, bellCurveStretch(0f), 1e-5f)
        assertEquals(1f, bellCurveStretch(0.5f), 1e-5f)
        assertEquals(0f, bellCurveStretch(1f), 1e-5f)
        assertEquals(0f, bellCurveStretch(1.1f), 1e-5f)

        assertEquals(bellCurveStretch(0.25f), bellCurveStretch(0.75f), 1e-5f)
        assertTrue(bellCurveStretch(0.25f) > 0f)
        assertTrue(bellCurveStretch(0.5f) > bellCurveStretch(0.35f))
        assertTrue(bellCurveStretch(0.35f) > bellCurveStretch(0.15f))
    }

    @Test
    fun `switch thumb stretches horizontally and pinches vertically mid-travel`() {
        val restOff = computeSwitchThumbGeometry(progress = 0f, holdStretch = 0f)
        assertEquals(SWITCH_THUMB_SIZE_DP, restOff.widthDp, 1e-4f)
        assertEquals(SWITCH_THUMB_SIZE_DP, restOff.heightDp, 1e-4f)
        assertEquals(SWITCH_INSET_DP, restOff.offsetXDp, 1e-4f)

        val mid = computeSwitchThumbGeometry(progress = 0.5f, holdStretch = 0f)
        assertTrue("Expected thumb width to expand mid-flight", mid.widthDp > SWITCH_THUMB_SIZE_DP + 5f)
        assertTrue("Expected thumb height to pinch mid-flight", mid.heightDp < SWITCH_THUMB_SIZE_DP - 1f)

        val restOn = computeSwitchThumbGeometry(progress = 1f, holdStretch = 0f)
        assertEquals(SWITCH_THUMB_SIZE_DP, restOn.widthDp, 1e-4f)
        assertEquals(SWITCH_TRACK_WIDTH_DP - SWITCH_INSET_DP - SWITCH_THUMB_SIZE_DP, restOn.offsetXDp, 1e-4f)
    }

    @Test
    fun `switch thumb widens when pressed and held, anchors inward, and squishes on overshoot`() {
        val heldOff = computeSwitchThumbGeometry(progress = 0f, holdStretch = 1f)
        assertTrue(heldOff.widthDp > SWITCH_THUMB_SIZE_DP + 4f)
        assertEquals(SWITCH_INSET_DP, heldOff.offsetXDp, 1e-4f)

        val heldOn = computeSwitchThumbGeometry(progress = 1f, holdStretch = 1f)
        assertTrue(heldOn.widthDp > SWITCH_THUMB_SIZE_DP + 4f)
        assertEquals(SWITCH_TRACK_WIDTH_DP - SWITCH_INSET_DP, heldOn.offsetXDp + heldOn.widthDp, 1e-4f)

        val overshootOn = computeSwitchThumbGeometry(progress = 1.08f, holdStretch = 0f)
        assertTrue("Expected subtle width squish on edge overshoot", overshootOn.widthDp < SWITCH_THUMB_SIZE_DP)
        assertTrue("Expected subtle height rebound on edge overshoot", overshootOn.heightDp > SWITCH_THUMB_SIZE_DP)
    }

    @Test
    fun `reduced motion disables switch stretch and overshoot`() {
        val mid = computeSwitchThumbGeometry(progress = 0.5f, holdStretch = 1f, reducedMotion = true)
        assertEquals(SWITCH_THUMB_SIZE_DP, mid.widthDp, 1e-4f)
        assertEquals(SWITCH_THUMB_SIZE_DP, mid.heightDp, 1e-4f)

        val clamped = computeSwitchThumbGeometry(progress = 1.1f, holdStretch = 0f, reducedMotion = true)
        assertEquals(SWITCH_TRACK_WIDTH_DP - SWITCH_INSET_DP - SWITCH_THUMB_SIZE_DP, clamped.offsetXDp, 1e-4f)
    }

    @Test
    fun `apple rubber band formula exhibits diminishing resistance and never exceeds viewport`() {
        val dim = 1000f
        assertEquals(0f, com.example.presentation.theme.computeRubberBandOffset(0f, dim), 1e-4f)
        assertEquals(0f, com.example.presentation.theme.computeRubberBandOffset(-50f, dim), 1e-4f)

        val small = com.example.presentation.theme.computeRubberBandOffset(100f, dim)
        val medium = com.example.presentation.theme.computeRubberBandOffset(400f, dim)
        val huge = com.example.presentation.theme.computeRubberBandOffset(50_000f, dim)

        assertTrue(small > 0f && small < 100f * 0.55f)
        assertTrue(medium > small)
        assertTrue("Diminishing resistance expected", (medium - small) < (small * 3f))
        assertTrue("Must remain asymptotically below dimension", huge < dim)

        val scaleRest = com.example.presentation.theme.computeRubberBandScaleY(0f, dim)
        val scalePulled = com.example.presentation.theme.computeRubberBandScaleY(200f, dim)
        assertEquals(1f, scaleRest, 1e-5f)
        assertTrue(scalePulled > 1f && scalePulled <= 1.045f)
    }

    @Test
    fun `navbar pill stretches along bell curve mid-travel and squishes slightly on overshoot`() {
        val midOneHop = computeNavPillTransform(currentPos = 0.5f, fromPos = 0f, toPos = 1f)
        val midTwoHop = computeNavPillTransform(currentPos = 1.0f, fromPos = 0f, toPos = 2f)
        assertTrue(midOneHop.scaleX > 1.10f)
        assertTrue(midOneHop.scaleY < 0.95f)
        assertTrue("2-tab jump should stretch wider than 1-tab hop", midTwoHop.scaleX > midOneHop.scaleX)

        val overshoot = computeNavPillTransform(currentPos = 2.08f, fromPos = 0f, toPos = 2f)
        assertTrue(overshoot.offsetSlots > 2.0f)
        assertTrue(overshoot.scaleX < 1.0f)

        val reduced = computeNavPillTransform(currentPos = 1.0f, fromPos = 0f, toPos = 2f, reducedMotion = true)
        assertEquals(1f, reduced.scaleX, 1e-5f)
        assertEquals(1f, reduced.scaleY, 1e-5f)
    }
}

package com.smscom.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun `numeros identiques quel que soit le format`() {
        assertTrue(samePhone("06 12 34 56 78", "+33612345678"))
        assertTrue(samePhone("0612345678", "0033 6 12 34 56 78"))
        assertTrue(samePhone("06.12.34.56.78", "06-12-34-56-78"))
    }

    @Test
    fun `numeros differents`() {
        assertFalse(samePhone("0612345678", "0612345679"))
        assertFalse(samePhone("", "0612345678"))
    }

    @Test
    fun `numero court compare exactement`() {
        assertTrue(samePhone("36179", "36 179"))
        assertFalse(samePhone("36179", "0612336179"))
    }

    @Test
    fun `comptage des SMS`() {
        assertEquals(1, smsSegments("a".repeat(160)))
        assertEquals(2, smsSegments("a".repeat(161)))
        assertEquals(1, smsSegments("Café à côté ? é è ù")) // é è ù à : alphabet GSM
        assertEquals(1, smsSegments("ç".repeat(70)))        // ç minuscule : Unicode
        assertEquals(2, smsSegments("ç".repeat(71)))
        assertEquals(2, smsSegments("€".repeat(81)))         // € compte double
    }
}

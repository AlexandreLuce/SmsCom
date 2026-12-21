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

    @Test
    fun `reponse rattachee au dernier bouton envoye vers ce numero`() {
        val arrive = SmsButton(id = "a", name = "J'arrive", phone = "0612345678", message = "x")
        val rentre = SmsButton(id = "b", name = "Bien rentré", phone = "+33 6 12 34 56 78", message = "y")
        val autre = SmsButton(id = "c", name = "Autre", phone = "0700000000", message = "z")
        val buttons = listOf(arrive, rentre, autre)

        // Aucun envoi mémorisé : premier bouton correspondant.
        assertEquals(arrive, pickButtonForReply(buttons, "+33612345678", emptyMap()))
        // « Bien rentré » envoyé en dernier : c'est lui qui est retenu.
        assertEquals(rentre, pickButtonForReply(buttons, "+33612345678", mapOf("a" to 100L, "b" to 200L)))
        assertEquals(arrive, pickButtonForReply(buttons, "+33612345678", mapOf("a" to 300L, "b" to 200L)))
        // Un envoi vers un autre numéro n'influence pas le choix.
        assertEquals(arrive, pickButtonForReply(buttons, "+33612345678", mapOf("c" to 999L, "a" to 1L)))
        // Numéro inconnu.
        assertEquals(null, pickButtonForReply(buttons, "0699999999", mapOf("a" to 1L)))
    }

    @Test
    fun `mise en forme des numeros`() {
        assertEquals("06 12 34 56 78", formatPhone("0612345678"))
        assertEquals("06 12 34 56 78", formatPhone("06.12.34.56.78"))
        assertEquals("+33 6 12 34 56 78", formatPhone("+33612345678"))
        assertEquals("36179", formatPhone("36179"))
        assertEquals("+44 20 7946 0958", formatPhone("+44 20 7946 0958"))
    }
}

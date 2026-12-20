package com.smscom.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigFileTest {
    private val sample = listOf(
        SmsButton(name = "J'arrive", phone = "06 12 34 56 78", message = "J'arrive dans 10 min 🚗", colorIndex = 2),
        SmsButton(name = "Bien rentré", phone = "+33698765432", message = "Je suis bien rentré, à demain !"),
    )

    @Test
    fun `enregistrer puis charger restitue les memes boutons`() {
        assertEquals(sample, ConfigFile.fromJson(ConfigFile.toJson(sample)))
    }

    @Test
    fun `accepte une simple liste et genere les identifiants manquants`() {
        val loaded = ConfigFile.fromJson("""[{"name":"A","phone":"0612345678","message":"Salut"}]""")
        assertEquals(1, loaded.size)
        assertTrue(loaded[0].id.isNotBlank())
        assertEquals(0, loaded[0].colorIndex)
    }

    @Test(expected = Exception::class)
    fun `refuse un fichier invalide`() {
        ConfigFile.fromJson("""{"autre":"chose"}""")
    }

    @Test(expected = Exception::class)
    fun `refuse un bouton incomplet`() {
        ConfigFile.fromJson("""[{"name":"A","phone":"","message":"Salut"}]""")
    }
}

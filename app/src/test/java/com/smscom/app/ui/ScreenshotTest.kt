package com.smscom.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.smscom.app.data.Reply
import com.smscom.app.data.SendState
import com.smscom.app.data.SendStatus
import com.smscom.app.data.SmsButton
import com.smscom.app.ui.theme.SmsComTheme
import org.junit.Rule
import org.junit.Test

/**
 * Captures d'écran de l'interface (Paparazzi), produites par la CI
 * avec `./gradlew recordPaparazziDebug`, pour relire le design sans téléphone.
 */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val now = System.currentTimeMillis()

    private val buttons = listOf(
        SmsButton(id = "1", name = "J'arrive", phone = "0612345678", message = "J'arrive dans 10 minutes !", colorIndex = 0),
        SmsButton(id = "2", name = "Bien rentré", phone = "0612345678", message = "Je suis bien rentré, bonne soirée", colorIndex = 1),
        SmsButton(id = "3", name = "En retard", phone = "0698765432", message = "Désolé, j'ai un peu de retard", colorIndex = 3),
        SmsButton(id = "4", name = "Appelle-moi quand tu peux", phone = "0698765432", message = "Peux-tu me rappeler ?", colorIndex = 4),
        SmsButton(id = "5", name = "Courses", phone = "+33711223344", message = "Il faut du pain et du lait", colorIndex = 2),
    )

    private val replies = listOf(
        Reply(id = "r1", buttonId = "2", phone = "+33612345678", body = "Super, bonne nuit ! 😘", timestamp = now - 60_000),
        Reply(id = "r2", buttonId = "3", phone = "+33698765432", body = "Pas de souci, on t'attend.", timestamp = now - 3_600_000),
    )

    private val state = HomeUiState(
        buttons = buttons,
        replies = replies,
        replyButtons = mapOf("r1" to buttons[1], "r2" to buttons[2]),
        statuses = mapOf(
            "2" to SendStatus(SendState.SENT, now),
            "3" to SendStatus(SendState.FAILED, now),
            "4" to SendStatus(SendState.SENDING, now),
        ),
        lastSeen = now - 120_000,
    )

    private fun shot(dark: Boolean = false, content: @Composable () -> Unit) = paparazzi.snapshot {
        SmsComTheme(dark = dark, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.background) { content() }
        }
    }

    @Test fun accueil() = shot { HomeContent(state, HomeActions()) }

    @Test fun accueilSombre() = shot(dark = true) { HomeContent(state, HomeActions()) }

    @Test fun modeEdition() = shot { HomeContent(state.copy(editMode = true), HomeActions()) }

    @Test fun premierLancement() = shot {
        HomeContent(HomeUiState(permissionsOk = false), HomeActions())
    }

    @Test fun ficheBouton() = shot {
        EditButtonForm(
            draft = ButtonDraft("J'arrive", "06 12 34 56 78", "J'arrive dans 10 minutes !", 0),
            isNew = false, showErrors = false,
            onNameChange = {}, onPhoneChange = {}, onMessageChange = {}, onColorChange = {},
            onPickContact = {}, onCancel = {}, onSave = {}, onDuplicate = {}, onDelete = {},
        )
    }

    @Test fun ficheBoutonErreurs() = shot {
        EditButtonForm(
            draft = ButtonDraft(colorIndex = 5),
            isNew = true, showErrors = true,
            onNameChange = {}, onPhoneChange = {}, onMessageChange = {}, onColorChange = {},
            onPickContact = {}, onCancel = {}, onSave = {},
        )
    }
}

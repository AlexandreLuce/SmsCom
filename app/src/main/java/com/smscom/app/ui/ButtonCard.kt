package com.smscom.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smscom.app.data.SendState
import com.smscom.app.data.SendStatus
import com.smscom.app.data.SmsButton
import com.smscom.app.ui.theme.buttonColor
import kotlinx.coroutines.delay

private val SuccessGreen = Color(0xFF10B981)
private const val SENT_FEEDBACK_MS = 3_000L

/**
 * Bouton d'envoi épuré : uniquement le nom et la pastille d'envoi.
 * En mode édition : poignée de déplacement à gauche et crayon à la place de la pastille.
 */
@Composable
fun ButtonCard(
    button: SmsButton,
    status: SendStatus?,
    editMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dragging: Boolean = false,
    handleModifier: Modifier = Modifier,
) {
    val color = buttonColor(button.colorIndex)
    val elevation by animateDpAsState(if (dragging) 10.dp else 0.dp, label = "elevation")
    val scale by animateFloatAsState(if (dragging) 1.05f else 1f, label = "scale")
    Card(
        onClick = onClick,
        modifier = modifier
            .height(88.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        shape = RoundedCornerShape(24.dp),
        // Couleur opaque : le bouton déplacé ne laisse pas voir ceux qu'il survole.
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.14f).compositeOver(MaterialTheme.colorScheme.surface),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = if (editMode) BorderStroke(2.dp, color.copy(alpha = if (dragging) 1f else 0.6f)) else null,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize().padding(start = if (editMode) 4.dp else 16.dp, end = 12.dp),
        ) {
            if (editMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = handleModifier.size(width = 24.dp, height = 56.dp),
                ) {
                    Icon(
                        Icons.Rounded.DragIndicator, "Déplacer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                button.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(if (editMode) 4.dp else 8.dp))
            SendIndicator(status, editMode, color)
        }
    }
}

/** Pastille ronde : envoi, progression, succès (quelques secondes), échec ou modification. */
@Composable
private fun SendIndicator(status: SendStatus?, editMode: Boolean, color: Color) {
    var showSent by remember { mutableStateOf(false) }
    LaunchedEffect(status) {
        val remaining = if (status?.state == SendState.SENT) {
            SENT_FEEDBACK_MS - (System.currentTimeMillis() - status.timestamp)
        } else 0L
        showSent = remaining > 0
        if (showSent) { delay(remaining); showSent = false }
    }
    val sending = status?.state == SendState.SENDING
    val failed = status?.state == SendState.FAILED
    val background = when {
        editMode -> MaterialTheme.colorScheme.surface
        failed -> MaterialTheme.colorScheme.error
        showSent -> SuccessGreen
        else -> color
    }
    Box(
        contentAlignment = Alignment.Center,
        // En mode édition, pastille plus discrète pour laisser de la place au nom.
        modifier = Modifier.size(if (editMode) 36.dp else 48.dp).clip(CircleShape).background(background),
    ) {
        when {
            editMode -> Icon(Icons.Rounded.Edit, "Modifier", tint = color, modifier = Modifier.size(18.dp))
            sending -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color.White)
            // onError : contraste garanti en thème clair comme en thème sombre.
            failed -> Icon(Icons.Rounded.ErrorOutline, "Échec de l'envoi", tint = MaterialTheme.colorScheme.onError)
            showSent -> Icon(Icons.Rounded.Check, "Envoyé", tint = Color.White)
            else -> Icon(
                Icons.AutoMirrored.Rounded.Send, "Envoyer",
                tint = Color.White, modifier = Modifier.size(22.dp),
            )
        }
    }
}

package com.smscom.app.ui

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smscom.app.data.SmsButton
import com.smscom.app.data.smsSegments
import com.smscom.app.ui.theme.ButtonColors

/** Contenu saisi dans la fiche d'un bouton. */
data class ButtonDraft(
    val name: String = "",
    val phone: String = "",
    val message: String = "",
    val colorIndex: Int = 0,
) {
    val nameError get() = name.isBlank()
    val phoneError get() = phone.count { it.isDigit() } < 3
    val messageError get() = message.isBlank()
    val isValid get() = !nameError && !phoneError && !messageError
}

/** Fiche de création / modification d'un bouton, dans un panneau glissant. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditButtonSheet(
    initial: SmsButton?,
    defaultColorIndex: Int = 0,
    onDismiss: () -> Unit,
    onSave: (SmsButton) -> Unit,
    onDuplicate: (SmsButton) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // rememberSaveable : la saisie en cours survit à une rotation de l'écran.
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var phone by rememberSaveable { mutableStateOf(initial?.phone ?: "") }
    var message by rememberSaveable { mutableStateOf(initial?.message ?: "") }
    var colorIndex by rememberSaveable { mutableIntStateOf(initial?.colorIndex ?: defaultColorIndex) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val draft = ButtonDraft(name, phone, message, colorIndex)

    // Sélection d'un numéro dans les contacts (aucune autorisation requise).
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst()) {
                    phone = c.getString(0) ?: phone
                    if (name.isBlank()) name = c.getString(1) ?: ""
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        EditButtonForm(
            draft = draft,
            isNew = initial == null,
            showErrors = showErrors,
            onNameChange = { name = it },
            onPhoneChange = { v -> phone = v.filter { it.isDigit() || it in "+ .-()" } },
            onMessageChange = { message = it },
            onColorChange = { colorIndex = it },
            onPickContact = {
                pickContact.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
            },
            onCancel = onDismiss,
            onSave = {
                showErrors = true
                if (draft.isValid) {
                    val base = initial ?: SmsButton(name = "", phone = "", message = "")
                    onSave(
                        base.copy(
                            name = name.trim(),
                            phone = phone.trim(),
                            message = message.trim(),
                            colorIndex = colorIndex,
                        )
                    )
                }
            },
            onDuplicate = initial?.let { { onDuplicate(it) } },
            onDelete = initial?.let { { confirmDelete = true } },
        )
    }

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null) },
            title = { Text("Supprimer « ${initial.name} » ?") },
            text = { Text("Ce bouton sera définitivement supprimé.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(initial.id) }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } },
        )
    }
}

/** Formulaire de la fiche (sans état propre), avec aperçu du bouton en direct. */
@Composable
fun EditButtonForm(
    draft: ButtonDraft,
    isNew: Boolean,
    showErrors: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onColorChange: (Int) -> Unit,
    onPickContact: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDuplicate: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isNew) "Nouveau bouton" else "Modifier le bouton",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            onDuplicate?.let {
                IconButton(onClick = it) { Icon(Icons.Rounded.ContentCopy, "Dupliquer") }
            }
            onDelete?.let {
                IconButton(onClick = it) {
                    Icon(Icons.Rounded.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Aperçu du bouton tel qu'il apparaîtra.
        ButtonCard(
            button = SmsButton(
                id = "preview",
                name = draft.name.ifBlank { "Nom du bouton" },
                phone = draft.phone,
                message = draft.message,
                colorIndex = draft.colorIndex,
            ),
            status = null,
            editMode = false,
            onClick = {},
            modifier = Modifier.fillMaxWidth(0.5f),
        )

        OutlinedTextField(
            value = draft.name,
            onValueChange = onNameChange,
            label = { Text("Nom du bouton") },
            placeholder = { Text("Ex. : J'arrive") },
            singleLine = true,
            isError = showErrors && draft.nameError,
            supportingText = if (showErrors && draft.nameError) ({ Text("Indiquez un nom") }) else null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = draft.phone,
            onValueChange = onPhoneChange,
            label = { Text("Numéro de téléphone") },
            placeholder = { Text("06 12 34 56 78") },
            singleLine = true,
            isError = showErrors && draft.phoneError,
            supportingText = if (showErrors && draft.phoneError) ({ Text("Numéro incomplet") }) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            trailingIcon = {
                IconButton(onClick = onPickContact) { Icon(Icons.Rounded.Contacts, "Choisir un contact") }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = draft.message,
            onValueChange = onMessageChange,
            label = { Text("Message") },
            minLines = 3,
            maxLines = 8,
            isError = showErrors && draft.messageError,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            supportingText = {
                Text(
                    if (showErrors && draft.messageError) "Saisissez le message à envoyer"
                    else "${draft.message.length} caractères · ${smsSegments(draft.message)} SMS"
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Couleur", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            ButtonColors.forEachIndexed { i, c ->
                ColorDot(c, selected = i == draft.colorIndex) { onColorChange(i) }
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onCancel) { Text("Annuler") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onSave) { Text("Enregistrer") }
        }
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                else Modifier
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

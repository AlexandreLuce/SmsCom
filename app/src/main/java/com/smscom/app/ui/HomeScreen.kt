package com.smscom.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smscom.app.data.ConfigFile
import com.smscom.app.data.SendState
import com.smscom.app.data.SendStatus
import com.smscom.app.data.SmsButton
import com.smscom.app.data.SmsRepository
import com.smscom.app.sms.SmsSender
import com.smscom.app.ui.theme.ButtonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Autorisations demandées : envoi et réception des SMS, et notifications (Android 13+). */
private val APP_PERMISSIONS = buildList {
    add(Manifest.permission.SEND_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.smsPermissionsGranted() =
    granted(Manifest.permission.SEND_SMS) && granted(Manifest.permission.RECEIVE_SMS)

/**
 * Écran principal relié aux données : stockage, autorisations, envoi, fichiers,
 * dialogues. L'affichage lui-même est délégué à [HomeContent].
 */
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val buttons by SmsRepository.buttons.collectAsStateWithLifecycle()
    val replies by SmsRepository.replies.collectAsStateWithLifecycle()
    val statuses by SmsRepository.sendStatus.collectAsStateWithLifecycle()
    val lastSeen by SmsRepository.lastSeen.collectAsStateWithLifecycle()
    val confirmBeforeSend by SmsRepository.confirmBeforeSend.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    // État de l'écran, conservé lors d'une rotation (identifiants plutôt qu'objets).
    var editMode by rememberSaveable { mutableStateOf(false) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmSendId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClearReplies by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<List<SmsButton>?>(null) }

    fun openEditor(button: SmsButton?) { editingId = button?.id; showEditor = true }

    LaunchedEffect(buttons.isEmpty()) { if (buttons.isEmpty()) editMode = false }

    // ---- Autorisations ----
    var permissionsOk by remember { mutableStateOf(context.smsPermissionsGranted()) }
    var permissionsAsked by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionsOk = context.smsPermissionsGranted() }
    fun requestPermissions() = permissionLauncher.launch(APP_PERMISSIONS)

    LaunchedEffect(Unit) {
        // Une seule demande automatique par ouverture (pas à chaque rotation).
        if (!permissionsAsked && APP_PERMISSIONS.any { !context.granted(it) }) {
            permissionsAsked = true
            requestPermissions()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionsOk = context.smsPermissionsGranted() }

    // ---- Envoi ----
    fun send(button: SmsButton) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        SmsSender.send(context, button)
    }

    fun requestSend(button: SmsButton) {
        when {
            // Évite un double envoi par appuis répétés.
            statuses[button.id]?.state == SendState.SENDING -> Unit
            !context.granted(Manifest.permission.SEND_SMS) -> requestPermissions()
            confirmBeforeSend -> confirmSendId = button.id
            else -> send(button)
        }
    }

    // Signale chaque nouvel échec d'envoi, avec la possibilité de réessayer.
    val previousStatuses = remember { arrayOf<Map<String, SendStatus>>(statuses) }
    LaunchedEffect(statuses) {
        val newlyFailed = statuses.filter { (id, s) ->
            s.state == SendState.FAILED && previousStatuses[0][id]?.state != SendState.FAILED
        }.keys
        previousStatuses[0] = statuses
        for (id in newlyFailed) {
            val button = buttons.firstOrNull { it.id == id } ?: continue
            val result = snackbar.showSnackbar(
                "Échec de l'envoi de « ${button.name} »",
                actionLabel = "Réessayer",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) send(button)
        }
    }

    // ---- Enregistrement / chargement de la configuration ----
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val list = buttons
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { ConfigFile.write(context, uri, list) }.isSuccess }
            snackbar.showSnackbar(
                if (ok) "Configuration enregistrée (${buttonsLabel(list.size)})" else "Échec de l'enregistrement"
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { runCatching { ConfigFile.read(context, uri) }.getOrNull() }
            when {
                loaded == null -> snackbar.showSnackbar("Fichier de configuration invalide")
                loaded.isEmpty() -> snackbar.showSnackbar("Ce fichier ne contient aucun bouton")
                buttons.isEmpty() -> {
                    SmsRepository.replaceButtons(loaded)
                    snackbar.showSnackbar("Configuration chargée (${buttonsLabel(loaded.size)})")
                }
                else -> pendingImport = loaded
            }
        }
    }

    // Bouton de chaque réponse, calculé une fois par changement de données.
    val replyButtons = remember(buttons, replies) {
        replies.associate { it.id to SmsRepository.buttonOf(it) }
    }

    HomeContent(
        state = HomeUiState(
            buttons = buttons,
            replies = replies,
            replyButtons = replyButtons,
            statuses = statuses,
            lastSeen = lastSeen,
            editMode = editMode,
            permissionsOk = permissionsOk,
            confirmBeforeSend = confirmBeforeSend,
        ),
        actions = remember {
            HomeActions(
                onEditModeChange = { editMode = it },
                onAddButton = { openEditor(null) },
                onEditButton = { openEditor(it) },
                onSendButton = { requestSend(it) },
                onReorder = { SmsRepository.reorderButtons(it) },
                onDeleteReply = { SmsRepository.deleteReply(it) },
                onClearReplies = { confirmClearReplies = true },
                onExport = { exportLauncher.launch(ConfigFile.suggestedName()) },
                onImport = { importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream")) },
                onConfirmBeforeSendChange = { SmsRepository.setConfirmBeforeSend(it) },
                onGrantPermissions = { requestPermissions() },
            )
        },
        snackbar = snackbar,
    )

    // ---- Dialogues ----

    buttons.firstOrNull { it.id == confirmSendId }?.let { b ->
        ConfirmSendDialog(
            button = b,
            onDismiss = { confirmSendId = null },
            onConfirm = { confirmSendId = null; send(b) },
        )
    }

    pendingImport?.let { loaded ->
        ImportDialog(
            loadedCount = loaded.size,
            currentCount = buttons.size,
            onDismiss = { pendingImport = null },
            onMerge = {
                SmsRepository.mergeButtons(loaded); pendingImport = null
                toast("${buttonsLabel(loaded.size)} ajouté${if (loaded.size > 1) "s" else ""}")
            },
            onReplace = {
                SmsRepository.replaceButtons(loaded); pendingImport = null
                toast("Configuration chargée (${buttonsLabel(loaded.size)})")
            },
        )
    }

    if (confirmClearReplies) {
        ClearRepliesDialog(
            count = replies.size,
            onDismiss = { confirmClearReplies = false },
            onConfirm = { SmsRepository.clearReplies(); confirmClearReplies = false },
        )
    }

    if (showEditor) {
        EditButtonSheet(
            initial = buttons.firstOrNull { it.id == editingId },
            // Nouveau bouton : couleur suivante de la palette, pour varier automatiquement.
            defaultColorIndex = buttons.size % ButtonColors.size,
            onDismiss = { showEditor = false },
            onSave = { SmsRepository.upsertButton(it); showEditor = false },
            onDuplicate = { original ->
                SmsRepository.upsertButton(original.copy(id = SmsButton.newId(), name = "${original.name} (copie)"))
                showEditor = false
                toast("« ${original.name} » dupliqué")
            },
            onDelete = { id ->
                SmsRepository.deleteButton(id); showEditor = false
                toast("Bouton supprimé")
            },
        )
    }
}

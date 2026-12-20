package com.smscom.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smscom.app.data.ConfigFile
import com.smscom.app.data.SendState
import com.smscom.app.data.SmsButton
import com.smscom.app.data.SmsRepository
import com.smscom.app.data.samePhone
import com.smscom.app.sms.SmsSender
import com.smscom.app.ui.theme.ButtonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val buttons by SmsRepository.buttons.collectAsStateWithLifecycle()
    val replies by SmsRepository.replies.collectAsStateWithLifecycle()
    val statuses by SmsRepository.sendStatus.collectAsStateWithLifecycle()
    val lastSeen by SmsRepository.lastSeen.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    // État de l'écran, conservé lors d'une rotation (identifiants plutôt qu'objets).
    var editMode by rememberSaveable { mutableStateOf(false) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmSendId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmClearReplies by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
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

    // ---- Déplacement des boutons (glisser-déposer en mode édition) ----
    // Copie locale modifiée immédiatement pendant le glisser, enregistrée au lâcher.
    var ordered by remember(buttons) { mutableStateOf(buttons) }
    val gridState = rememberLazyGridState()
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        val fromIndex = ordered.indexOfFirst { it.id == from.key }
        val toIndex = ordered.indexOfFirst { it.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) {
            ordered = ordered.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    val onDragStarted: (Offset) -> Unit = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    val onDragStopped: () -> Unit = { SmsRepository.reorderButtons(ordered.map { it.id }) }

    // ---- Réponses ----
    val newCount = replies.count { it.timestamp > lastSeen }
    // Bouton correspondant à chaque numéro, calculé une fois par changement de données.
    val buttonForPhone = remember(buttons, replies) {
        replies.map { it.phone }.distinct()
            .associateWith { phone -> buttons.firstOrNull { samePhone(it.phone, phone) } }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("SmsCom", fontWeight = FontWeight.SemiBold) },
                scrollBehavior = scrollBehavior,
                actions = {
                    if (editMode) {
                        FilledTonalButton(
                            onClick = { editMode = false },
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Terminé")
                        }
                    } else {
                        IconButton(onClick = { if (buttons.isEmpty()) openEditor(null) else editMode = true }) {
                            Icon(Icons.Rounded.Edit, "Modifier ou ajouter des boutons")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, "Plus d'options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Enregistrer la configuration") },
                                    leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                    enabled = buttons.isNotEmpty(),
                                    onClick = {
                                        menuOpen = false
                                        exportLauncher.launch(ConfigFile.suggestedName())
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Charger une configuration") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                                    onClick = {
                                        menuOpen = false
                                        importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            AnimatedVisibility(editMode, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                ExtendedFloatingActionButton(
                    onClick = { openEditor(null) },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("Ajouter un bouton") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!permissionsOk) {
                fullWidthItem { PermissionBanner(onGrant = ::requestPermissions) }
            }

            fullWidthItem { SectionHeader(icon = Icons.Rounded.Sms, title = "Mes boutons", count = buttons.size) }

            if (editMode) {
                fullWidthItem {
                    Text(
                        "Touchez un bouton pour le modifier ou le supprimer. Faites-le glisser pour le déplacer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (buttons.isEmpty()) {
                fullWidthItem {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        title = "Aucun bouton",
                        text = "Créez un bouton avec un nom, un numéro et un message, puis envoyez-le d'un simple appui. " +
                            "Le crayon en haut de l'écran permet ensuite d'ajouter, modifier ou déplacer vos boutons.",
                        action = "Créer un bouton",
                        onAction = { openEditor(null) },
                    )
                }
            } else {
                items(ordered, key = { it.id }) { b ->
                    ReorderableItem(reorderState, key = b.id, enabled = editMode) { isDragging ->
                        ButtonCard(
                            button = b,
                            status = statuses[b.id],
                            editMode = editMode,
                            dragging = isDragging,
                            // Appui long n'importe où sur la carte, ou glisser depuis la poignée.
                            modifier = Modifier.longPressDraggableHandle(
                                enabled = editMode,
                                onDragStarted = onDragStarted,
                                onDragStopped = onDragStopped,
                            ),
                            handleModifier = Modifier.draggableHandle(
                                enabled = editMode,
                                onDragStarted = onDragStarted,
                                onDragStopped = onDragStopped,
                            ),
                            onClick = {
                                when {
                                    editMode -> openEditor(b)
                                    // Évite un double envoi par appuis répétés.
                                    statuses[b.id]?.state == SendState.SENDING -> Unit
                                    !context.granted(Manifest.permission.SEND_SMS) -> requestPermissions()
                                    else -> confirmSendId = b.id
                                }
                            },
                        )
                    }
                }
            }

            fullWidthItem {
                Spacer(Modifier.height(8.dp))
                SectionHeader(
                    icon = Icons.Rounded.Forum,
                    title = "Réponses",
                    count = replies.size,
                    badge = newCount,
                    action = if (replies.isNotEmpty()) ({
                        IconButton(onClick = { confirmClearReplies = true }) {
                            Icon(Icons.Rounded.DeleteSweep, "Effacer les réponses")
                        }
                    }) else null,
                )
            }

            if (replies.isEmpty()) {
                fullWidthItem {
                    EmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "Aucune réponse",
                        text = "Les SMS reçus des numéros enregistrés dans vos boutons s'afficheront ici.",
                    )
                }
            } else {
                items(replies, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { r ->
                    ReplyCard(
                        reply = r,
                        button = buttonForPhone[r.phone],
                        isNew = r.timestamp > lastSeen,
                        onDelete = { SmsRepository.deleteReply(r.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    // ---- Dialogues ----

    buttons.firstOrNull { it.id == confirmSendId }?.let { b ->
        ConfirmSendDialog(
            button = b,
            onDismiss = { confirmSendId = null },
            onConfirm = {
                confirmSendId = null
                SmsSender.send(context, b)
            },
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
            onDelete = { id ->
                SmsRepository.deleteButton(id); showEditor = false
                toast("Bouton supprimé")
            },
        )
    }
}

/** Élément occupant toute la largeur de la grille (titres, réponses…). */
private fun LazyGridScope.fullWidthItem(content: @Composable LazyGridItemScope.() -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }, content = content)

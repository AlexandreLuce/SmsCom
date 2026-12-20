package com.smscom.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smscom.app.data.SendState
import com.smscom.app.data.SendStatus
import com.smscom.app.data.SmsButton
import com.smscom.app.data.ConfigFile
import com.smscom.app.data.Reply
import com.smscom.app.data.SmsRepository
import com.smscom.app.data.samePhone
import com.smscom.app.sms.SmsSender
import com.smscom.app.ui.theme.buttonColor
import kotlinx.coroutines.Dispatchers
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Autorisations demandées : envoi et réception des SMS, et notifications (Android 13+). */
private val APP_PERMISSIONS = buildList {
    add(Manifest.permission.SEND_SMS)
    add(Manifest.permission.RECEIVE_SMS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
}.toTypedArray()

private fun Context.granted(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val buttons by SmsRepository.buttons.collectAsStateWithLifecycle()
    val replies by SmsRepository.replies.collectAsStateWithLifecycle()
    val statuses by SmsRepository.sendStatus.collectAsStateWithLifecycle()
    val lastSeen by SmsRepository.lastSeen.collectAsStateWithLifecycle()

    val newCount = replies.count { it.timestamp > lastSeen }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<SmsButton?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var confirmSend by remember { mutableStateOf<SmsButton?>(null) }
    // Mode édition : un appui sur un bouton ouvre sa modification au lieu de l'envoyer.
    var editMode by remember { mutableStateOf(false) }
    LaunchedEffect(buttons.isEmpty()) { if (buttons.isEmpty()) editMode = false }

    // Le bandeau d'alerte ne concerne que les autorisations SMS (indispensables).
    fun smsPermissionsOk() = context.granted(Manifest.permission.SEND_SMS) &&
        context.granted(Manifest.permission.RECEIVE_SMS)
    var permissionsOk by remember { mutableStateOf(smsPermissionsOk()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionsOk = smsPermissionsOk() }
    fun requestPermissions() = permissionLauncher.launch(APP_PERMISSIONS)

    LaunchedEffect(Unit) {
        if (APP_PERMISSIONS.any { !context.granted(it) }) requestPermissions()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionsOk = smsPermissionsOk() }

    // ---- Enregistrement / chargement de la configuration ----
    var menuOpen by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<List<SmsButton>?>(null) }
    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }
    fun plural(n: Int) = if (n > 1) "$n boutons" else "$n bouton"

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val list = buttons
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { ConfigFile.write(context, uri, list) }.isSuccess }
            snackbar.showSnackbar(if (ok) "Configuration enregistrée (${plural(list.size)})" else "Échec de l'enregistrement")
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
                    snackbar.showSnackbar("Configuration chargée (${plural(loaded.size)})")
                }
                else -> pendingImport = loaded
            }
        }
    }

    // ---- Déplacement des boutons (glisser-déposer en mode édition) ----
    val haptics = LocalHapticFeedback.current
    // Copie locale mise à jour immédiatement pendant le glisser, enregistrée au lâcher.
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
                        IconButton(onClick = { if (buttons.isEmpty()) { editing = null; showEditor = true } else editMode = true }) {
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
                    onClick = { editing = null; showEditor = true },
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
                fullWidthItem {
                    PermissionBanner(onGrant = ::requestPermissions)
                }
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
                        text = "Créez un bouton avec un nom, un numéro et un message, puis envoyez-le d'un simple appui. Le crayon en haut de l'écran permet ensuite d'ajouter ou de modifier vos boutons.",
                        action = "Créer un bouton",
                        onAction = { editing = null; showEditor = true },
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
                                onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragStopped = { SmsRepository.reorderButtons(ordered.map { it.id }) },
                            ),
                            handleModifier = Modifier.draggableHandle(
                                enabled = editMode,
                                onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragStopped = { SmsRepository.reorderButtons(ordered.map { it.id }) },
                            ),
                            onClick = {
                                when {
                                    editMode -> { editing = b; showEditor = true }
                                    !context.granted(Manifest.permission.SEND_SMS) -> requestPermissions()
                                    else -> confirmSend = b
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
                        IconButton(onClick = { SmsRepository.clearReplies() }) {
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
                        entry = r,
                        button = buttons.firstOrNull { samePhone(it.phone, r.phone) },
                        isNew = r.timestamp > lastSeen,
                        onDelete = { SmsRepository.deleteReply(r.id) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    confirmSend?.let { b ->
        ConfirmSendDialog(
            button = b,
            onDismiss = { confirmSend = null },
            onConfirm = {
                confirmSend = null
                SmsSender.send(context, b)
            },
        )
    }

    pendingImport?.let { loaded ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            icon = { Icon(Icons.Rounded.FolderOpen, null) },
            title = { Text("Charger ${plural(loaded.size)} ?") },
            text = {
                Text(
                    "Remplacer : vos boutons actuels (${buttons.size}) sont supprimés et remplacés.\n" +
                        "Ajouter : les boutons du fichier s'ajoutent aux vôtres."
                )
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        SmsRepository.mergeButtons(loaded); pendingImport = null
                        toast("${plural(loaded.size)} ajouté${if (loaded.size > 1) "s" else ""}")
                    }) { Text("Ajouter") }
                    Button(onClick = {
                        SmsRepository.replaceButtons(loaded); pendingImport = null
                        toast("Configuration chargée (${plural(loaded.size)})")
                    }) { Text("Remplacer") }
                }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Annuler") } },
        )
    }

    if (showEditor) {
        EditButtonSheet(
            initial = editing,
            onDismiss = { showEditor = false },
            onSave = { SmsRepository.upsertButton(it); showEditor = false },
            onDelete = { id ->
                SmsRepository.deleteButton(id); showEditor = false
                scope.launch { snackbar.showSnackbar("Bouton supprimé") }
            },
        )
    }
}

/** Élément occupant toute la largeur de la grille (titres, réponses…). */
private fun LazyGridScope.fullWidthItem(content: @Composable LazyGridItemScope.() -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }, content = content)

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    count: Int,
    badge: Int = 0,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (count > 0) {
            Spacer(Modifier.width(6.dp))
            Text("$count", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (badge > 0) {
            Spacer(Modifier.width(8.dp))
            Badge { Text(if (badge == 1) "1 nouvelle" else "$badge nouvelles") }
        }
        Spacer(Modifier.weight(1f))
        action?.invoke()
    }
}

/** Bouton d'envoi épuré : uniquement le nom et la commande d'envoi. */
@Composable
private fun ButtonCard(
    button: SmsButton,
    status: SendStatus?,
    editMode: Boolean,
    dragging: Boolean = false,
    modifier: Modifier = Modifier,
    handleModifier: Modifier = Modifier,
    onClick: () -> Unit,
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
                    modifier = handleModifier.size(width = 32.dp, height = 56.dp),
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
            Spacer(Modifier.width(8.dp))
            SendIndicator(status, editMode, color)
        }
    }
}

/** Pastille ronde : envoi, progression, succès (quelques secondes), échec ou modification. */
@Composable
private fun SendIndicator(status: SendStatus?, editMode: Boolean, color: Color) {
    var showSent by remember { mutableStateOf(false) }
    LaunchedEffect(status) {
        showSent = status?.state == SendState.SENT &&
            System.currentTimeMillis() - status.timestamp < 3_000
        if (showSent) { delay(3_000); showSent = false }
    }
    val failed = status?.state == SendState.FAILED
    val background = when {
        editMode -> MaterialTheme.colorScheme.surface
        failed -> MaterialTheme.colorScheme.error
        showSent -> Color(0xFF10B981)
        else -> color
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp).clip(CircleShape).background(background),
    ) {
        when {
            editMode -> Icon(Icons.Rounded.Edit, "Modifier", tint = color, modifier = Modifier.size(22.dp))
            status?.state == SendState.SENDING ->
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color.White)
            failed -> Icon(Icons.Rounded.ErrorOutline, "Échec de l'envoi", tint = Color.White)
            showSent -> Icon(Icons.Rounded.Check, "Envoyé", tint = Color.White)
            else -> Icon(Icons.AutoMirrored.Rounded.Send, "Envoyer", tint = Color.White,
                modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ReplyCard(
    entry: Reply,
    button: SmsButton?,
    isNew: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = buttonColor(button?.colorIndex ?: 7)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(36.dp).clip(CircleShape).background(color),
            ) {
                Text(
                    (button?.name ?: "#").trim().take(1).uppercase(),
                    color = Color.White, fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        button?.name ?: entry.phone,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isNew) {
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                    }
                    Spacer(Modifier.weight(1f))
                    Text(formatTime(entry.timestamp), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp),
                    color = color.copy(alpha = 0.14f),
                ) {
                    Text(entry.body, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Close, "Supprimer", modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    text: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(56.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center)
            AnimatedVisibility(action != null) {
                FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = 16.dp)) {
                    Text(action ?: "")
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(onGrant: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(12.dp))
            Text(
                "L'accès aux SMS est nécessaire pour envoyer les messages et afficher les réponses.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onGrant) { Text("Autoriser") }
        }
    }
}

@Composable
private fun ConfirmSendDialog(button: SmsButton, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.AutoMirrored.Rounded.Send, null) },
        title = { Text("Envoyer « ${button.name} » ?") },
        text = {
            Column {
                Text("À ${button.phone}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = buttonColor(button.colorIndex).copy(alpha = 0.14f),
                ) {
                    Text(button.message, modifier = Modifier.padding(12.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Envoyer")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

fun formatTime(ts: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "dd/MM HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ts))
}

package com.smscom.app.ui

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
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smscom.app.data.Reply
import com.smscom.app.data.SendStatus
import com.smscom.app.data.SmsButton
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState

/** Données affichées par l'écran principal. */
data class HomeUiState(
    val buttons: List<SmsButton> = emptyList(),
    val replies: List<Reply> = emptyList(),
    /** Bouton rattaché à chaque réponse (identifiant de réponse → bouton). */
    val replyButtons: Map<String, SmsButton?> = emptyMap(),
    val statuses: Map<String, SendStatus> = emptyMap(),
    val lastSeen: Long = 0L,
    val editMode: Boolean = false,
    val permissionsOk: Boolean = true,
    val confirmBeforeSend: Boolean = true,
)

/** Actions déclenchées depuis l'écran principal. */
class HomeActions(
    val onEditModeChange: (Boolean) -> Unit = {},
    val onAddButton: () -> Unit = {},
    val onEditButton: (SmsButton) -> Unit = {},
    val onSendButton: (SmsButton) -> Unit = {},
    val onReorder: (List<String>) -> Unit = {},
    val onDeleteReply: (String) -> Unit = {},
    val onClearReplies: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onConfirmBeforeSendChange: (Boolean) -> Unit = {},
    val onGrantPermissions: () -> Unit = {},
)

/** Écran principal, sans état propre aux données : affichage uniquement. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    state: HomeUiState,
    actions: HomeActions,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val haptics = LocalHapticFeedback.current
    val buttons = state.buttons
    val editMode = state.editMode
    var menuOpen by remember { mutableStateOf(false) }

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
    val onDragStopped: () -> Unit = { actions.onReorder(ordered.map { it.id }) }

    val newCount = state.replies.count { it.timestamp > state.lastSeen }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(if (editMode) "Mes boutons" else "SmsCom", fontWeight = FontWeight.SemiBold) },
                scrollBehavior = scrollBehavior,
                actions = {
                    if (editMode) {
                        FilledTonalButton(
                            onClick = { actions.onEditModeChange(false) },
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Terminé")
                        }
                    } else {
                        IconButton(onClick = {
                            if (buttons.isEmpty()) actions.onAddButton() else actions.onEditModeChange(true)
                        }) {
                            Icon(Icons.Rounded.Edit, "Modifier, ajouter ou déplacer des boutons")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Rounded.MoreVert, "Plus d'options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Confirmer avant l'envoi") },
                                    leadingIcon = { Icon(Icons.Rounded.TaskAlt, null) },
                                    trailingIcon = {
                                        Checkbox(
                                            checked = state.confirmBeforeSend,
                                            onCheckedChange = null,
                                        )
                                    },
                                    onClick = { actions.onConfirmBeforeSendChange(!state.confirmBeforeSend) },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Enregistrer la configuration") },
                                    leadingIcon = { Icon(Icons.Rounded.Save, null) },
                                    enabled = buttons.isNotEmpty(),
                                    onClick = { menuOpen = false; actions.onExport() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Charger une configuration") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                                    onClick = { menuOpen = false; actions.onImport() },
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
                    onClick = actions.onAddButton,
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("Ajouter un bouton") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyVerticalGrid(
            // Deux colonnes sur téléphone, davantage en paysage ou sur tablette.
            columns = GridCells.Adaptive(minSize = 150.dp),
            state = gridState,
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + if (editMode) 96.dp else 24.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!state.permissionsOk) {
                fullWidthItem { PermissionBanner(onGrant = actions.onGrantPermissions) }
            }

            if (editMode) {
                fullWidthItem {
                    HintBanner(
                        "Touchez un bouton pour le modifier. Maintenez-le ou utilisez la poignée ⠿ pour le déplacer."
                    )
                }
            } else {
                fullWidthItem { SectionHeader(icon = Icons.Rounded.Sms, title = "Mes boutons", count = buttons.size) }
            }

            if (buttons.isEmpty()) {
                fullWidthItem {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        title = "Aucun bouton",
                        text = "Créez un bouton avec un nom, un numéro et un message, puis envoyez-le d'un simple appui.",
                        action = "Créer un bouton",
                        onAction = actions.onAddButton,
                    )
                }
            } else {
                items(ordered, key = { it.id }) { b ->
                    ReorderableItem(reorderState, key = b.id, enabled = editMode) { isDragging ->
                        ButtonCard(
                            button = b,
                            status = state.statuses[b.id],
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
                            onClick = { if (editMode) actions.onEditButton(b) else actions.onSendButton(b) },
                        )
                    }
                }
            }

            // Les réponses sont masquées en mode édition pour se concentrer sur les boutons.
            if (!editMode) {
                fullWidthItem {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(
                        icon = Icons.Rounded.Forum,
                        title = "Réponses",
                        count = state.replies.size,
                        badge = newCount,
                        action = if (state.replies.isNotEmpty()) ({
                            IconButton(onClick = actions.onClearReplies) {
                                Icon(Icons.Rounded.DeleteSweep, "Effacer les réponses")
                            }
                        }) else null,
                    )
                }

                if (state.replies.isEmpty()) {
                    fullWidthItem {
                        EmptyState(
                            icon = Icons.Rounded.Inbox,
                            title = "Aucune réponse",
                            text = "Les SMS reçus des numéros enregistrés dans vos boutons s'afficheront ici.",
                        )
                    }
                } else {
                    items(state.replies, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { r ->
                        ReplyCard(
                            reply = r,
                            button = state.replyButtons[r.id],
                            isNew = r.timestamp > state.lastSeen,
                            onDelete = { actions.onDeleteReply(r.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

/** Élément occupant toute la largeur de la grille (titres, réponses…). */
private fun LazyGridScope.fullWidthItem(content: @Composable LazyGridItemScope.() -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }, content = content)

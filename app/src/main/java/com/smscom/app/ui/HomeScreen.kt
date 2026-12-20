package com.smscom.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.smscom.app.data.Reply
import com.smscom.app.data.SmsRepository
import com.smscom.app.data.samePhone
import com.smscom.app.sms.SmsSender
import com.smscom.app.ui.theme.buttonColor
import kotlinx.coroutines.launch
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
    // Dernière réponse de chaque bouton, calculée une seule fois par changement de données.
    val lastReplyByButton = remember(buttons, replies) {
        buttons.associate { b -> b.id to replies.firstOrNull { samePhone(it.phone, b.phone) } }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf<SmsButton?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var confirmSend by remember { mutableStateOf<SmsButton?>(null) }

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

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("SmsCom", fontWeight = FontWeight.SemiBold) },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showEditor = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Nouveau bouton") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!permissionsOk) {
                item {
                    PermissionBanner(onGrant = ::requestPermissions)
                }
            }

            item { SectionHeader(icon = Icons.Rounded.Sms, title = "Mes boutons", count = buttons.size) }

            if (buttons.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        title = "Aucun bouton",
                        text = "Créez un bouton avec un nom, un numéro et un message, puis envoyez-le d'un simple appui.",
                        action = "Créer un bouton",
                        onAction = { editing = null; showEditor = true },
                    )
                }
            } else {
                items(buttons.chunked(2), key = { row -> row.joinToString { it.id } }) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { b ->
                            ButtonCard(
                                button = b,
                                status = statuses[b.id],
                                lastReply = lastReplyByButton[b.id],
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onSend = {
                                    if (!b.enabled) {
                                        scope.launch { snackbar.showSnackbar("« ${b.name} » est désactivé") }
                                    } else if (!context.granted(Manifest.permission.SEND_SMS)) {
                                        requestPermissions()
                                    } else {
                                        confirmSend = b
                                    }
                                },
                                onEdit = { editing = b; showEditor = true },
                                onToggle = { SmsRepository.setEnabled(b.id, it) },
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            item {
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
                item {
                    EmptyState(
                        icon = Icons.Rounded.Inbox,
                        title = "Aucune réponse",
                        text = "Les SMS reçus des numéros enregistrés dans vos boutons s'afficheront ici.",
                    )
                }
            } else {
                items(replies, key = { it.id }) { r ->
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ButtonCard(
    button: SmsButton,
    status: SendStatus?,
    lastReply: Reply?,
    modifier: Modifier = Modifier,
    onSend: () -> Unit,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val color = buttonColor(button.colorIndex)
    val contentAlpha = if (button.enabled) 1f else 0.45f
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = onSend, onLongClick = onEdit),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (button.enabled) color.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(14.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .alpha(contentAlpha)
                        .clip(CircleShape)
                        .background(color),
                ) {
                    Text(
                        button.name.trim().take(1).uppercase().ifEmpty { "?" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Edit, "Modifier", modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.alpha(contentAlpha)) {
                Text(button.name, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(button.phone, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                Text(button.message, style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (lastReply != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, null, modifier = Modifier.size(14.dp), tint = color)
                    Spacer(Modifier.width(6.dp))
                    Text(lastReply.body, style = MaterialTheme.typography.labelSmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { StatusLabel(status, button.enabled, color) }
                Switch(checked = button.enabled, onCheckedChange = onToggle)
            }
        }
    }
}

@Composable
private fun StatusLabel(status: SendStatus?, enabled: Boolean, color: Color) {
    val (icon, text, tint) = when {
        !enabled -> Triple(null, "Désactivé", MaterialTheme.colorScheme.onSurfaceVariant)
        status?.state == SendState.SENDING -> Triple(null, "Envoi…", color)
        status?.state == SendState.SENT ->
            Triple(Icons.Rounded.CheckCircle, "Envoyé ${formatTime(status.timestamp)}", Color(0xFF10B981))
        status?.state == SendState.FAILED ->
            Triple(Icons.Rounded.ErrorOutline, "Échec", MaterialTheme.colorScheme.error)
        else -> Triple(Icons.AutoMirrored.Rounded.Send, "Envoyer", color)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (status?.state == SendState.SENDING && enabled) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = color)
        } else if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = tint,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

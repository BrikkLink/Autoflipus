package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.NotificationItem
import com.example.domain.model.UserProfile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCardContainer
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenContainer
import com.example.ui.theme.MarketCyan
import com.example.ui.theme.MarketCyanContainer
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    userEmail: String?,
    isCloudSynced: Boolean,
    isConnectingGoogle: Boolean,
    googleConnectError: String?,
    notifications: List<NotificationItem>,
    onSaveSettings: (String, String, Double) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onBuildBackupJson: () -> String,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit,
    isLiveWatchEnabled: Boolean = false,
    lastLiveSyncLabel: String = "En attente",
    onToggleLiveWatch: (Boolean) -> Unit = {},
    onTestPopupNotification: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(userProfile?.displayName ?: "") }
    var defaultMarket by remember { mutableStateOf(userProfile?.defaultMarket ?: "BE") }
    var targetMarginStr by remember { mutableStateOf((userProfile?.targetMarginPercent ?: 15.0).toInt().toString()) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            displayName = userProfile.displayName
            defaultMarket = userProfile.defaultMarket
            targetMarginStr = userProfile.targetMarginPercent.toInt().toString()
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            val json = onBuildBackupJson()
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Paramètres & Sécurité",
                subtitle = "Profil, préférences marché, sauvegardes et journal"
            )
        }

        // Account & Preferences
        item {
            TerminalCardContainer {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (isCloudSynced) Icons.Filled.CloudDone else Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (isCloudSynced) BullishGreen else SignalOrange
                        )
                        Column {
                            Text(
                                text = userProfile?.displayName?.ifBlank {
                                    if (isCloudSynced) "Compte Google" else "Accès Ouvert (Local)"
                                } ?: if (isCloudSynced) "Compte Google" else "Accès Ouvert (Local)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isCloudSynced) {
                                    userEmail ?: "Synchronisation cloud active"
                                } else {
                                    "Sans connexion obligatoire • Stockage appareil"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    StatusPill(
                        text = if (isCloudSynced) "Cloud Sync" else "Mode Ouvert",
                        textColor = if (isCloudSynced) BullishGreen else MarketCyan,
                        containerColor = if (isCloudSynced) BullishGreenContainer else MarketCyanContainer
                    )
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nom affiché / Société") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Marché principal par défaut", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BE" to "Belgique", "FR" to "France", "DE" to "Allemagne").forEach { (code, label) ->
                        FilterChip(
                            selected = defaultMarket == code,
                            onClick = { defaultMarket = code },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = targetMarginStr,
                    onValueChange = { targetMarginStr = it.filter(Char::isDigit) },
                    label = { Text("Objectif ROI / Marge minimum (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSaveSettings(
                            displayName,
                            defaultMarket,
                            targetMarginStr.toDoubleOrNull() ?: 15.0
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = TerminalObsidian),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enregistrer les préférences")
                }
            }
        }

        // Live Watch, Pop-ups & Usage Limits
        item {
            TerminalCardContainer(borderColor = SignalOrange.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = SignalOrange)
                        Column {
                            Text("Veille Live, Pop-ups & Limites", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = if (isLiveWatchEnabled) "Veille active • $lastLiveSyncLabel" else "Veille en pause • $lastLiveSyncLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isLiveWatchEnabled) BullishGreen else TextSecondary
                            )
                        }
                    }
                    Switch(
                        checked = isLiveWatchEnabled,
                        onCheckedChange = onToggleLiveWatch,
                        modifier = Modifier.testTag("settings_live_watch_switch")
                    )
                }

                Text(
                    text = "• Minute par minute : dans l'app ouverte, la veille scanne toutes les 60 s et déclenche une pop-up dès qu'une nouvelle offre apparaît.\n" +
                        "• Arrière-plan Android : le système limite WorkManager à un minimum de 15 min lorsque l'app est fermée (économie batterie).\n" +
                        "• Facebook & WhatsApp : les groupes publics indexés ressortent en direct ; les groupes privés Facebook/WhatsApp doivent être copiés-collés dans Analyse (Meta bloque l'accès auto).\n" +
                        "• Numéros de téléphone : extraits automatiquement s'ils sont visibles dans l'annonce ; s'ils sont masqués par le site, touchez « Voir » puis Appeler / WhatsApp.\n" +
                        "• Limites d'utilisation : flux directs des 17 portails illimités (hors ralentissement IP temporaire) ; recherche IA soumise au quota Gemini du projet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedButton(
                    onClick = onTestPopupNotification,
                    border = BorderStroke(1.dp, SignalOrange.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_test_popup_button")
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = SignalOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tester la notification pop-up", color = SignalOrange)
                }
            }
        }

        // Backup, Optional Cloud Sync & Security Architecture Info
        item {
            TerminalCardContainer {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = BullishGreen)
                    Text("Sauvegarde & Synchronisation", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Text(
                    text = if (isCloudSynced) {
                        "• Base persistante isolée par utilisateur (Firestore + règles zéro-trust).\n" +
                            "• Veille web & Analyseur IA via Firebase AI Logic + App Check.\n" +
                            "• Vous pouvez repasser en mode ouvert local à tout moment."
                    } else {
                        "• Accès ouvert actif : aucune connexion requise au lancement, vos véhicules et analyses sont sauvegardés localement sur l'appareil.\n" +
                            "• Veille web & Analyseur IA actifs sans compte via Firebase AI Logic + App Check.\n" +
                            "• Optionnel : connectez Google plus tard pour synchroniser sur le cloud."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (!googleConnectError.isNullOrBlank()) {
                    Surface(
                        color = AlertRedContainer,
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = googleConnectError,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { backupLauncher.launch("autoflip_pro_backup.json") },
                    border = BorderStroke(1.dp, MarketCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = MarketCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Exporter une sauvegarde JSON", color = MarketCyan)
                }

                if (isCloudSynced) {
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AlertRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Déconnecter (revenir en mode ouvert local)", color = AlertRed)
                    }
                } else {
                    Button(
                        onClick = onConnectGoogle,
                        enabled = !isConnectingGoogle,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = TerminalObsidian),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("optional_google_sign_in_button")
                    ) {
                        if (isConnectingGoogle) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = TerminalObsidian,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Connexion Google...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Connecter Google (Sync Cloud optionnel)")
                        }
                    }
                }
            }
        }

        // Operational Notifications & Audit Log
        item {
            SectionHeader(
                title = "Journal & Notifications (${notifications.size})",
                subtitle = "Historique des opérations importantes et rappels"
            )
        }

        if (notifications.isEmpty()) {
            item {
                TerminalCardContainer {
                    Text("Aucune notification enregistrée.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                TerminalCardContainer(
                    borderColor = if (!notif.readFlag) SignalOrange.copy(alpha = 0.5f) else TerminalBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (!notif.readFlag) SignalOrange else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        if (!notif.readFlag) {
                            TextButton(onClick = { onMarkNotificationRead(notif.id) }) {
                                Text("Lu", color = SignalOrange)
                            }
                        }
                    }
                    Text(notif.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }
    }
}

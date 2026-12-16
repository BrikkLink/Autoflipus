package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.BilingualNegotiationDraft
import com.example.domain.engine.ProfitabilityEngine
import com.example.domain.model.CrmStatus
import com.example.domain.model.DocumentItem
import com.example.domain.model.DocumentType
import com.example.domain.model.Expense
import com.example.domain.model.Note
import com.example.domain.model.NoteType
import com.example.domain.model.Transaction
import com.example.domain.model.TransactionType
import com.example.domain.model.Vehicle
import com.example.ui.components.CrmStatusBadge
import com.example.ui.components.EmptyTerminalState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalCardContainer
import com.example.ui.components.VehicleSelectorBar
import com.example.ui.components.buildWhatsAppUri
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.BullishGreen
import com.example.ui.theme.BullishGreenContainer
import com.example.ui.theme.MarketCyan
import com.example.ui.theme.SignalOrange
import com.example.ui.theme.SignalOrangeContainer
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalMonoNumberStyle
import com.example.ui.theme.TerminalObsidian
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiTaskState

@Composable
fun CrmPipelineScreen(
    vehicles: List<Vehicle>,
    selectedVehicleId: String?,
    expenses: List<Expense>,
    transactions: List<Transaction>,
    documents: List<DocumentItem>,
    notes: List<Note>,
    negotiationDraftState: AiTaskState<BilingualNegotiationDraft>,
    onSelectVehicle: (String) -> Unit,
    onUpdateCrmStatus: (Vehicle, CrmStatus) -> Unit,
    onUpdateCrmFinancials: (String, Double?, Double?, Double?, String, String, String, String, String) -> Unit,
    onAddExpense: (String, String, String, Double, String) -> Unit,
    onAddTransaction: (String, TransactionType, Double, String, String) -> Unit,
    onAddDocument: (String, DocumentType, String, String, String) -> Unit,
    onAddNote: (String, NoteType, String) -> Unit,
    onGenerateNegotiation: (Vehicle, Double, String) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onGoToAnalyzer: () -> Unit,
    isDiscreetClientMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf<CrmStatus?>(null) }
    val filteredVehicles = if (statusFilter == null) vehicles else vehicles.filter { it.statusEnum == statusFilter }
    val selectedVehicle = filteredVehicles.firstOrNull { it.id == selectedVehicleId }
        ?: vehicles.firstOrNull { it.id == selectedVehicleId }
        ?: filteredVehicles.firstOrNull()
        ?: vehicles.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "CRM Achat-Revente",
                subtitle = "Pipeline complet du 1er contact à la marge réalisée"
            )
        }

        // Status filter strip across all 8 statuses
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Tous (${vehicles.size})") }
                )
                CrmStatus.entries.forEach { st ->
                    val count = vehicles.count { it.statusEnum == st }
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text("${st.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SignalOrangeContainer,
                            selectedLabelColor = SignalOrange
                        )
                    )
                }
            }
        }

        if (vehicles.isEmpty() || selectedVehicle == null) {
            item {
                EmptyTerminalState(
                    icon = Icons.Filled.DirectionsCar,
                    title = "Pipeline CRM vide",
                    subtitle = "Ajoutez un véhicule dans l'Analyseur pour suivre la négociation, les dépenses, les documents et la vente.",
                    actionLabel = "Analyser une annonce",
                    onAction = onGoToAnalyzer
                )
            }
            return@LazyColumn
        }

        item {
            VehicleSelectorBar(
                vehicles = filteredVehicles.ifEmpty { vehicles },
                selectedVehicleId = selectedVehicle.id,
                onSelect = onSelectVehicle
            )
        }

        val vExpenses = expenses.filter { it.vehicleId == selectedVehicle.id }
        val vTransactions = transactions.filter { it.vehicleId == selectedVehicle.id }
        val vDocs = documents.filter { it.vehicleId == selectedVehicle.id }
        val vNotes = notes.filter { it.vehicleId == selectedVehicle.id }
        val profitReport = ProfitabilityEngine.calculate(selectedVehicle, vExpenses)
        val realizedMargin = selectedVehicle.salePrice?.let { sale ->
            sale - profitReport.totalCost - profitReport.sellingFees
        }

        // Dossier Header + 8 Status Switcher
        item {
            TerminalCardContainer(borderColor = SignalOrange.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedVehicle.displayTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(
                            "${selectedVehicle.year} • ${ProfitabilityEngine.formatEuroInt(selectedVehicle.mileageKm.toDouble())} km • ${selectedVehicle.originCountry} • ${selectedVehicle.location.ifBlank { "Localisation à préciser" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { onDeleteVehicle(selectedVehicle.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Supprimer véhicule", tint = AlertRed)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CrmStatusBadge(status = selectedVehicle.statusEnum)
                    if (isDiscreetClientMode) {
                        StatusPill(
                            text = "Vue Client • Clé en main",
                            textColor = MarketCyan,
                            containerColor = com.example.ui.theme.MarketCyanContainer
                        )
                    } else if (realizedMargin != null) {
                        StatusPill(
                            text = "Marge réalisée : ${if (realizedMargin >= 0) "+" else ""}${ProfitabilityEngine.formatEuroInt(realizedMargin)} €",
                            textColor = if (realizedMargin >= 0) BullishGreen else AlertRed,
                            containerColor = if (realizedMargin >= 0) BullishGreenContainer else AlertRedContainer
                        )
                    } else {
                        StatusPill(
                            text = "Marge réaliste est. : +${ProfitabilityEngine.formatEuroInt(profitReport.realistic.netMargin)} €",
                            textColor = BullishGreen,
                            containerColor = BullishGreenContainer
                        )
                    }
                }

                if (!isDiscreetClientMode && (selectedVehicle.sellerPhone.isNotBlank() || selectedVehicle.sellerName.isNotBlank() || selectedVehicle.listingUrl.startsWith("http"))) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val contactLine = listOfNotNull(
                            selectedVehicle.sellerName.takeIf { it.isNotBlank() },
                            selectedVehicle.sellerPhone.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        if (contactLine.isNotBlank()) {
                            Text(
                                text = "Vendeur : $contactLine",
                                style = MaterialTheme.typography.bodySmall,
                                color = MarketCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedVehicle.sellerPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${selectedVehicle.sellerPhone}"))
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.dp, BullishGreen.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("crm_call_seller_button")
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp), tint = BullishGreen)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Appeler", color = BullishGreen, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    buildWhatsAppUri(selectedVehicle.sellerPhone, selectedVehicle.originCountry)
                                                )
                                            )
                                        }
                                    },
                                    border = BorderStroke(1.dp, MarketCyan.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("crm_whatsapp_seller_button")
                                ) {
                                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp), tint = MarketCyan)
                                    Spacer(Modifier.width(4.dp))
                                    Text("WhatsApp", color = MarketCyan, maxLines = 1)
                                }
                            }
                            if (selectedVehicle.listingUrl.startsWith("http")) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedVehicle.listingUrl)))
                                        }
                                    },
                                    border = BorderStroke(1.dp, TerminalBorder),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("crm_open_listing_button")
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalOrange)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Annonce", color = TextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Text("Changer le statut CRM :", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrmStatus.entries.forEach { st ->
                        val active = selectedVehicle.statusEnum == st
                        FilterChip(
                            selected = active,
                            onClick = { onUpdateCrmStatus(selectedVehicle, st) },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SignalOrange,
                                selectedLabelColor = TerminalObsidian,
                                containerColor = TerminalElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("crm_status_${st.name}")
                        )
                    }
                }
            }
        }

        if (!isDiscreetClientMode) {
            // Financials, VIN, Euro, Reminder Card
            item {
                CrmFinancialsCard(
                    vehicle = selectedVehicle,
                    onSave = onUpdateCrmFinancials
                )
            }

            // Bilingual FR / NL Negotiation Message Generator
            item {
                NegotiationGeneratorCard(
                    vehicle = selectedVehicle,
                    draftState = negotiationDraftState,
                    onGenerate = onGenerateNegotiation,
                    onSaveMessageToLog = { noteType, text ->
                        onAddNote(selectedVehicle.id, noteType, text)
                    },
                    onCopyText = { text ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("AutoFlip Message", text))
                    }
                )
            }

            // Expenses & Transactions
            item {
                ExpensesAndTransactionsCard(
                    vehicle = selectedVehicle,
                    expenses = vExpenses,
                    transactions = vTransactions,
                    onAddExpense = onAddExpense,
                    onAddTransaction = onAddTransaction
                )
            }
        } else {
            item {
                TerminalCardContainer(borderColor = MarketCyan.copy(alpha = 0.45f)) {
                    Text("Informations client du dossier", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    val displayRetail = selectedVehicle.salePrice ?: profitReport.realistic.resalePrice
                    if (displayRetail > 0.0) {
                        Text(
                            text = "Prix clé en main : ${ProfitabilityEngine.formatEuroInt(displayRetail)} €",
                            style = MaterialTheme.typography.titleMedium.merge(TerminalMonoNumberStyle),
                            color = BullishGreen
                        )
                    }
                    Text(
                        text = "VIN : ${selectedVehicle.vin.ifBlank { "En cours de vérification" }} • Norme : ${selectedVehicle.euroStandard}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Photos & Documents (Photo Picker + SAF)
        item {
            DocumentsCard(
                vehicle = selectedVehicle,
                documents = vDocs,
                onAddDocument = onAddDocument
            )
        }

        // Notes & Exchanges Log
        item {
            NotesAndExchangesCard(
                vehicle = selectedVehicle,
                notes = vNotes,
                onAddNote = onAddNote
            )
        }
    }
}

@Composable
private fun CrmFinancialsCard(
    vehicle: Vehicle,
    onSave: (String, Double?, Double?, Double?, String, String, String, String, String) -> Unit
) {
    var offeredStr by remember(vehicle.id) { mutableStateOf(vehicle.offeredPrice?.toInt()?.toString() ?: "") }
    var finalPurchaseStr by remember(vehicle.id) { mutableStateOf(vehicle.finalPurchasePrice?.toInt()?.toString() ?: "") }
    var salePriceStr by remember(vehicle.id) { mutableStateOf(vehicle.salePrice?.toInt()?.toString() ?: "") }
    var reminder by remember(vehicle.id) { mutableStateOf(vehicle.reminderText) }
    var vin by remember(vehicle.id) { mutableStateOf(vehicle.vin) }
    var euro by remember(vehicle.id) { mutableStateOf(vehicle.euroStandard) }
    var sellerName by remember(vehicle.id) { mutableStateOf(vehicle.sellerName) }
    var sellerPhone by remember(vehicle.id) { mutableStateOf(vehicle.sellerPhone) }

    TerminalCardContainer {
        Text("Suivi financier, contact vendeur & rappel", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = offeredStr,
                onValueChange = { offeredStr = it.filter(Char::isDigit) },
                label = { Text("Prix proposé (€)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = finalPurchaseStr,
                onValueChange = { finalPurchaseStr = it.filter(Char::isDigit) },
                label = { Text("Achat final (€)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = salePriceStr,
                onValueChange = { salePriceStr = it.filter(Char::isDigit) },
                label = { Text("Vente (€)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = sellerName,
                onValueChange = { sellerName = it },
                label = { Text("Nom vendeur / Garage") },
                singleLine = true,
                modifier = Modifier.weight(1.1f)
            )
            OutlinedTextField(
                value = sellerPhone,
                onValueChange = { sellerPhone = it },
                label = { Text("Téléphone (+32 / +33...)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.weight(1.1f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = vin,
                onValueChange = { vin = it.uppercase() },
                label = { Text("VIN") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = euro,
                onValueChange = { euro = it },
                label = { Text("Norme Euro") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = reminder,
            onValueChange = { reminder = it },
            label = { Text("Rappel CRM (ex: Relancer vendeur vendredi 10h)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onSave(
                    vehicle.id,
                    offeredStr.toDoubleOrNull(),
                    finalPurchaseStr.toDoubleOrNull(),
                    salePriceStr.toDoubleOrNull(),
                    reminder,
                    vin,
                    euro,
                    sellerPhone,
                    sellerName
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = TerminalObsidian),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Enregistrer la fiche CRM")
        }
    }
}

@Composable
private fun NegotiationGeneratorCard(
    vehicle: Vehicle,
    draftState: AiTaskState<BilingualNegotiationDraft>,
    onGenerate: (Vehicle, Double, String) -> Unit,
    onSaveMessageToLog: (NoteType, String) -> Unit,
    onCopyText: (String) -> Unit
) {
    var targetPriceStr by remember(vehicle.id) {
        mutableStateOf(
            (vehicle.offeredPrice ?: vehicle.negotiatedPrice.takeIf { it > 0 } ?: (vehicle.askingPrice * 0.9))
                .toInt()
                .toString()
        )
    }
    var contextNote by remember(vehicle.id) { mutableStateOf("") }

    TerminalCardContainer {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SignalOrange)
            Text("Messages de négociation FR & NL", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = targetPriceStr,
                onValueChange = { targetPriceStr = it.filter(Char::isDigit) },
                label = { Text("Offre cible (€)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = contextNote,
                onValueChange = { contextNote = it },
                label = { Text("Arguments (pneus, entretien...)") },
                singleLine = true,
                modifier = Modifier.weight(1.6f)
            )
        }

        Button(
            onClick = {
                onGenerate(vehicle, targetPriceStr.toDoubleOrNull() ?: vehicle.askingPrice, contextNote)
            },
            enabled = draftState !is AiTaskState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = TerminalObsidian),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("crm_generate_negotiation_button")
        ) {
            if (draftState is AiTaskState.Loading) {
                CircularProgressIndicator(Modifier.size(18.dp), color = TerminalObsidian, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Rédaction FR / NL en cours...")
            } else {
                Text("Générer messages FR & NL")
            }
        }

        when (draftState) {
            is AiTaskState.Error -> {
                Text(draftState.message, style = MaterialTheme.typography.bodySmall, color = AlertRed)
            }
            is AiTaskState.Success -> {
                val draft = draftState.data
                if (draft.negotiationStrategy.isNotBlank()) {
                    Text("Tactique : ${draft.negotiationStrategy}", style = MaterialTheme.typography.bodySmall, color = MarketCyan)
                }
                DraftMessageBox(
                    title = "Version Français (FR)",
                    message = draft.frenchMessage,
                    onCopy = { onCopyText(draft.frenchMessage) },
                    onSave = { onSaveMessageToLog(NoteType.NEGOTIATION_FR, draft.frenchMessage) }
                )
                DraftMessageBox(
                    title = "Version Nederlands (NL)",
                    message = draft.dutchMessage,
                    onCopy = { onCopyText(draft.dutchMessage) },
                    onSave = { onSaveMessageToLog(NoteType.NEGOTIATION_NL, draft.dutchMessage) }
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun DraftMessageBox(
    title: String,
    message: String,
    onCopy: () -> Unit,
    onSave: () -> Unit
) {
    Surface(
        color = TerminalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = SignalOrange)
            Text(message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCopy,
                    border = BorderStroke(1.dp, TerminalBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = TextPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Copier", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onSave,
                    border = BorderStroke(1.dp, BullishGreen.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Journaliser", style = MaterialTheme.typography.labelSmall, color = BullishGreen)
                }
            }
        }
    }
}

@Composable
private fun ExpensesAndTransactionsCard(
    vehicle: Vehicle,
    expenses: List<Expense>,
    transactions: List<Transaction>,
    onAddExpense: (String, String, String, Double, String) -> Unit,
    onAddTransaction: (String, TransactionType, Double, String, String) -> Unit
) {
    var expLabel by remember { mutableStateOf("") }
    var expAmount by remember { mutableStateOf("") }
    var expCategory by remember { mutableStateOf("RÉPARATIONS") }

    var txType by remember { mutableStateOf(TransactionType.PURCHASE) }
    var txAmount by remember { mutableStateOf("") }
    var txParty by remember { mutableStateOf("") }

    TerminalCardContainer {
        Text("Dépenses réelles (${expenses.size}) & Transactions (${transactions.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("TRANSPORT", "RÉPARATIONS", "IMMAT", "CT / CAR-PASS", "NETTOYAGE", "AUTRE").forEach { cat ->
                FilterChip(
                    selected = expCategory == cat,
                    onClick = { expCategory = cat },
                    label = { Text(cat) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = expLabel,
                onValueChange = { expLabel = it },
                label = { Text("Libellé dépense") },
                singleLine = true,
                modifier = Modifier.weight(1.5f)
            )
            OutlinedTextField(
                value = expAmount,
                onValueChange = { expAmount = it.filter(Char::isDigit) },
                label = { Text("€") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }
        OutlinedButton(
            onClick = {
                val amt = expAmount.toDoubleOrNull() ?: return@OutlinedButton
                onAddExpense(vehicle.id, expCategory, expLabel.ifBlank { expCategory }, amt, vehicle.originCountry)
                expLabel = ""
                expAmount = ""
            },
            enabled = (expAmount.toDoubleOrNull() ?: 0.0) > 0.0,
            border = BorderStroke(1.dp, SignalOrange.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalOrange)
            Spacer(Modifier.width(6.dp))
            Text("Ajouter une dépense", color = SignalOrange)
        }

        expenses.take(5).forEach { exp ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${exp.category} • ${exp.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("-${ProfitabilityEngine.formatEuroInt(exp.amount)} €", style = MaterialTheme.typography.labelMedium.merge(TerminalMonoNumberStyle), color = AlertRed)
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("Enregistrer une transaction (acompte, achat, vente)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TransactionType.entries.forEach { t ->
                FilterChip(
                    selected = txType == t,
                    onClick = { txType = t },
                    label = { Text(t.label) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = txParty,
                onValueChange = { txParty = it },
                label = { Text("Contrepartie") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = txAmount,
                onValueChange = { txAmount = it.filter(Char::isDigit) },
                label = { Text("Montant €") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedButton(
            onClick = {
                val amt = txAmount.toDoubleOrNull() ?: return@OutlinedButton
                onAddTransaction(vehicle.id, txType, amt, txParty, "")
                txAmount = ""
                txParty = ""
            },
            enabled = (txAmount.toDoubleOrNull() ?: 0.0) > 0.0,
            border = BorderStroke(1.dp, BullishGreen.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Valider la transaction", color = BullishGreen)
        }
        transactions.take(5).forEach { tx ->
            val tEnum = TransactionType.fromRaw(tx.txType)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${tEnum.label} • ${tx.counterparty.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    "${ProfitabilityEngine.formatEuroInt(tx.amount)} €",
                    style = MaterialTheme.typography.labelMedium.merge(TerminalMonoNumberStyle),
                    color = if (tEnum == TransactionType.SALE) BullishGreen else TextPrimary
                )
            }
        }
    }
}

@Composable
private fun DocumentsCard(
    vehicle: Vehicle,
    documents: List<DocumentItem>,
    onAddDocument: (String, DocumentType, String, String, String) -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddDocument(vehicle.id, DocumentType.PHOTO, "Photo_${documents.size + 1}", uri.toString(), "image/*")
        }
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onAddDocument(vehicle.id, DocumentType.DOCUMENT, uri.lastPathSegment ?: "Document_CRM", uri.toString(), "application/pdf")
        }
    }

    TerminalCardContainer {
        Text("Photos & Documents (${documents.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = MarketCyan)
                Spacer(Modifier.width(6.dp))
                Text("Ajouter photo", color = TextPrimary)
            }
            OutlinedButton(
                onClick = { docPicker.launch(arrayOf("application/pdf", "image/*", "text/plain")) },
                border = BorderStroke(1.dp, TerminalBorder),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = SignalOrange)
                Spacer(Modifier.width(6.dp))
                Text("Ajouter doc", color = TextPrimary)
            }
        }
        documents.forEach { doc ->
            Text("• [${doc.docType}] ${doc.title}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NotesAndExchangesCard(
    vehicle: Vehicle,
    notes: List<Note>,
    onAddNote: (String, NoteType, String) -> Unit
) {
    var noteType by remember { mutableStateOf(NoteType.NOTE) }
    var content by remember { mutableStateOf("") }

    TerminalCardContainer {
        Text("Notes personnelles & Historique des échanges (${notes.size})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NoteType.entries.forEach { nt ->
                FilterChip(
                    selected = noteType == nt,
                    onClick = { noteType = nt },
                    label = { Text(nt.label) }
                )
            }
        }
        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("Ajouter une note ou un compte-rendu d'appel") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                onAddNote(vehicle.id, noteType, content)
                content = ""
            },
            enabled = content.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = SignalOrange, contentColor = TerminalObsidian),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enregistrer dans l'historique")
        }

        notes.take(8).forEach { note ->
            val nt = NoteType.fromRaw(note.noteType)
            Surface(
                color = TerminalElevated,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(nt.label, style = MaterialTheme.typography.labelSmall, color = SignalOrange)
                    Text(note.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }
            }
        }
    }
}

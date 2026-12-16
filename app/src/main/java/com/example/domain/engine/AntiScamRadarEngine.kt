package com.example.domain.engine

import com.example.domain.model.RiskLevel
import com.example.domain.model.RiskRecommendation
import com.example.domain.model.Vehicle
import com.example.domain.model.VehicleCheck

enum class ScamFlag(
    val key: String,
    val label: String,
    val penalty: Int,
    val motif: String
) {
    ABNORMALLY_LOW_PRICE(
        key = "abnormally_low_price",
        label = "Prix anormalement inférieur aux comparables",
        penalty = 20,
        motif = "Prix demandé nettement inférieur (>25 %) à la médiane des comparables."
    ),
    DEPOSIT_BEFORE_VISIT(
        key = "deposit_before_visit",
        label = "Demande d'acompte avant visite",
        penalty = 30,
        motif = "Le vendeur réclame un versement ou acompte avant toute inspection physique."
    ),
    OFF_PLATFORM_PAYMENT(
        key = "off_platform_payment",
        label = "Paiement hors circuit traçable",
        penalty = 25,
        motif = "Demande de paiement en espèces non justifié, crypto ou virement tiers non vérifié."
    ),
    REFUSES_PHYSICAL_VISIT(
        key = "refuses_visit",
        label = "Refus de visite physique",
        penalty = 30,
        motif = "Impossible d'examiner le véhicule sur place avant engagement."
    ),
    REFUSES_TEST_DRIVE(
        key = "refuses_test_drive",
        label = "Refus d'essai routier",
        penalty = 18,
        motif = "Le vendeur refuse un essai sur route (risque mécanique ou administratif)."
    ),
    VIN_MISSING_OR_INVALID(
        key = "vin_invalid",
        label = "VIN absent ou incohérent",
        penalty = 15,
        motif = "Numéro de châssis (VIN) non communiqué ou format non conforme (17 caractères)."
    ),
    DOCUMENTS_MISSING(
        key = "documents_missing",
        label = "Documents de bord manquants",
        penalty = 15,
        motif = "Certificat d'immatriculation, conformité COC ou factures absents."
    ),
    SELLER_IDENTITY_MISMATCH(
        key = "seller_identity_mismatch",
        label = "Identité vendeur incohérente avec les documents",
        penalty = 25,
        motif = "Le nom sur la carte grise / facture ne correspond pas au vendeur sans mandat clair."
    ),
    CAR_PASS_MISSING_OR_DOUBTFUL(
        key = "car_pass_missing",
        label = "Car-Pass absent ou douteux (BE)",
        penalty = 15,
        motif = "Absence de Car-Pass valide ou rupture suspecte dans le relevé kilométrique."
    ),
    GENERIC_OR_DUPLICATE_PHOTOS(
        key = "generic_photos",
        label = "Photos génériques ou dupliquées",
        penalty = 10,
        motif = "Visuels catalogue, filigranes tiers ou photos issues d'autres annonces."
    ),
    EXCESSIVE_PRESSURE(
        key = "excessive_pressure",
        label = "Pression excessive pour conclure vite",
        penalty = 12,
        motif = "Urgence artificielle invoquée pour court-circuiter les vérifications."
    ),
    DOUBTFUL_DELIVERY_CARRIER(
        key = "doubtful_delivery",
        label = "Transporteur ou livraison à distance douteuse",
        penalty = 25,
        motif = "Proposition d'envoi par transporteur tiers contre paiement préalable."
    ),
    INCONSISTENT_HISTORY(
        key = "inconsistent_history",
        label = "Historique du véhicule incohérent",
        penalty = 18,
        motif = "Kilométrage, entretiens, date de mise en circulation ou équipements contradictoires."
    )
}

data class ChecklistTemplate(
    val key: String,
    val label: String
)

data class VigilanceEvaluation(
    val vigilanceScore: Int,
    val riskLevel: RiskLevel,
    val recommendation: RiskRecommendation,
    val detectedFlags: List<String>,
    val triggeredMotifs: List<String>,
    val pendingVerifications: List<String>
)

object AntiScamRadarEngine {

    val standardChecklist: List<ChecklistTemplate> = listOf(
        ChecklistTemplate("seen_physically", "Véhicule vu physiquement"),
        ChecklistTemplate("vin_on_vehicle", "VIN vérifié sur le véhicule"),
        ChecklistTemplate("vin_vs_docs", "VIN comparé aux documents"),
        ChecklistTemplate("car_pass_checked", "Car-Pass contrôlé"),
        ChecklistTemplate("registration_checked", "Certificat d'immatriculation vérifié"),
        ChecklistTemplate("seller_identity_checked", "Identité du vendeur contrôlée"),
        ChecklistTemplate("history_invoices_checked", "Historique et factures consultés"),
        ChecklistTemplate("test_drive_done", "Essai routier réalisé"),
        ChecklistTemplate("independent_inspection", "Contrôle indépendant effectué")
    )

    fun isValidVinFormat(vin: String): Boolean {
        val cleaned = vin.trim().uppercase()
        if (cleaned.length != 17) return false
        return cleaned.all { ch -> ch in '0'..'9' || (ch in 'A'..'Z' && ch !in setOf('I', 'O', 'Q')) }
    }

    fun autoDetectFlags(
        vehicle: Vehicle,
        marketMedianPrice: Double?,
        rawListingText: String = ""
    ): Set<String> {
        val flags = mutableSetOf<String>()
        val lower = rawListingText.lowercase()

        if (marketMedianPrice != null && marketMedianPrice > 0.0 && vehicle.askingPrice > 0.0) {
            if (vehicle.askingPrice < marketMedianPrice * 0.75) {
                flags += ScamFlag.ABNORMALLY_LOW_PRICE.key
            }
        }
        if (vehicle.vin.isBlank() || !isValidVinFormat(vehicle.vin)) {
            flags += ScamFlag.VIN_MISSING_OR_INVALID.key
        }
        if (vehicle.originCountry == "BE" && ("car-pass" !in lower && "carpass" !in lower) && rawListingText.isNotBlank()) {
            flags += ScamFlag.CAR_PASS_MISSING_OR_DOUBTFUL.key
        }
        if (listOf("acompte", "virement avant", "western union", "anzahlung").any { it in lower }) {
            flags += ScamFlag.DEPOSIT_BEFORE_VISIT.key
        }
        if (listOf("transporteur", "livraison", "mandataire inconnu", "shipping").any { it in lower }) {
            flags += ScamFlag.DOUBTFUL_DELIVERY_CARRIER.key
        }
        if (listOf("urgent aujourd'hui", "premier arrivé", "urgent départ").any { it in lower }) {
            flags += ScamFlag.EXCESSIVE_PRESSURE.key
        }
        return flags
    }

    fun evaluate(
        activeFlagKeys: Set<String>,
        checks: List<VehicleCheck>
    ): VigilanceEvaluation {
        val activeFlags = ScamFlag.entries.filter { it.key in activeFlagKeys }
        val totalPenalty = activeFlags.sumOf { it.penalty }

        val completedCount = checks.count { it.completed }
        val totalChecks = standardChecklist.size.coerceAtLeast(1)
        // Base 90 so an unverified vehicle always starts with verification headroom up to 100
        val verificationBonus = ((completedCount.toDouble() / totalChecks) * 10.0).toInt()
        val rawScore = (90 + verificationBonus - totalPenalty).coerceIn(0, 100)

        val hasCriticalFlag = activeFlags.any {
            it == ScamFlag.DEPOSIT_BEFORE_VISIT ||
                it == ScamFlag.REFUSES_PHYSICAL_VISIT ||
                it == ScamFlag.DOUBTFUL_DELIVERY_CARRIER ||
                it == ScamFlag.SELLER_IDENTITY_MISMATCH
        }

        val riskLevel = when {
            hasCriticalFlag || rawScore < 50 -> RiskLevel.HIGH
            rawScore < 78 || activeFlags.isNotEmpty() -> RiskLevel.MODERATE
            else -> RiskLevel.LOW
        }

        val recommendation = when {
            hasCriticalFlag || rawScore < 50 -> RiskRecommendation.HOLD
            completedCount < 5 || activeFlags.isNotEmpty() -> RiskRecommendation.VERIFY
            else -> RiskRecommendation.PROCEED
        }

        val pending = checks
            .filter { !it.completed }
            .map { it.label }
            .ifEmpty {
                if (checks.isEmpty()) standardChecklist.map { it.label } else emptyList()
            }

        return VigilanceEvaluation(
            vigilanceScore = rawScore,
            riskLevel = riskLevel,
            recommendation = recommendation,
            detectedFlags = activeFlags.map { it.key },
            triggeredMotifs = activeFlags.map { it.motif },
            pendingVerifications = pending
        )
    }
}

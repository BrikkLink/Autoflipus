package com.example.domain.marketplace

import java.net.URLEncoder

data class SearchFilters(
    val brandAndModel: String = "",
    val minPrice: String = "",
    val maxPrice: String = "",
    val minYear: String = "",
    val maxYear: String = "",
    val maxMileageKm: String = "",
    val fuel: String = "Tous",
    val gearbox: String = "Toutes",
    val regionOrCountry: String = "Tous (BE/FR/DE/NL)",
    val sellerFilter: String = "Tous",
    val includeCommercial: Boolean = true
)

enum class MarketplacePlatformId(
    val displayName: String,
    val domain: String,
    val countryTag: String,
    val description: String
) {
    AUTOSCOUT24_BE("AutoScout24 BE", "autoscout24.be", "BE", "Référence Belgique (particuliers & pros)"),
    DEUXIEME_MAIN("2ememain.be", "2ememain.be", "BE", "Petites annonces belges locales"),
    GOCAR_BE("Gocar.be", "gocar.be", "BE", "Annonces auto & utilitaires Belgique"),
    VROOM_BE("Vroom.be", "vroom.be", "BE", "Occasions vérifiées en Belgique"),
    AUTOVLAN_BE("Autovlan.be", "autovlan.be", "BE", "Marché belge particuliers & concessions"),
    LEBONCOIN_FR("Leboncoin", "leboncoin.fr", "FR", "Plus grand volume particuliers & utilitaires FR"),
    LACENTRALE_FR("La Centrale", "lacentrale.fr", "FR", "Référence cote & annonces France"),
    AUTOSCOUT24_FR("AutoScout24 FR", "autoscout24.fr", "FR", "Comparables et sourcing France"),
    AUTOSPHERE_FR("Autosphere", "autosphere.fr", "FR", "Stock concessions & reprise pro France"),
    PARUVENDU_FR("ParuVendu", "paruvendu.fr", "FR", "Petites annonces auto & utilitaires FR"),
    MOBILE_DE("mobile.de", "mobile.de", "DE", "Premier portail allemand (voitures & utilitaires)"),
    KLEINANZEIGEN_DE("Kleinanzeigen", "kleinanzeigen.de", "DE", "Particuliers allemands & bonnes affaires frontalières"),
    AUTOSCOUT24_DE("AutoScout24 DE", "autoscout24.de", "DE", "Marché allemand complet"),
    MARKTPLAATS_NL("Marktplaats.nl", "marktplaats.nl", "NL", "Occasions & commerce Pays-Bas"),
    TRUCKSCOUT24("TruckScout24", "truckscout24.de", "EU", "Utilitaires, fourgons et véhicules de commerce"),
    FACEBOOK_MARKETPLACE("Facebook Marketplace", "facebook.com", "BE/FR/DE", "Opportunités locales rapides entre particuliers"),
    FACEBOOK_GROUPS("Groupes Facebook Auto", "facebook.com", "BE/FR/DE", "Groupes publics d'achat-vente automobile")
}

interface MarketplaceProviderAdapter {
    val platformId: MarketplacePlatformId
    val supportsOfficialApi: Boolean
    val integrationNote: String
    fun buildSearchUrl(filters: SearchFilters): String
}

private fun buildUrlWithQuery(baseUrl: String, params: List<Pair<String, String>>): String {
    if (params.isEmpty()) return baseUrl
    val query = params.joinToString("&") { (k, v) ->
        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
    }
    return "$baseUrl?$query"
}

class AutoScout24BeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.AUTOSCOUT24_BE
    override val supportsOfficialApi = false
    override val integrationNote = "AutoScout24 Belgique"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.minPrice.toIntOrNull()?.let { add("pricefrom" to it.toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("priceto" to it.toString()) }
            filters.minYear.toIntOrNull()?.let { add("fregfrom" to it.toString()) }
            filters.maxYear.toIntOrNull()?.let { add("fregto" to it.toString()) }
            filters.maxMileageKm.toIntOrNull()?.let { add("kmto" to it.toString()) }
            when (filters.fuel) {
                "Essence" -> add("fuel" to "B")
                "Diesel" -> add("fuel" to "D")
                "Hybride" -> add("fuel" to "2")
                "Électrique" -> add("fuel" to "E")
            }
            when (filters.gearbox) {
                "Automatique" -> add("gear" to "A")
                "Manuelle" -> add("gear" to "M")
            }
            when (filters.sellerFilter) {
                "Particulier" -> add("custtype" to "P")
                "Professionnel" -> add("custtype" to "D")
            }
        }
        return buildUrlWithQuery("https://www.autoscout24.be/fr/lst", params)
    }
}

class DeuxiemeMainAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.DEUXIEME_MAIN
    override val supportsOfficialApi = false
    override val integrationNote = "2ememain.be"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val query = buildList {
            if (filters.brandAndModel.isNotBlank()) add(filters.brandAndModel.trim())
            if (filters.fuel != "Tous") add(filters.fuel)
            if (filters.gearbox != "Toutes") add(filters.gearbox)
        }.joinToString(" ")
        val params = buildList {
            if (query.isNotBlank()) add("q" to query)
            filters.minPrice.toIntOrNull()?.let { add("priceFrom" to (it * 100).toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("priceTo" to (it * 100).toString()) }
        }
        return buildUrlWithQuery("https://www.2ememain.be/l/autos/", params)
    }
}

class GocarBeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.GOCAR_BE
    override val supportsOfficialApi = false
    override val integrationNote = "Gocar.be"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("price_max" to it.toString()) }
            filters.maxMileageKm.toIntOrNull()?.let { add("mileage_max" to it.toString()) }
        }
        return buildUrlWithQuery("https://gocar.be/fr/voitures", params)
    }
}

class VroomBeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.VROOM_BE
    override val supportsOfficialApi = false
    override val integrationNote = "Vroom.be"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("priceMax" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.vroom.be/fr/voitures-occasion", params)
    }
}

class AutovlanBeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.AUTOVLAN_BE
    override val supportsOfficialApi = false
    override val integrationNote = "Autovlan.be"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("price_max" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.autovlan.be/fr/voiture-occasion", params)
    }
}

class LeboncoinFrAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.LEBONCOIN_FR
    override val supportsOfficialApi = false
    override val integrationNote = "Leboncoin France"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            add("category" to "2")
            if (filters.brandAndModel.isNotBlank()) add("text" to filters.brandAndModel.trim())
            val minP = filters.minPrice.ifBlank { "min" }
            val maxP = filters.maxPrice.ifBlank { "max" }
            if (filters.minPrice.isNotBlank() || filters.maxPrice.isNotBlank()) {
                add("price" to "$minP-$maxP")
            }
        }
        return buildUrlWithQuery("https://www.leboncoin.fr/recherche", params)
    }
}

class LaCentraleFrAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.LACENTRALE_FR
    override val supportsOfficialApi = false
    override val integrationNote = "La Centrale"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("makesModelsCommercialNames" to filters.brandAndModel.trim())
            filters.minPrice.toIntOrNull()?.let { add("priceMin" to it.toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("priceMax" to it.toString()) }
            filters.maxMileageKm.toIntOrNull()?.let { add("mileageMax" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.lacentrale.fr/listing", params)
    }
}

class AutoScout24FrAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.AUTOSCOUT24_FR
    override val supportsOfficialApi = false
    override val integrationNote = "AutoScout24 France"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.minPrice.toIntOrNull()?.let { add("pricefrom" to it.toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("priceto" to it.toString()) }
            filters.minYear.toIntOrNull()?.let { add("fregfrom" to it.toString()) }
            filters.maxYear.toIntOrNull()?.let { add("fregto" to it.toString()) }
            filters.maxMileageKm.toIntOrNull()?.let { add("kmto" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.autoscout24.fr/lst", params)
    }
}

class AutosphereFrAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.AUTOSPHERE_FR
    override val supportsOfficialApi = false
    override val integrationNote = "Autosphere France"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("price_max" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.autosphere.fr/recherche", params)
    }
}

class ParuVenduFrAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.PARUVENDU_FR
    override val supportsOfficialApi = false
    override val integrationNote = "ParuVendu Auto"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("kw" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("px1" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.paruvendu.fr/auto-moto/listefo/default/default", params)
    }
}

class MobileDeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.MOBILE_DE
    override val supportsOfficialApi = false
    override val integrationNote = "mobile.de"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            add("dam" to "false")
            add("isSearchRequest" to "true")
            add("s" to "Car")
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            val minP = filters.minPrice.toIntOrNull()
            val maxP = filters.maxPrice.toIntOrNull()
            when {
                minP != null && maxP != null -> add("p" to "$minP:$maxP")
                minP != null -> add("p" to "$minP:")
                maxP != null -> add("p" to ":$maxP")
            }
            filters.maxMileageKm.toIntOrNull()?.let { add("ml" to ":$it") }
        }
        return buildUrlWithQuery("https://suchen.mobile.de/fahrzeuge/search.html", params)
    }
}

class KleinanzeigenDeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.KLEINANZEIGEN_DE
    override val supportsOfficialApi = false
    override val integrationNote = "Kleinanzeigen.de"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val query = filters.brandAndModel.trim().ifBlank { "auto" }
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "https://www.kleinanzeigen.de/s-autos/$encoded/k0c216"
    }
}

class AutoScout24DeAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.AUTOSCOUT24_DE
    override val supportsOfficialApi = false
    override val integrationNote = "AutoScout24 Allemagne"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("q" to filters.brandAndModel.trim())
            filters.minPrice.toIntOrNull()?.let { add("pricefrom" to it.toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("priceto" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.autoscout24.de/lst", params)
    }
}

class MarktplaatsNlAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.MARKTPLAATS_NL
    override val supportsOfficialApi = false
    override val integrationNote = "Marktplaats Pays-Bas"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("query" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("priceToCents" to (it * 100).toString()) }
        }
        return buildUrlWithQuery("https://www.marktplaats.nl/l/auto-s/", params)
    }
}

class TruckScout24Adapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.TRUCKSCOUT24
    override val supportsOfficialApi = false
    override val integrationNote = "Utilitaires & véhicules de commerce EU"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("search" to filters.brandAndModel.trim())
            filters.maxPrice.toIntOrNull()?.let { add("priceTo" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.truckscout24.de/lkw-nutzfahrzeuge", params)
    }
}

class FacebookMarketplaceAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.FACEBOOK_MARKETPLACE
    override val supportsOfficialApi = false
    override val integrationNote = "Facebook Marketplace"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val params = buildList {
            if (filters.brandAndModel.isNotBlank()) add("query" to filters.brandAndModel.trim())
            filters.minPrice.toIntOrNull()?.let { add("minPrice" to it.toString()) }
            filters.maxPrice.toIntOrNull()?.let { add("maxPrice" to it.toString()) }
            filters.minYear.toIntOrNull()?.let { add("minYear" to it.toString()) }
            filters.maxYear.toIntOrNull()?.let { add("maxYear" to it.toString()) }
            filters.maxMileageKm.toIntOrNull()?.let { add("maxMileage" to it.toString()) }
        }
        return buildUrlWithQuery("https://www.facebook.com/marketplace/category/vehicles", params)
    }
}

class FacebookGroupsAdapter : MarketplaceProviderAdapter {
    override val platformId = MarketplacePlatformId.FACEBOOK_GROUPS
    override val supportsOfficialApi = false
    override val integrationNote = "Groupes Facebook Auto"

    override fun buildSearchUrl(filters: SearchFilters): String {
        val term = buildList {
            add("voiture occasion")
            if (filters.brandAndModel.isNotBlank()) add(filters.brandAndModel.trim())
            when {
                "BE" in filters.regionOrCountry -> add("Belgique")
                "FR" in filters.regionOrCountry -> add("France")
                "DE" in filters.regionOrCountry -> add("Allemagne")
            }
        }.joinToString(" ")
        return buildUrlWithQuery("https://www.facebook.com/search/groups/", listOf("q" to term))
    }
}

object MarketplaceRegistry {
    val adapters: List<MarketplaceProviderAdapter> = listOf(
        AutoScout24BeAdapter(),
        DeuxiemeMainAdapter(),
        GocarBeAdapter(),
        VroomBeAdapter(),
        AutovlanBeAdapter(),
        LeboncoinFrAdapter(),
        LaCentraleFrAdapter(),
        AutoScout24FrAdapter(),
        AutosphereFrAdapter(),
        ParuVenduFrAdapter(),
        MobileDeAdapter(),
        KleinanzeigenDeAdapter(),
        AutoScout24DeAdapter(),
        MarktplaatsNlAdapter(),
        TruckScout24Adapter(),
        FacebookMarketplaceAdapter(),
        FacebookGroupsAdapter()
    )
}

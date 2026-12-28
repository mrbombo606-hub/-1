package com.example.data.catalog

data class BrandSummary(
    val brandEn: String,
    val brandAr: String,
    val origin: String,
    val modelCount: Int
)

object GlobalCarCatalog {
    val allBuiltIn: List<CarModelSpec> by lazy {
        catalogAsianAndKorean + catalogEuropean + catalogAmericanChineseEv
    }

    fun brands(customSpecs: List<CarModelSpec> = emptyList()): List<BrandSummary> {
        val combined = customSpecs + allBuiltIn
        return combined
            .groupBy { it.brandEn }
            .map { (brandEn, list) ->
                BrandSummary(
                    brandEn = brandEn,
                    brandAr = list.first().brandAr,
                    origin = list.first().brandOrigin,
                    modelCount = list.size
                )
            }
            .sortedBy { it.brandEn }
    }

    fun search(
        query: String,
        customSpecs: List<CarModelSpec> = emptyList(),
        brandFilter: String? = null,
        bodyFilter: CarBodyType = CarBodyType.ALL
    ): List<CarModelSpec> {
        val trimmed = query.trim().lowercase()
        val combined = customSpecs + allBuiltIn
        return combined.filter { spec ->
            val brandOk = brandFilter == null || spec.brandEn.equals(brandFilter, ignoreCase = true)
            val bodyOk = bodyFilter == CarBodyType.ALL || spec.bodyType == bodyFilter
            val queryOk = trimmed.isEmpty() ||
                spec.brandEn.lowercase().contains(trimmed) ||
                spec.brandAr.lowercase().contains(trimmed) ||
                spec.modelEn.lowercase().contains(trimmed) ||
                spec.modelAr.lowercase().contains(trimmed) ||
                spec.engine.lowercase().contains(trimmed) ||
                spec.fuelOctane.lowercase().contains(trimmed) ||
                spec.oilViscosity.lowercase().contains(trimmed)
            brandOk && bodyOk && queryOk
        }
    }
}

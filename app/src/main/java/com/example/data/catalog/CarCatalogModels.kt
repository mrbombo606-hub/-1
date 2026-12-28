package com.example.data.catalog

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CarBodyType(val labelAr: String, val labelEn: String) {
    ALL("الكل", "All"),
    SEDAN("سيدان", "Sedan"),
    SUV("SUV / كروس أوفر", "SUV"),
    HATCHBACK("هاتشباك", "Hatchback"),
    PICKUP("بيك أب", "Pickup"),
    EV("كهرباء", "Electric"),
    COUPE("كوبيه / رياضية", "Coupe")
}

data class CarModelSpec(
    val id: String,
    val brandEn: String,
    val brandAr: String,
    val brandOrigin: String,
    val modelEn: String,
    val modelAr: String,
    val years: String,
    val bodyType: CarBodyType,
    val engine: String,
    val powerHp: String,
    val torqueNm: String,
    val transmission: String,
    val fuelType: String,
    val fuelOctane: String,
    val tankOrBattery: String,
    val consumption: String,
    val oilViscosity: String,
    val oilStandard: String,
    val oilCapacityLiters: String,
    val coolantSpec: String,
    val brakeFluid: String,
    val tirePressurePsi: String,
    val batterySpec: String,
    val oilIntervalKm: Int,
    val airFilterIntervalKm: Int,
    val sparkPlugIntervalKm: Int,
    val brakePadIntervalKm: Int,
    val coolantIntervalKm: Int,
    val tireIntervalKm: Int,
    val isElectric: Boolean = false,
    val isCustom: Boolean = false
)

/**
 * Room entity for user-added custom car specs stored locally on device.
 */
@Entity(tableName = "custom_car_specs")
data class CustomCarSpecEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val brand: String,
    val model: String,
    val years: String,
    val bodyTypeName: String,
    val engine: String,
    val powerHp: String,
    val fuelOctane: String,
    val oilViscosity: String,
    val oilStandard: String,
    val oilCapacityLiters: String,
    val coolantSpec: String,
    val tirePressurePsi: String,
    val oilIntervalKm: Int
) {
    fun toModelSpec(): CarModelSpec = CarModelSpec(
        id = "custom_$id",
        brandEn = brand,
        brandAr = brand,
        brandOrigin = "Custom",
        modelEn = model,
        modelAr = model,
        years = years.ifBlank { "—" },
        bodyType = runCatching { CarBodyType.valueOf(bodyTypeName) }.getOrDefault(CarBodyType.SEDAN),
        engine = engine.ifBlank { "—" },
        powerHp = powerHp.ifBlank { "—" },
        torqueNm = "—",
        transmission = "—",
        fuelType = fuelOctane.ifBlank { "—" },
        fuelOctane = fuelOctane.ifBlank { "—" },
        tankOrBattery = "—",
        consumption = "—",
        oilViscosity = oilViscosity.ifBlank { "5W-30" },
        oilStandard = oilStandard.ifBlank { "API SP" },
        oilCapacityLiters = oilCapacityLiters.ifBlank { "4.0 L" },
        coolantSpec = coolantSpec.ifBlank { "OAT" },
        brakeFluid = "DOT 4",
        tirePressurePsi = tirePressurePsi.ifBlank { "32 / 32 PSI" },
        batterySpec = "12V 60Ah",
        oilIntervalKm = oilIntervalKm.coerceAtLeast(1000),
        airFilterIntervalKm = 20000,
        sparkPlugIntervalKm = 40000,
        brakePadIntervalKm = 35000,
        coolantIntervalKm = 50000,
        tireIntervalKm = 50000,
        isCustom = true
    )
}

/**
 * Abstraction for live global catalog lookup (requires Firebase AI Logic when enabled).
 * Currently backed by OfflineCatalogLookupRepository since Firebase setup was declined.
 */
interface CatalogLookupRepository {
    val isLiveLookupAvailable: Boolean
    fun searchOffline(query: String, customSpecs: List<CarModelSpec>): List<CarModelSpec>
}

class OfflineCatalogLookupRepository : CatalogLookupRepository {
    override val isLiveLookupAvailable: Boolean = false

    override fun searchOffline(query: String, customSpecs: List<CarModelSpec>): List<CarModelSpec> {
        return GlobalCarCatalog.search(query, customSpecs)
    }
}

package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.catalog.CarModelSpec
import com.example.data.catalog.CustomCarSpecEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ArabeytiRepository(
    private val context: Context,
    private val dao: ArabeytiDao,
    val preferences: PreferencesRepository
) {
    val allCars: Flow<List<CarProfile>> = dao.observeAllCars()
    val customCarSpecs: Flow<List<CustomCarSpecEntity>> = dao.observeCustomCarSpecs()

    fun maintenanceItemsForCar(carId: Int): Flow<List<MaintenanceItem>> =
        dao.observeMaintenanceItemsForCar(carId)

    fun serviceLogsForCar(carId: Int): Flow<List<ServiceLog>> =
        dao.observeServiceLogsForCar(carId)

    fun carNotesForCar(carId: Int): Flow<List<CarNote>> =
        dao.observeCarNotesForCar(carId)

    suspend fun initialize() {
        ArabeytiDatabase.seedDefaultsIfNeeded(dao)
    }

    suspend fun updateOdometer(carId: Int, km: Int) {
        dao.updateOdometer(carId, km.coerceAtLeast(0))
    }

    suspend fun saveCarProfile(profile: CarProfile) {
        if (profile.id == 0) {
            dao.insertCarProfile(profile)
        } else {
            dao.upsertCarProfile(profile)
        }
    }

    suspend fun addNewCar(
        make: String,
        model: String,
        year: Int,
        plate: String,
        odometerKm: Int,
        licenseExpiryMillis: Long,
        insuranceExpiryMillis: Long
    ): Int {
        val safeOdo = odometerKm.coerceAtLeast(0)
        val newId = dao.insertCarProfile(
            CarProfile(
                id = 0,
                make = make.trim(),
                model = model.trim(),
                year = year,
                plate = plate.trim(),
                currentOdometerKm = safeOdo,
                licenseExpiryMillis = licenseExpiryMillis,
                insuranceExpiryMillis = insuranceExpiryMillis
            )
        ).toInt()
        dao.insertMaintenanceItems(
            ArabeytiDatabase.defaultMaintenanceItemsForCar(
                carId = newId,
                initialOdometer = safeOdo,
                freshBaseline = true
            )
        )
        preferences.setActiveCarId(newId)
        return newId
    }

    suspend fun deleteCar(carId: Int): Boolean {
        val all = dao.getAllCarsOnce()
        if (all.size <= 1) return false

        // Clean up invoice photos belonging to this car
        dao.getServiceLogsForCarOnce(carId).forEach { log ->
            log.invoicePhotoPath?.let { path ->
                runCatching {
                    val file = File(path)
                    if (file.exists() && file.parentFile?.name == "invoices") {
                        file.delete()
                    }
                }
            }
        }
        dao.deleteServiceLogsForCar(carId)
        dao.deleteMaintenanceItemsForCar(carId)
        dao.deleteCarNotesForCar(carId)
        dao.deleteCarById(carId)

        val remaining = dao.getAllCarsOnce()
        val fallback = remaining.firstOrNull()?.id ?: 1
        preferences.setActiveCarId(fallback)
        return true
    }

    suspend fun saveCustomCarSpec(spec: CustomCarSpecEntity) {
        dao.insertCustomCarSpec(spec)
    }

    suspend fun deleteCustomCarSpec(spec: CustomCarSpecEntity) {
        dao.deleteCustomCarSpec(spec)
    }

    /**
     * Applies a catalog car's specs to the specified CarProfile and automatically tunes
     * factory maintenance intervals in the local Room database.
     */
    suspend fun applyCatalogSpec(carId: Int, spec: CarModelSpec, useArabicNames: Boolean) {
        val currentCar = dao.getCarByIdOnce(carId) ?: dao.getAllCarsOnce().firstOrNull() ?: return
        val chosenMake = if (useArabicNames) spec.brandAr else spec.brandEn
        val chosenModel = if (useArabicNames) spec.modelAr else spec.modelEn
        dao.upsertCarProfile(
            currentCar.copy(
                make = chosenMake,
                model = chosenModel,
                fuelSpec = spec.fuelOctane,
                oilSpec = "${spec.oilViscosity} (${spec.oilStandard})",
                oilCapacity = spec.oilCapacityLiters,
                tirePressure = spec.tirePressurePsi
            )
        )

        val items = dao.getMaintenanceItemsForCarOnce(currentCar.id)
        items.forEach { item ->
            val tunedKm = when (item.iconKey) {
                "oil", "filter" -> if (spec.isElectric) null else spec.oilIntervalKm
                "air" -> spec.airFilterIntervalKm
                "spark" -> if (spec.sparkPlugIntervalKm > 0) spec.sparkPlugIntervalKm else null
                "brake" -> spec.brakePadIntervalKm
                "coolant" -> spec.coolantIntervalKm
                "tire" -> spec.tireIntervalKm
                else -> item.intervalKm
            }
            if (tunedKm != item.intervalKm && item.iconKey in setOf("oil", "filter", "air", "spark", "brake", "coolant", "tire")) {
                dao.updateMaintenanceItem(item.copy(intervalKm = tunedKm))
            }
        }
    }

    suspend fun saveMaintenanceItem(item: MaintenanceItem): Long {
        return if (item.id == 0) {
            dao.insertMaintenanceItem(item)
        } else {
            dao.updateMaintenanceItem(item)
            item.id.toLong()
        }
    }

    suspend fun deleteMaintenanceItem(item: MaintenanceItem) {
        dao.deleteMaintenanceItem(item)
    }

    suspend fun logService(
        carId: Int,
        maintenanceItem: MaintenanceItem?,
        serviceName: String,
        dateMillis: Long,
        odometerKm: Int,
        costEgp: Double,
        notes: String,
        invoicePhotoPath: String?
    ) {
        val log = ServiceLog(
            carId = carId,
            maintenanceItemId = maintenanceItem?.id,
            serviceName = serviceName.trim(),
            dateMillis = dateMillis,
            odometerKm = odometerKm,
            costEgp = costEgp.coerceAtLeast(0.0),
            notes = notes.trim(),
            invoicePhotoPath = invoicePhotoPath
        )
        dao.insertServiceLog(log)

        // Sync odometer if higher than current for this car
        val currentCar = dao.getCarByIdOnce(carId)
        if (currentCar != null) {
            val updatedOdometer = maxOf(currentCar.currentOdometerKm, odometerKm)
            val updatedLicenseExpiry = if (maintenanceItem?.isLicenseRenewal == true) {
                val intervalDays = maintenanceItem.intervalDays ?: 365
                dateMillis + intervalDays.toLong() * DAY_MILLIS
            } else {
                currentCar.licenseExpiryMillis
            }
            dao.upsertCarProfile(
                currentCar.copy(
                    currentOdometerKm = updatedOdometer,
                    licenseExpiryMillis = updatedLicenseExpiry
                )
            )
        }

        // Reset associated maintenance item baseline
        if (maintenanceItem != null) {
            dao.updateMaintenanceItem(
                maintenanceItem.copy(
                    lastDoneKm = maxOf(odometerKm, 0),
                    lastDoneDateMillis = dateMillis
                )
            )
        }
    }

    suspend fun deleteServiceLog(log: ServiceLog) {
        log.invoicePhotoPath?.let { path ->
            runCatching {
                val file = File(path)
                if (file.exists() && file.parentFile?.name == "invoices") {
                    file.delete()
                }
            }
        }
        dao.deleteServiceLog(log)
    }

    // Per-car reminder notes
    suspend fun saveCarNote(note: CarNote): Long {
        return if (note.id == 0) {
            dao.insertCarNote(note)
        } else {
            dao.updateCarNote(note)
            note.id.toLong()
        }
    }

    suspend fun toggleCarNoteDone(note: CarNote) {
        dao.updateCarNote(note.copy(isDone = !note.isDone))
    }

    suspend fun deleteCarNote(note: CarNote) {
        dao.deleteCarNote(note)
    }

    /**
     * Copies a photo chosen via zero-permission Android Photo Picker into internal storage
     * so it remains accessible offline after app restarts.
     */
    suspend fun copyInvoicePhotoToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "invoices").apply { mkdirs() }
            val dest = File(dir, "inv_${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun getAllCarsOnce(): List<CarProfile> = dao.getAllCarsOnce()
    suspend fun getAllMaintenanceItemsOnce(): List<MaintenanceItem> = dao.getAllMaintenanceItemsOnce()
    suspend fun getAllPendingCarNotesOnce(): List<CarNote> = dao.getAllPendingCarNotesOnce()
}

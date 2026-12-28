package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArabeytiDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArabeytiMigrationTest {

    @Test
    fun `fresh v3 database seeds cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ArabeytiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            ArabeytiDatabase.seedDefaultsIfNeeded(db.dao())
            assertEquals(1, db.dao().getCarCount())
            assertEquals(9, db.dao().getAllMaintenanceItemsOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `v1 database migrates cleanly to v3`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_v1_to_v3.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL("CREATE TABLE IF NOT EXISTS `car_profile` (`id` INTEGER NOT NULL, `make` TEXT NOT NULL, `model` TEXT NOT NULL, `year` INTEGER NOT NULL, `plate` TEXT NOT NULL, `currentOdometerKm` INTEGER NOT NULL, `licenseExpiryMillis` INTEGER NOT NULL, `insuranceExpiryMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        raw.execSQL("CREATE TABLE IF NOT EXISTS `maintenance_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `intervalKm` INTEGER, `intervalDays` INTEGER, `lastDoneKm` INTEGER NOT NULL, `lastDoneDateMillis` INTEGER NOT NULL, `remindBeforeKm` INTEGER NOT NULL, `remindBeforeDays` INTEGER NOT NULL, `isLicenseRenewal` INTEGER NOT NULL, `isCustom` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
        raw.execSQL("CREATE TABLE IF NOT EXISTS `service_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `maintenanceItemId` INTEGER, `serviceName` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `odometerKm` INTEGER NOT NULL, `costEgp` REAL NOT NULL, `notes` TEXT NOT NULL, `invoicePhotoPath` TEXT)")
        raw.execSQL("INSERT INTO car_profile VALUES (1, 'Toyota', 'Corolla', 2021, 'ABC 123', 50000, 1000000, 2000000)")
        raw.execSQL("INSERT INTO maintenance_items (name, iconKey, intervalKm, intervalDays, lastDoneKm, lastDoneDateMillis, remindBeforeKm, remindBeforeDays, isLicenseRenewal, isCustom, sortOrder) VALUES ('زيت الموتور', 'oil', 10000, 180, 40000, 100000, 1000, 14, 0, 0, 1)")
        raw.version = 1
        raw.close()

        val roomDb = Room.databaseBuilder(context, ArabeytiDatabase::class.java, dbName)
            .addMigrations(ArabeytiDatabase.MIGRATION_1_2, ArabeytiDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val cars = roomDb.dao().getAllCarsOnce()
            assertEquals(1, cars.size)
            assertEquals("Toyota", cars.first().make)
            assertEquals(1, roomDb.dao().getMaintenanceItemsForCarOnce(1).size)
            assertTrue(roomDb.dao().getAllPendingCarNotesOnce().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `v2 database with DEFAULT empty strings migrates cleanly to v3`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_v2_to_v3.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        val raw = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        raw.execSQL("CREATE TABLE IF NOT EXISTS `car_profile` (`id` INTEGER NOT NULL, `make` TEXT NOT NULL, `model` TEXT NOT NULL, `year` INTEGER NOT NULL, `plate` TEXT NOT NULL, `currentOdometerKm` INTEGER NOT NULL, `licenseExpiryMillis` INTEGER NOT NULL, `insuranceExpiryMillis` INTEGER NOT NULL, `fuelSpec` TEXT NOT NULL DEFAULT '', `oilSpec` TEXT NOT NULL DEFAULT '', `oilCapacity` TEXT NOT NULL DEFAULT '', `tirePressure` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`id`))")
        raw.execSQL("CREATE TABLE IF NOT EXISTS `maintenance_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `intervalKm` INTEGER, `intervalDays` INTEGER, `lastDoneKm` INTEGER NOT NULL, `lastDoneDateMillis` INTEGER NOT NULL, `remindBeforeKm` INTEGER NOT NULL, `remindBeforeDays` INTEGER NOT NULL, `isLicenseRenewal` INTEGER NOT NULL, `isCustom` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
        raw.execSQL("CREATE TABLE IF NOT EXISTS `service_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `maintenanceItemId` INTEGER, `serviceName` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `odometerKm` INTEGER NOT NULL, `costEgp` REAL NOT NULL, `notes` TEXT NOT NULL, `invoicePhotoPath` TEXT)")
        raw.execSQL("CREATE TABLE IF NOT EXISTS `custom_car_specs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `brand` TEXT NOT NULL, `model` TEXT NOT NULL, `years` TEXT NOT NULL, `bodyTypeName` TEXT NOT NULL, `engine` TEXT NOT NULL, `powerHp` TEXT NOT NULL, `fuelOctane` TEXT NOT NULL, `oilViscosity` TEXT NOT NULL, `oilStandard` TEXT NOT NULL, `oilCapacityLiters` TEXT NOT NULL, `coolantSpec` TEXT NOT NULL, `tirePressurePsi` TEXT NOT NULL, `oilIntervalKm` INTEGER NOT NULL)")
        raw.execSQL("INSERT INTO car_profile VALUES (1, 'Hyundai', 'Tucson', 2023, 'XYZ 999', 15000, 1000000, 2000000, '95', '0W-20', '4.2 L', '33 PSI')")
        raw.execSQL("INSERT INTO service_logs (maintenanceItemId, serviceName, dateMillis, odometerKm, costEgp, notes, invoicePhotoPath) VALUES (NULL, 'تغيير زيت', 100000, 10000, 1500.0, 'ok', NULL)")
        raw.version = 2
        raw.close()

        val roomDb = Room.databaseBuilder(context, ArabeytiDatabase::class.java, dbName)
            .addMigrations(ArabeytiDatabase.MIGRATION_1_2, ArabeytiDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        try {
            val cars = roomDb.dao().getAllCarsOnce()
            assertEquals(1, cars.size)
            assertEquals("Hyundai", cars.first().make)
            assertEquals("95", cars.first().fuelSpec)
            assertTrue(roomDb.dao().getAllPendingCarNotesOnce().isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}

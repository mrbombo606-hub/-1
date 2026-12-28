package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.catalog.CustomCarSpecEntity

@Database(
    entities = [
        CarProfile::class,
        MaintenanceItem::class,
        ServiceLog::class,
        CarNote::class,
        CustomCarSpecEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ArabeytiDatabase : RoomDatabase() {
    abstract fun dao(): ArabeytiDao

    companion object {
        @Volatile
        private var INSTANCE: ArabeytiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE car_profile ADD COLUMN fuelSpec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE car_profile ADD COLUMN oilSpec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE car_profile ADD COLUMN oilCapacity TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE car_profile ADD COLUMN tirePressure TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_car_specs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        brand TEXT NOT NULL,
                        model TEXT NOT NULL,
                        years TEXT NOT NULL,
                        bodyTypeName TEXT NOT NULL,
                        engine TEXT NOT NULL,
                        powerHp TEXT NOT NULL,
                        fuelOctane TEXT NOT NULL,
                        oilViscosity TEXT NOT NULL,
                        oilStandard TEXT NOT NULL,
                        oilCapacityLiters TEXT NOT NULL,
                        coolantSpec TEXT NOT NULL,
                        tirePressurePsi TEXT NOT NULL,
                        oilIntervalKm INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Recreate car_profile with AUTOINCREMENT primary key for multi-car garage
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS car_profile_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        make TEXT NOT NULL,
                        model TEXT NOT NULL,
                        year INTEGER NOT NULL,
                        plate TEXT NOT NULL,
                        currentOdometerKm INTEGER NOT NULL,
                        licenseExpiryMillis INTEGER NOT NULL,
                        insuranceExpiryMillis INTEGER NOT NULL,
                        fuelSpec TEXT NOT NULL,
                        oilSpec TEXT NOT NULL,
                        oilCapacity TEXT NOT NULL,
                        tirePressure TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO car_profile_new (
                        id, make, model, year, plate, currentOdometerKm,
                        licenseExpiryMillis, insuranceExpiryMillis,
                        fuelSpec, oilSpec, oilCapacity, tirePressure
                    )
                    SELECT
                        id, make, model, year, plate, currentOdometerKm,
                        licenseExpiryMillis, insuranceExpiryMillis,
                        fuelSpec, oilSpec, oilCapacity, tirePressure
                    FROM car_profile
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE car_profile")
                db.execSQL("ALTER TABLE car_profile_new RENAME TO car_profile")

                // Scope existing maintenance items & service logs to carId = 1
                db.execSQL("ALTER TABLE maintenance_items ADD COLUMN carId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN carId INTEGER NOT NULL DEFAULT 1")

                // New table for per-car maintenance reminder notes
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS car_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        carId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        note TEXT NOT NULL,
                        remindAtMillis INTEGER,
                        isDone INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): ArabeytiDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ArabeytiDatabase::class.java,
                    "arabeyti.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun defaultMaintenanceItemsForCar(
            carId: Int,
            initialOdometer: Int,
            now: Long = System.currentTimeMillis(),
            freshBaseline: Boolean = false
        ): List<MaintenanceItem> {
            return listOf(
                MaintenanceItem(
                    carId = carId,
                    name = "زيت الموتور",
                    iconKey = "oil",
                    intervalKm = 10000,
                    intervalDays = 180,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 10350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 150L * DAY_MILLIS,
                    remindBeforeKm = 1000,
                    remindBeforeDays = 14,
                    sortOrder = 1
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "فلتر الزيت",
                    iconKey = "filter",
                    intervalKm = 10000,
                    intervalDays = 180,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 9150).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 140L * DAY_MILLIS,
                    remindBeforeKm = 1000,
                    remindBeforeDays = 14,
                    sortOrder = 2
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "فلتر الهوا",
                    iconKey = "air",
                    intervalKm = 20000,
                    intervalDays = 365,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 15850).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 210L * DAY_MILLIS,
                    remindBeforeKm = 1500,
                    remindBeforeDays = 21,
                    sortOrder = 3
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "البوجيهات",
                    iconKey = "spark",
                    intervalKm = 40000,
                    intervalDays = 730,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 22350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 310L * DAY_MILLIS,
                    remindBeforeKm = 2000,
                    remindBeforeDays = 30,
                    sortOrder = 4
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "تيل الفرامل",
                    iconKey = "brake",
                    intervalKm = 30000,
                    intervalDays = 730,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 14350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 240L * DAY_MILLIS,
                    remindBeforeKm = 2000,
                    remindBeforeDays = 30,
                    sortOrder = 5
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "مياه الردياتير",
                    iconKey = "coolant",
                    intervalKm = 50000,
                    intervalDays = 730,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 22350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 300L * DAY_MILLIS,
                    remindBeforeKm = 2500,
                    remindBeforeDays = 30,
                    sortOrder = 6
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "الكاوتش",
                    iconKey = "tire",
                    intervalKm = 50000,
                    intervalDays = 1095,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 24350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 420L * DAY_MILLIS,
                    remindBeforeKm = 3000,
                    remindBeforeDays = 30,
                    sortOrder = 7
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "البطارية",
                    iconKey = "battery",
                    intervalKm = null,
                    intervalDays = 730,
                    lastDoneKm = if (freshBaseline) initialOdometer else (initialOdometer - 18350).coerceAtLeast(0),
                    lastDoneDateMillis = if (freshBaseline) now else now - 290L * DAY_MILLIS,
                    remindBeforeKm = 0,
                    remindBeforeDays = 30,
                    sortOrder = 8
                ),
                MaintenanceItem(
                    carId = carId,
                    name = "تجديد الرخصة",
                    iconKey = "license",
                    intervalKm = null,
                    intervalDays = 365,
                    lastDoneKm = initialOdometer,
                    lastDoneDateMillis = if (freshBaseline) now else now - 343L * DAY_MILLIS,
                    remindBeforeKm = 0,
                    remindBeforeDays = 30,
                    isLicenseRenewal = true,
                    sortOrder = 9
                )
            )
        }

        suspend fun seedDefaultsIfNeeded(dao: ArabeytiDao) {
            val now = System.currentTimeMillis()
            val initialOdometer = 42350

            if (dao.getCarCount() == 0) {
                val firstId = dao.insertCarProfile(
                    CarProfile(
                        id = 1,
                        make = "",
                        model = "",
                        year = 2022,
                        plate = "",
                        currentOdometerKm = initialOdometer,
                        licenseExpiryMillis = now + 22L * DAY_MILLIS,
                        insuranceExpiryMillis = now + 135L * DAY_MILLIS
                    )
                ).toInt().coerceAtLeast(1)

                if (dao.getMaintenanceItemCountForCar(firstId) == 0) {
                    dao.insertMaintenanceItems(
                        defaultMaintenanceItemsForCar(firstId, initialOdometer, now, freshBaseline = false)
                    )
                }
            } else {
                // Ensure the first car always has maintenance items if empty
                val firstCar = dao.getAllCarsOnce().firstOrNull()
                if (firstCar != null && dao.getMaintenanceItemCountForCar(firstCar.id) == 0) {
                    dao.insertMaintenanceItems(
                        defaultMaintenanceItemsForCar(firstCar.id, firstCar.currentOdometerKm, now, freshBaseline = false)
                    )
                }
            }
        }
    }
}

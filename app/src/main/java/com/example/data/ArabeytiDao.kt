package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.catalog.CustomCarSpecEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArabeytiDao {

    // Cars (Multi-car garage)
    @Query("SELECT * FROM car_profile ORDER BY id ASC")
    fun observeAllCars(): Flow<List<CarProfile>>

    @Query("SELECT * FROM car_profile ORDER BY id ASC")
    suspend fun getAllCarsOnce(): List<CarProfile>

    @Query("SELECT * FROM car_profile WHERE id = :carId LIMIT 1")
    suspend fun getCarByIdOnce(carId: Int): CarProfile?

    @Query("SELECT COUNT(*) FROM car_profile")
    suspend fun getCarCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCarProfile(profile: CarProfile): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCarProfile(profile: CarProfile)

    @Query("UPDATE car_profile SET currentOdometerKm = :km WHERE id = :carId")
    suspend fun updateOdometer(carId: Int, km: Int)

    @Query("DELETE FROM car_profile WHERE id = :carId")
    suspend fun deleteCarById(carId: Int)

    // Maintenance Items (per car & global for reminders)
    @Query("SELECT * FROM maintenance_items WHERE carId = :carId ORDER BY sortOrder ASC, id ASC")
    fun observeMaintenanceItemsForCar(carId: Int): Flow<List<MaintenanceItem>>

    @Query("SELECT * FROM maintenance_items WHERE carId = :carId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMaintenanceItemsForCarOnce(carId: Int): List<MaintenanceItem>

    @Query("SELECT * FROM maintenance_items ORDER BY carId ASC, sortOrder ASC, id ASC")
    suspend fun getAllMaintenanceItemsOnce(): List<MaintenanceItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceItem(item: MaintenanceItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceItems(items: List<MaintenanceItem>)

    @Update
    suspend fun updateMaintenanceItem(item: MaintenanceItem)

    @Delete
    suspend fun deleteMaintenanceItem(item: MaintenanceItem)

    @Query("DELETE FROM maintenance_items WHERE carId = :carId")
    suspend fun deleteMaintenanceItemsForCar(carId: Int)

    @Query("SELECT COUNT(*) FROM maintenance_items WHERE carId = :carId")
    suspend fun getMaintenanceItemCountForCar(carId: Int): Int

    // Service Logs (per car)
    @Query("SELECT * FROM service_logs WHERE carId = :carId ORDER BY dateMillis DESC, id DESC")
    fun observeServiceLogsForCar(carId: Int): Flow<List<ServiceLog>>

    @Query("SELECT * FROM service_logs WHERE carId = :carId")
    suspend fun getServiceLogsForCarOnce(carId: Int): List<ServiceLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceLog(log: ServiceLog): Long

    @Update
    suspend fun updateServiceLog(log: ServiceLog)

    @Delete
    suspend fun deleteServiceLog(log: ServiceLog)

    @Query("DELETE FROM service_logs WHERE carId = :carId")
    suspend fun deleteServiceLogsForCar(carId: Int)

    // Per-car Maintenance Reminder Notes ("حاجات أفتكرها")
    @Query("SELECT * FROM car_notes WHERE carId = :carId ORDER BY isDone ASC, COALESCE(remindAtMillis, 9999999999999) ASC, id DESC")
    fun observeCarNotesForCar(carId: Int): Flow<List<CarNote>>

    @Query("SELECT * FROM car_notes WHERE isDone = 0 ORDER BY COALESCE(remindAtMillis, 9999999999999) ASC, id DESC")
    suspend fun getAllPendingCarNotesOnce(): List<CarNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCarNote(note: CarNote): Long

    @Update
    suspend fun updateCarNote(note: CarNote)

    @Delete
    suspend fun deleteCarNote(note: CarNote)

    @Query("DELETE FROM car_notes WHERE carId = :carId")
    suspend fun deleteCarNotesForCar(carId: Int)

    // Custom Car Catalog Specs
    @Query("SELECT * FROM custom_car_specs ORDER BY id DESC")
    fun observeCustomCarSpecs(): Flow<List<CustomCarSpecEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCarSpec(spec: CustomCarSpecEntity): Long

    @Delete
    suspend fun deleteCustomCarSpec(spec: CustomCarSpecEntity)
}

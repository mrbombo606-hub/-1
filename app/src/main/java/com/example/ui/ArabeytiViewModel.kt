package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ArabeytiApp
import com.example.data.CarNote
import com.example.data.CarProfile
import com.example.data.MaintenanceCalculator
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceItemState
import com.example.data.MonthlySpending
import com.example.data.ServiceLog
import com.example.data.ThemeMode
import com.example.data.catalog.CarModelSpec
import com.example.data.catalog.CustomCarSpecEntity
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.stringsFor
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ArabeytiUiState(
    val isLoading: Boolean = true,
    val cars: List<CarProfile> = emptyList(),
    val car: CarProfile = CarProfile(),
    val maintenanceItems: List<MaintenanceItem> = emptyList(),
    val maintenanceStates: List<MaintenanceItemState> = emptyList(),
    val serviceLogs: List<ServiceLog> = emptyList(),
    val carNotes: List<CarNote> = emptyList(),
    val monthlySpending: List<MonthlySpending> = emptyList(),
    val customCarSpecs: List<CarModelSpec> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.AR_EG,
    val strings: AppStrings = stringsFor(AppLanguage.AR_EG),
    val remindersEnabled: Boolean = true,
    val reminderDaysBefore: Int = 14,
    val startupSoundEnabled: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class ArabeytiViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ArabeytiApp
    private val repository = app.repository

    private val initialized = MutableStateFlow(false)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private data class PrefsBundle(
        val themeMode: ThemeMode,
        val language: AppLanguage,
        val remindersEnabled: Boolean,
        val reminderDaysBefore: Int,
        val startupSoundEnabled: Boolean
    )

    private data class GarageBundle(
        val cars: List<CarProfile>,
        val activeCar: CarProfile,
        val items: List<MaintenanceItem>,
        val logs: List<ServiceLog>,
        val notes: List<CarNote>,
        val customSpecs: List<CustomCarSpecEntity>
    )

    private val prefsFlow = combine(
        repository.preferences.themeMode,
        repository.preferences.language,
        repository.preferences.remindersEnabled,
        repository.preferences.reminderDaysBefore,
        repository.preferences.startupSoundEnabled
    ) { mode, lang, enabled, leadDays, soundEnabled ->
        PrefsBundle(mode, lang, enabled, leadDays, soundEnabled)
    }

    private val activeCarSelectionFlow = combine(
        repository.allCars,
        repository.preferences.activeCarId
    ) { cars, preferredId ->
        val selected = cars.firstOrNull { it.id == preferredId }
            ?: cars.firstOrNull()
            ?: CarProfile(id = 1)
        cars to selected
    }

    private val activeCarIdFlow = activeCarSelectionFlow
        .map { it.second.id }
        .distinctUntilChanged()

    private val activeItemsFlow = activeCarIdFlow.flatMapLatest { carId ->
        repository.maintenanceItemsForCar(carId)
    }

    private val activeLogsFlow = activeCarIdFlow.flatMapLatest { carId ->
        repository.serviceLogsForCar(carId)
    }

    private val activeNotesFlow = activeCarIdFlow.flatMapLatest { carId ->
        repository.carNotesForCar(carId)
    }

    private val garageFlow = combine(
        activeCarSelectionFlow,
        activeItemsFlow,
        activeLogsFlow,
        activeNotesFlow,
        repository.customCarSpecs
    ) { (cars, activeCar), items, logs, notes, customSpecs ->
        GarageBundle(cars, activeCar, items, logs, notes, customSpecs)
    }

    val uiState: StateFlow<ArabeytiUiState> = combine(
        initialized,
        garageFlow,
        prefsFlow
    ) { ready, garage, prefs ->
        val car = garage.activeCar
        val states = garage.items.map { item ->
            MaintenanceCalculator.evaluate(
                item = item,
                currentOdometerKm = car.currentOdometerKm,
                carLicenseExpiryMillis = car.licenseExpiryMillis,
                leadDaysOverride = prefs.reminderDaysBefore
            )
        }
        val monthly = MaintenanceCalculator.computeMonthlySpending(garage.logs, monthsCount = 6)

        ArabeytiUiState(
            isLoading = !ready,
            cars = garage.cars,
            car = car,
            maintenanceItems = garage.items,
            maintenanceStates = states,
            serviceLogs = garage.logs,
            carNotes = garage.notes,
            monthlySpending = monthly,
            customCarSpecs = garage.customSpecs.map { it.toModelSpec() },
            themeMode = prefs.themeMode,
            language = prefs.language,
            strings = stringsFor(prefs.language),
            remindersEnabled = prefs.remindersEnabled,
            reminderDaysBefore = prefs.reminderDaysBefore,
            startupSoundEnabled = prefs.startupSoundEnabled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ArabeytiUiState()
    )

    init {
        viewModelScope.launch {
            repository.initialize()
            initialized.value = true
            refreshReminders()
        }
    }

    fun selectCar(carId: Int) {
        viewModelScope.launch {
            repository.preferences.setActiveCarId(carId)
        }
    }

    fun addNewCar(
        make: String,
        model: String,
        year: Int,
        plate: String,
        odometerKm: Int,
        licenseExpiryMillis: Long,
        insuranceExpiryMillis: Long
    ) {
        viewModelScope.launch {
            repository.addNewCar(
                make = make,
                model = model,
                year = year,
                plate = plate,
                odometerKm = odometerKm,
                licenseExpiryMillis = licenseExpiryMillis,
                insuranceExpiryMillis = insuranceExpiryMillis
            )
            val label = listOf(make.trim(), model.trim()).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { "عربية جديدة" }
            _messages.emit("تمت إضافة «$label» وتقدر تتابعها لوحدها!")
            refreshReminders()
        }
    }

    fun deleteCar(carId: Int) {
        viewModelScope.launch {
            val deleted = repository.deleteCar(carId)
            _messages.emit(if (deleted) "تم حذف العربية من الجراج" else "لازم تسيب عربية واحدة على الأقل")
            refreshReminders()
        }
    }

    fun updateOdometer(newKm: Int) {
        val activeCarId = uiState.value.car.id
        viewModelScope.launch {
            repository.updateOdometer(activeCarId, newKm)
            _messages.emit("تم تحديث العدّاد لـ ${MaintenanceCalculator.formatNumber(newKm)} كم")
            refreshReminders()
        }
    }

    fun saveCarProfile(profile: CarProfile) {
        viewModelScope.launch {
            repository.saveCarProfile(profile)
            _messages.emit("تم حفظ بيانات عربيتك")
            refreshReminders()
        }
    }

    fun saveMaintenanceItem(item: MaintenanceItem) {
        val activeCarId = uiState.value.car.id
        val scoped = if (item.id == 0) item.copy(carId = activeCarId) else item
        viewModelScope.launch {
            val isNew = scoped.id == 0
            repository.saveMaintenanceItem(scoped)
            _messages.emit(if (isNew) "تمت إضافة ${scoped.name}" else "تم تعديل ${scoped.name}")
            refreshReminders()
        }
    }

    fun deleteMaintenanceItem(item: MaintenanceItem) {
        viewModelScope.launch {
            repository.deleteMaintenanceItem(item)
            _messages.emit("تم مسح ${item.name}")
            refreshReminders()
        }
    }

    fun logService(
        maintenanceItem: MaintenanceItem?,
        serviceName: String,
        dateMillis: Long,
        odometerKm: Int,
        costEgp: Double,
        notes: String,
        invoiceUri: Uri?
    ) {
        val activeCarId = uiState.value.car.id
        viewModelScope.launch {
            val internalPath = invoiceUri?.let { repository.copyInvoicePhotoToInternal(it) }
            repository.logService(
                carId = activeCarId,
                maintenanceItem = maintenanceItem,
                serviceName = serviceName,
                dateMillis = dateMillis,
                odometerKm = odometerKm,
                costEgp = costEgp,
                notes = notes,
                invoicePhotoPath = internalPath
            )
            _messages.emit("تم تسجيل «$serviceName» في السجل")
            refreshReminders()
        }
    }

    fun deleteServiceLog(log: ServiceLog) {
        viewModelScope.launch {
            repository.deleteServiceLog(log)
            _messages.emit("تم مسح السجل")
        }
    }

    fun saveCarNote(title: String, note: String, remindAtMillis: Long?) {
        val activeCarId = uiState.value.car.id
        viewModelScope.launch {
            repository.saveCarNote(
                CarNote(
                    carId = activeCarId,
                    title = title.trim(),
                    note = note.trim(),
                    remindAtMillis = remindAtMillis
                )
            )
            _messages.emit(
                if (remindAtMillis != null) "هنفكرك بـ «${title.trim()}» في ميعادها!"
                else "تم حفظ الملاحظة «${title.trim()}»"
            )
            refreshReminders()
        }
    }

    fun toggleCarNoteDone(note: CarNote) {
        viewModelScope.launch {
            repository.toggleCarNoteDone(note)
            refreshReminders()
        }
    }

    fun deleteCarNote(note: CarNote) {
        viewModelScope.launch {
            repository.deleteCarNote(note)
            _messages.emit("تم مسح الملاحظة")
            refreshReminders()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.preferences.setThemeMode(mode)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.preferences.setLanguage(language)
        }
    }

    fun applyCatalogSpec(spec: CarModelSpec) {
        viewModelScope.launch {
            val activeCarId = uiState.value.car.id
            val currentLang = uiState.value.language
            val useArabic = currentLang == AppLanguage.AR_EG || currentLang == AppLanguage.AR
            repository.applyCatalogSpec(activeCarId, spec, useArabic)
            val display = if (useArabic) "${spec.brandAr} ${spec.modelAr}" else "${spec.brandEn} ${spec.modelEn}"
            _messages.emit(uiState.value.strings.catalogAppliedToast.format(display))
            refreshReminders()
        }
    }

    fun saveCustomCarSpec(spec: CustomCarSpecEntity) {
        viewModelScope.launch {
            repository.saveCustomCarSpec(spec)
            _messages.emit("${spec.brand} ${spec.model} ✓")
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setRemindersEnabled(enabled)
            refreshReminders()
            _messages.emit(if (enabled) "تم تفعيل التنبيهات لكل العربيات" else "تم إيقاف التنبيهات")
        }
    }

    fun setStartupSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setStartupSoundEnabled(enabled)
        }
    }

    fun setReminderDaysBefore(days: Int) {
        viewModelScope.launch {
            repository.preferences.setReminderDaysBefore(days)
            refreshReminders()
            _messages.emit("هننبهك قبل الميعاد بـ $days يوم")
        }
    }

    fun sendTestNotification() {
        val state = uiState.value
        val carLabel = listOf(state.car.make.trim(), state.car.model.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .ifEmpty { "عربيتى" }
        val urgent = state.maintenanceStates.maxByOrNull { it.urgencyRank }
        val title = if (urgent != null) "$carLabel • تذكير: ${urgent.item.name}" else "تنبيهات عربيتى شغالة"
        val body = when {
            urgent?.remainingKm != null -> MaintenanceCalculator.formatRemainingKmAr(urgent.remainingKm)
            urgent?.remainingDays != null -> MaintenanceCalculator.formatRemainingDaysAr(urgent.remainingDays)
            else -> "هنفكرك قبل كل ميعاد صيانة أو تجديد رخصة!"
        }
        val sent = NotificationHelper.showReminderNotification(
            context = app,
            notificationId = NotificationHelper.TEST_NOTIFICATION_ID,
            title = title,
            body = body
        )
        viewModelScope.launch {
            _messages.emit(if (sent) "بعتنالك إشعار تجريبي!" else "اسمح بالإشعارات من إعدادات الموبايل")
        }
    }

    private suspend fun refreshReminders() {
        val enabled = repository.preferences.areRemindersEnabledOnce()
        val leadDays = repository.preferences.getReminderDaysBeforeOnce()
        val cars = repository.getAllCarsOnce()
        val allItems = repository.getAllMaintenanceItemsOnce()
        val pendingNotes = repository.getAllPendingCarNotesOnce()

        ReminderScheduler.scheduleDailyCheck(app, enabled)
        ReminderScheduler.scheduleAllCarReminders(
            context = app,
            cars = cars,
            allItems = allItems,
            pendingNotes = pendingNotes,
            leadDaysDefault = leadDays,
            enabled = enabled
        )
    }
}

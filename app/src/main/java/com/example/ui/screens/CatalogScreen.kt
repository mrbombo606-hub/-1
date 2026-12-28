package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MaintenanceCalculator
import com.example.data.catalog.CarBodyType
import com.example.data.catalog.CarModelSpec
import com.example.data.catalog.CustomCarSpecEntity
import com.example.data.catalog.GlobalCarCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.theme.LocalDashboardColors

@Composable
fun CatalogScreen(
    language: AppLanguage,
    strings: AppStrings,
    customSpecs: List<CarModelSpec>,
    onApplySpec: (CarModelSpec) -> Unit,
    onAddCustomSpec: (CustomCarSpecEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var selectedBody by remember { mutableStateOf(CarBodyType.ALL) }
    var activeSpec by remember { mutableStateOf<CarModelSpec?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    val useArabic = language == AppLanguage.AR_EG || language == AppLanguage.AR
    val allBrands = remember(customSpecs) { GlobalCarCatalog.brands(customSpecs) }
    val filteredModels = remember(query, selectedBrand, selectedBody, customSpecs) {
        GlobalCarCatalog.search(
            query = query,
            customSpecs = customSpecs,
            brandFilter = selectedBrand,
            bodyFilter = selectedBody
        )
    }

    if (activeSpec != null) {
        CarCatalogDetailSheet(
            spec = activeSpec!!,
            useArabic = useArabic,
            strings = strings,
            onDismiss = { activeSpec = null },
            onApplyClick = {
                val chosen = activeSpec!!
                activeSpec = null
                onApplySpec(chosen)
            }
        )
    }

    if (showAddCustomDialog) {
        AddCustomCarSpecDialog(
            strings = strings,
            onDismiss = { showAddCustomDialog = false },
            onSave = { entity ->
                showAddCustomDialog = false
                onAddCustomSpec(entity)
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.catalogTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${allBrands.size} ${strings.makeLabel} • ${GlobalCarCatalog.allBuiltIn.size + customSpecs.size} ${strings.modelLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = { showAddCustomDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_custom_car_spec_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addItem)
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.catalogSearchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )
            }

            // Body type chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CarBodyType.entries.forEach { body ->
                        val label = if (useArabic) body.labelAr else body.labelEn
                        FilterChip(
                            selected = selectedBody == body,
                            onClick = { selectedBody = body },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Horizontal Brand selector
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedBrand == null,
                        onClick = { selectedBrand = null },
                        label = { Text(strings.catalogAllBrands) }
                    )
                    allBrands.forEach { brand ->
                        val display = if (useArabic) brand.brandAr else brand.brandEn
                        FilterChip(
                            selected = selectedBrand == brand.brandEn,
                            onClick = {
                                selectedBrand = if (selectedBrand == brand.brandEn) null else brand.brandEn
                            },
                            label = { Text("$display (${brand.modelCount})") }
                        )
                    }
                }
            }

            // Results
            if (filteredModels.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = strings.catalogNoResults,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.catalogLiveLookupNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showAddCustomDialog = true },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.catalogAddCustom)
                            }
                        }
                    }
                }
            } else {
                items(filteredModels, key = { it.id }) { spec ->
                    CatalogModelCard(
                        spec = spec,
                        useArabic = useArabic,
                        strings = strings,
                        onClick = { activeSpec = spec }
                    )
                }

                // Subtle notice footer about live global cloud lookup requiring Firebase
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.catalogLiveLookupNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogModelCard(
    spec: CarModelSpec,
    useArabic: Boolean,
    strings: AppStrings,
    onClick: () -> Unit
) {
    val dashColors = LocalDashboardColors.current
    val title = if (useArabic) "${spec.brandAr} ${spec.modelAr}" else "${spec.brandEn} ${spec.modelEn}"
    val secondaryTitle = if (useArabic) "${spec.brandEn} ${spec.modelEn}" else spec.brandOrigin

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("catalog_card_${spec.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = if (dashColors.isDark) 0.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$secondaryTitle • ${spec.years}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = spec.powerHp,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${spec.engine} • ${spec.transmission}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Fuel + Oil + Capacity badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecMiniPill(
                    icon = if (spec.isElectric) Icons.Rounded.ElectricBolt else Icons.Rounded.LocalGasStation,
                    text = spec.fuelOctane,
                    tint = if (spec.isElectric) dashColors.ok else dashColors.soon,
                    bg = if (spec.isElectric) dashColors.okContainer else dashColors.soonContainer,
                    modifier = Modifier.weight(1f)
                )
                if (!spec.isElectric) {
                    SpecMiniPill(
                        icon = Icons.Rounded.OilBarrel,
                        text = "${spec.oilViscosity} · ${spec.oilCapacityLiters}",
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    SpecMiniPill(
                        icon = Icons.Rounded.BatteryChargingFull,
                        text = spec.tankOrBattery,
                        tint = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecMiniPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CarCatalogDetailSheet(
    spec: CarModelSpec,
    useArabic: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onApplyClick: () -> Unit
) {
    val dashColors = LocalDashboardColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val title = if (useArabic) "${spec.brandAr} ${spec.modelAr}" else "${spec.brandEn} ${spec.modelEn}"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${spec.brandOrigin} • ${spec.years} • ${if (useArabic) spec.bodyType.labelAr else spec.bodyType.labelEn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }

            // Highlighted Fuel & Oil Hero Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (dashColors.isDark) 0.55f else 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.OilBarrel, strings.catalogFuelOilSection)
                    SpecRow(strings.specFuel, spec.fuelOctane)
                    if (!spec.isElectric) {
                        SpecRow(strings.specOilViscosity, spec.oilViscosity)
                        SpecRow(strings.specOilStandard, spec.oilStandard)
                        SpecRow(strings.specOilCapacity, spec.oilCapacityLiters)
                    }
                    SpecRow(strings.specCoolant, spec.coolantSpec)
                    SpecRow(strings.specBrakeFluid, spec.brakeFluid)
                }
            }

            // Engine & Performance
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.Speed, strings.catalogEngineSection)
                    SpecRow(strings.modelLabel, spec.engine)
                    SpecRow(strings.specPower, spec.powerHp)
                    SpecRow(strings.specTorque, spec.torqueNm)
                    SpecRow(strings.specTransmission, spec.transmission)
                    SpecRow(strings.specTankOrBattery, spec.tankOrBattery)
                    SpecRow(strings.specConsumption, spec.consumption)
                }
            }

            // Tires & Battery
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.TireRepair, strings.catalogTiresBatterySection)
                    SpecRow(strings.specTirePressure, spec.tirePressurePsi)
                    SpecRow(strings.specBattery, spec.batterySpec)
                }
            }

            // Factory Maintenance Schedule
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(Icons.Rounded.Build, strings.catalogScheduleSection)
                    if (!spec.isElectric) {
                        SpecRow(
                            strings.localizedItemName("oil", "Engine Oil"),
                            strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.oilIntervalKm))
                        )
                    }
                    SpecRow(
                        strings.localizedItemName("air", "Air Filter"),
                        strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.airFilterIntervalKm))
                    )
                    if (spec.sparkPlugIntervalKm > 0) {
                        SpecRow(
                            strings.localizedItemName("spark", "Spark Plugs"),
                            strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.sparkPlugIntervalKm))
                        )
                    }
                    SpecRow(
                        strings.localizedItemName("brake", "Brake Pads"),
                        strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.brakePadIntervalKm))
                    )
                    SpecRow(
                        strings.localizedItemName("coolant", "Coolant"),
                        strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.coolantIntervalKm))
                    )
                    SpecRow(
                        strings.localizedItemName("tire", "Tires"),
                        strings.everyKmFormat.format(MaintenanceCalculator.formatNumber(spec.tireIntervalKm))
                    )
                }
            }

            Button(
                onClick = onApplyClick,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("apply_catalog_spec_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.catalogApplyToCar,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
private fun AddCustomCarSpecDialog(
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (CustomCarSpecEntity) -> Unit
) {
    var brand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var years by remember { mutableStateOf("2024") }
    var engine by remember { mutableStateOf("") }
    var power by remember { mutableStateOf("") }
    var fuel by remember { mutableStateOf("95") }
    var oilViscosity by remember { mutableStateOf("5W-30") }
    var oilStandard by remember { mutableStateOf("API SP") }
    var oilCap by remember { mutableStateOf("4.2 L") }
    var coolant by remember { mutableStateOf("OAT") }
    var tirePsi by remember { mutableStateOf("33 / 32 PSI") }
    var intervalKm by remember { mutableStateOf("10000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(strings.catalogAddCustom) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text(strings.makeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text(strings.modelLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = years,
                        onValueChange = { years = it },
                        label = { Text(strings.yearLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = engine,
                        onValueChange = { engine = it },
                        label = { Text("Engine") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fuel,
                        onValueChange = { fuel = it },
                        label = { Text(strings.specFuel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = oilViscosity,
                        onValueChange = { oilViscosity = it },
                        label = { Text(strings.specOilViscosity) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oilCap,
                        onValueChange = { oilCap = it },
                        label = { Text(strings.specOilCapacity) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = intervalKm,
                        onValueChange = { intervalKm = it.filter { c -> c.isDigit() } },
                        label = { Text(strings.kmUnit) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = oilStandard,
                        onValueChange = { oilStandard = it },
                        label = { Text(strings.specOilStandard) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tirePsi,
                        onValueChange = { tirePsi = it },
                        label = { Text(strings.specTirePressure) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomCarSpecEntity(
                            brand = brand.trim(),
                            model = model.trim(),
                            years = years.trim(),
                            bodyTypeName = CarBodyType.SEDAN.name,
                            engine = engine.trim(),
                            powerHp = power.trim().ifBlank { "—" },
                            fuelOctane = fuel.trim(),
                            oilViscosity = oilViscosity.trim(),
                            oilStandard = oilStandard.trim(),
                            oilCapacityLiters = oilCap.trim(),
                            coolantSpec = coolant.trim(),
                            tirePressurePsi = tirePsi.trim(),
                            oilIntervalKm = intervalKm.toIntOrNull() ?: 10000
                        )
                    )
                },
                enabled = brand.isNotBlank() && model.isNotBlank()
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

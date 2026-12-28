package com.example.i18n

val StringsTr = StringsEn.copy(
    navHome = "Ana", navMaintenance = "Bakım", navCatalog = "Katalog", navLog = "Kayıt", navCar = "Aracım",
    greeting = "Hoş geldin", odometerTitle = "Kilometre Sayacı", updateOdometer = "Güncelle", readWithCamera = "Kamerayla Oku",
    statusOverdue = "Gecikmiş", statusDueSoon = "Yaklaştı", statusOk = "İyi", statusSoonShort = "Yakın",
    urgentNow = "Acil bakım", nextDue = "Sıradaki bakım", upcomingMaintenance = "Yaklaşan bakımlar", seeAll = "Tümü",
    logNow = "Kaydet", maintenanceTitle = "Bakım", addItem = "Ekle", allFilter = "Tümü",
    logTitle = "Bakım Geçmişi", monthlySpendingTitle = "Aylık Harcama", editData = "Düzenle",
    modelLabel = "Model", makeLabel = "Marka", yearLabel = "Yıl", plateLabel = "Plaka",
    appearanceTitle = "Görünüm", themeSystem = "Oto", themeLight = "Açık", themeDark = "Koyu",
    languageTitle = "Dil", remindersTitle = "Hatırlatmalar", catalogTitle = "Araç Kataloğu",
    catalogSubtitle = "Tüm marka ve modeller — yakıt, yağ ve fabrika verileri",
    catalogSearchHint = "Marka veya model ara", catalogApplyToCar = "Aracıma uygula",
    specFuel = "Yakıt", specOilViscosity = "Yağ viskozitesi", specOilStandard = "Yağ standardı", specOilCapacity = "Yağ kapasitesi",
    specCoolant = "Antifriz", specBrakeFluid = "Fren hidroliği", specPower = "Güç", specTorque = "Tork",
    specTransmission = "Şanzıman", specTirePressure = "Lastik basıncı", save = "Kaydet", cancel = "İptal",
    delete = "Sil", close = "Kapat", everyKmFormat = "Her %s km",
    remainingKmFormat = "%s km kaldı", overdueKmFormat = "%s km geçti",
    defaultItemNames = mapOf(
        "oil" to "Motor Yağı", "filter" to "Yağ Filtresi", "air" to "Hava Filtresi", "spark" to "Bujiler",
        "brake" to "Fren Balatası", "coolant" to "Soğutma Sıvısı", "tire" to "Lastikler", "battery" to "Akü", "license" to "Ruhsat"
    )
)

val StringsRu = StringsEn.copy(
    navHome = "Главная", navMaintenance = "ТО", navCatalog = "Каталог", navLog = "Журнал", navCar = "Авто",
    greeting = "Добро пожаловать", odometerTitle = "Пробег", updateOdometer = "Обновить", readWithCamera = "Сканировать",
    statusOverdue = "Просрочено", statusDueSoon = "Скоро", statusOk = "Норма", statusSoonShort = "Скоро",
    urgentNow = "Требуется срочно", nextDue = "Ближайшее ТО", upcomingMaintenance = "Предстоящее ТО", seeAll = "Все",
    logNow = "Записать", maintenanceTitle = "Обслуживание", addItem = "Добавить", allFilter = "Все",
    logTitle = "История ТО", monthlySpendingTitle = "Расходы по месяцам", editData = "Изменить",
    modelLabel = "Модель", makeLabel = "Марка", yearLabel = "Год", plateLabel = "Номер",
    appearanceTitle = "Тема", themeSystem = "Авто", themeLight = "Светлая", themeDark = "Тёмная",
    languageTitle = "Язык", remindersTitle = "Напоминания", catalogTitle = "Каталог Авто",
    catalogSubtitle = "Марки и модели — топливо, масло и характеристики",
    catalogSearchHint = "Поиск марки или модели", catalogApplyToCar = "Применить к авто",
    specFuel = "Топливо", specOilViscosity = "Вязкость масла", specOilStandard = "Допуск масла", specOilCapacity = "Объём масла",
    specCoolant = "Антифриз", specBrakeFluid = "Торм. жидкость", specPower = "Мощность", specTorque = "Крут. момент",
    specTransmission = "КПП", specTirePressure = "Давление шин", save = "Сохранить", cancel = "Отмена",
    delete = "Удалить", close = "Закрыть", everyKmFormat = "Каждые %s км",
    remainingKmFormat = "Осталось %s км", overdueKmFormat = "Просрочено %s км",
    defaultItemNames = mapOf(
        "oil" to "Моторное масло", "filter" to "Масляный фильтр", "air" to "Воздушный фильтр", "spark" to "Свечи",
        "brake" to "Тормозные колодки", "coolant" to "Антифриз", "tire" to "Шины", "battery" to "Аккумулятор", "license" to "Регистрация"
    )
)

val StringsHi = StringsEn.copy(
    navHome = "होम", navMaintenance = "सर्विस", navCatalog = "कैटलॉग", navLog = "रिकॉर्ड", navCar = "मेरी कार",
    greeting = "नमस्ते", odometerTitle = "ओडोमीटर", updateOdometer = "अपडेट", readWithCamera = "कैमरा स्कैन",
    statusOverdue = "देर", statusDueSoon = "जल्द", statusOk = "ठीक", catalogTitle = "कार कैटलॉग",
    catalogSubtitle = "सभी ब्रांड व मॉडल — ईंधन, इंजन ऑयल और स्पेक्स",
    catalogApplyToCar = "मेरी कार पर लागू करें", languageTitle = "भाषा", remindersTitle = "रिमाइंडर",
    appearanceTitle = "थीम", themeSystem = "ऑटो", themeLight = "लाइट", themeDark = "डार्क",
    save = "सेव करें", cancel = "रद्द करें", delete = "हटाएँ", close = "बंद करें",
    specFuel = "ईंधन", specOilViscosity = "ऑयल ग्रेड", specOilCapacity = "ऑयल क्षमता",
    defaultItemNames = mapOf(
        "oil" to "इंजन ऑयल", "filter" to "ऑयल फ़िल्टर", "air" to "एयर फ़िल्टर", "spark" to "स्पार्क प्लग",
        "brake" to "ब्रेक पैड", "coolant" to "कूलेंट", "tire" to "टायर", "battery" to "बैटरी", "license" to "लाइसेंस नवीनीकरण"
    )
)

val StringsZh = StringsEn.copy(
    navHome = "首页", navMaintenance = "保养", navCatalog = "车型库", navLog = "记录", navCar = "我的车",
    greeting = "欢迎回来", odometerTitle = "里程表", updateOdometer = "更新", readWithCamera = "拍照识别",
    statusOverdue = "已逾期", statusDueSoon = "即将到期", statusOk = "正常", statusSoonShort = "临近",
    urgentNow = "急需保养", nextDue = "最近保养", upcomingMaintenance = "即将保养", seeAll = "全部",
    logNow = "立即记录", maintenanceTitle = "保养项目", addItem = "添加", allFilter = "全部",
    logTitle = "保养记录", monthlySpendingTitle = "月度开销", editData = "编辑",
    modelLabel = "车型", makeLabel = "品牌", yearLabel = "年份", plateLabel = "车牌",
    appearanceTitle = "外观", themeSystem = "跟随系统", themeLight = "浅色", themeDark = "深色",
    languageTitle = "语言", remindersTitle = "保养提醒", catalogTitle = "全球车型目录",
    catalogSubtitle = "全品牌车型 — 燃油标号、机油规格与原厂参数",
    catalogSearchHint = "搜索品牌或车型", catalogApplyToCar = "应用到我的车并同步周期",
    specFuel = "燃油/能源", specOilViscosity = "机油粘度", specOilStandard = "机油认证", specOilCapacity = "机油容量",
    specCoolant = "防冻液", specBrakeFluid = "刹车油", specPower = "功率", specTorque = "扭矩",
    specTransmission = "变速箱", specTirePressure = "胎压", save = "保存", cancel = "取消",
    delete = "删除", close = "关闭", everyKmFormat = "每 %s 公里",
    remainingKmFormat = "剩余 %s 公里", overdueKmFormat = "超出 %s 公里",
    months = listOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"),
    defaultItemNames = mapOf(
        "oil" to "机油", "filter" to "机油滤芯", "air" to "空气滤芯", "spark" to "火花塞",
        "brake" to "刹车片", "coolant" to "冷却液", "tire" to "轮胎", "battery" to "蓄电池", "license" to "年检续证"
    )
)

val StringsJa = StringsEn.copy(
    navHome = "ホーム", navMaintenance = "整備", navCatalog = "カタログ", navLog = "履歴", navCar = "愛車",
    greeting = "おかえりなさい", odometerTitle = "オドメーター", updateOdometer = "更新", readWithCamera = "カメラ読取",
    statusOverdue = "期限超過", statusDueSoon = "まもなく", statusOk = "良好", statusSoonShort = "近し",
    urgentNow = "至急対応", nextDue = "次回の整備", upcomingMaintenance = "今後の整備", seeAll = "すべて",
    logNow = "記録する", maintenanceTitle = "メンテナンス", addItem = "追加", allFilter = "すべて",
    logTitle = "整備履歴", monthlySpendingTitle = "月別費用", editData = "編集",
    modelLabel = "モデル", makeLabel = "メーカー", yearLabel = "年式", plateLabel = "ナンバー",
    appearanceTitle = "テーマ", themeSystem = "自動", themeLight = "ライト", themeDark = "ダーク",
    languageTitle = "言語", remindersTitle = "リマインダー", catalogTitle = "世界車種カタログ",
    catalogSubtitle = "主要メーカー・車種 — 指定燃料・オイル規格・諸元",
    catalogSearchHint = "メーカー・車種を検索", catalogApplyToCar = "愛車に適用して周期を設定",
    specFuel = "燃料", specOilViscosity = "オイル粘度", specOilStandard = "オイル規格", specOilCapacity = "オイル量",
    specCoolant = "冷却水", specBrakeFluid = "ブレーキ液", specPower = "出力", specTorque = "トルク",
    specTransmission = "変速機", specTirePressure = "空気圧", save = "保存", cancel = "キャンセル",
    delete = "削除", close = "閉じる", everyKmFormat = "%s km毎",
    remainingKmFormat = "残り %s km", overdueKmFormat = "%s km超過",
    months = listOf("1月", "2月", "3月", "4月", "5月", "6月", "7月", "8月", "9月", "10月", "11月", "12月"),
    defaultItemNames = mapOf(
        "oil" to "エンジンオイル", "filter" to "オイルフィルター", "air" to "エアフィルター", "spark" to "スパークプラグ",
        "brake" to "ブレーキパッド", "coolant" to "冷却水", "tire" to "タイヤ", "battery" to "バッテリー", "license" to "車検・更新"
    )
)

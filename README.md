# FinTrack KMP

Тот же минималистичный трекер денег FinTrack, но на **Kotlin Multiplatform + Compose Multiplatform**:
одна общая логика и один UI работают на **Android**, **Windows** и **Linux**.

Старт — с нуля: баланс `0 ₽`, журнал пуст. Демо-набор за 6 месяцев включается кнопкой
«Показать демо», «Начать с нуля» очищает журнал. Состояние сохраняется между запусками:
Android — `SharedPreferences("fintrack_kmp")`, Desktop — `~/.fintrack-kmp/fintrack.state.v1`
(JSON, версия схемы `1`; повреждённые данные игнорируются).

## Что умеет

- **Обзор месяца**: баланс, доходы, расходы, норма сбережений, сравнение с прошлым месяцем;
- **Аналитика**: график доходов и расходов за 6 месяцев, кольцевая диаграмма расходов по
  категориям (топ-6 + «Остальное»), бюджет по правилу 50/30/20, короткие выводы по цифрам;
- **Операции**: добавление дохода/расхода (сумма, категория, дата `ГГГГ-ММ-ДД`, комментарий),
  поиск по категории/комментарию, удаление отдельных операций, переключение месяца;
- валидация форм: сумма `> 0` и `≤ 1 млрд`, существующая категория, корректная дата;
- тёмная «космическая» тема в одной палитре с веб-версией FinTrack и портфолио, белые кнопки;
- общая доменная логика (`FinanceState`, аналитика, формат денег, парсинг суммы) в `commonMain`;
- `expect/actual`: `platformName()`, `todayIso()` и `LocalStore` для Android/Desktop.

## Платформы и запуск

Нужен JDK 17+ (проверено на JDK 21). Для Android — Android SDK с платформой 37.

```bash
# desktop: окно приложения (Linux / Windows / macOS)
./gradlew :composeApp:run

# тесты общей логики на JVM
./gradlew :composeApp:desktopTest

# Android debug APK
./gradlew :composeApp:assembleDebug
# → composeApp/build/outputs/apk/debug/composeApp-debug.apk

# Linux: готовый app-image с рантаймом и .deb-пакет
./gradlew :composeApp:createDistributable :composeApp:packageDeb
# → composeApp/build/compose/binaries/main/app/FinTrack/bin/FinTrack
# → composeApp/build/compose/binaries/main/deb/fintrack_1.0.0_amd64.deb
```

Windows (в PowerShell, JDK 21):

```powershell
.\gradlew.bat :composeApp:desktopTest :composeApp:createDistributable
# → composeApp\build\compose\binaries\main\app\FinTrack\FinTrack.exe
Compress-Archive -Path composeApp\build\compose\binaries\main\app\FinTrack\* `
  -DestinationPath composeApp\build\compose\binaries\main\FinTrack-windows-x64.zip
```

Готовый `FinTrack.exe` запускается без установленного JDK: рантайм лежит рядом в `runtime/`.

> Windows-сборка на локальной Linux-машине не проверялась: её собирает Windows-джоба
> GitHub Actions. Локально проверены `desktopTest`, Android APK, Linux app-image и `.deb`.

## Структура

```
composeApp/
├── build.gradle.kts
└── src/
    ├── commonMain/kotlin/com/fpvboy/fintrack/
    │   ├── Finance.kt      # модели, FinanceState, аналитика, формат, демо, FinanceStore
    │   ├── App.kt          # Compose UI: обзор / операции / аналитика (Material 3, тёмная тема)
    │   └── Platform.kt     # expect platformName / todayIso / LocalStore
    ├── commonTest/kotlin/com/fpvboy/fintrack/FinanceTest.kt   # 8 тестов
    ├── androidMain/        # MainActivity, AndroidManifest, actual (SharedPreferences)
    └── desktopMain/        # Main.kt (Window), actual (файлы в ~/.fintrack-kmp)
```

## Как устроено

- `FinanceState` — неизменяемое состояние: список операций, `isDemo`, `nextId`.
  `add()` валидирует ввод и возвращает новое состояние; `delete()` убирает операцию;
  `clear()` возвращает пустой старт.
- Сводки (`summarize`, `expensesByCategory`, `monthlySeries`, `budgetSplit`, `buildInsights`)
  считаются из списка операций, поэтому баланс и графики всегда согласованы с журналом.
- `FinanceStore` сериализует состояние через `kotlinx.serialization` в `LocalStore`;
  при ошибке чтения/декодирования возвращается пустой `FinanceState`.
- UI вызывает только методы состояния; Android и Desktop отличаются лишь точкой входа
  (`MainActivity` / `Main.kt`) и реализацией `LocalStore`.

### AGP 9 и KMP

В `gradle.properties` включены `android.builtInKotlin=false` и `android.newDsl=false`:
это временный обход несовместимости AGP 9 с `org.jetbrains.kotlin.multiplatform` для
`com.android.application`. Когда приложение переедет на модуль-библиотеку с
`com.android.kotlin.multiplatform.library`, обход можно убрать.

## CI

`.github/workflows/ci.yml` на каждый push и pull request:

- **linux** — `desktopTest`, `assembleDebug`, `packageDeb`; артефакты APK и `.deb`;
- **windows** — `desktopTest`, `createDistributable`; артефакт `FinTrack-windows-x64.zip` с `FinTrack.exe`.

## Ограничения

- Нет редактирования операций (только добавление и удаление).
- Нет синхронизации между устройствами и экспорта данных.
- Нет подписи release-APK: собирается debug-вариант.

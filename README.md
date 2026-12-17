# FinTrack KMP

Тот же минималистичный трекер денег FinTrack, но на **Kotlin Multiplatform + Compose Multiplatform**:
одна общая логика и один UI работают на **Android**, **Windows** и **Linux**.

Старт — с нуля: баланс `0 ₽`, журнал пуст. Демо-набор за месяц включается кнопкой
«Показать демо», «Начать с нуля» очищает журнал. Данные пока живут в памяти процесса —
синхронизации и постоянного хранилища в этой версии нет.

## Что умеет

- доходы и расходы: сумма, комментарий, категория по умолчанию;
- баланс, итоги доходов и расходов заново считаются из списка операций;
- пустое состояние с нулём на старте и демо-данные по кнопке;
- тёмная «космическая» тема в одной палитре с веб-версией FinTrack и портфолио;
- общая доменная логика (`FinanceState`, формат денег, парсинг суммы) в `commonMain`;
- `expect/actual` для имени платформы (`Android` / `Desktop JVM`).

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
    │   ├── Finance.kt      # FinanceState, Transaction, demo(), formatRubles, parseAmount
    │   ├── App.kt          # Compose UI (Material 3, тёмная тема)
    │   └── Platform.kt     # expect fun platformName()
    ├── commonTest/kotlin/com/fpvboy/fintrack/FinanceTest.kt
    ├── androidMain/        # MainActivity + AndroidManifest + actual platformName
    └── desktopMain/        # Window + actual platformName
```

## Как устроено

- `FinanceState` — неизменяемое состояние: список операций и `nextId`. `balance =
  income - expense`, суммы считаются из операций, а не хранятся отдельно.
- `add()` валидирует сумму (`> 0`), пустой комментарий заменяет категорией.
- Демо — тот же `add()` с фиксированным набором операций; старт и `clear()` возвращают
  пустой `FinanceState()`.
- UI вызывает только методы состояния; Android и Desktop отличаются лишь точкой входа
  (`MainActivity` / `Main.kt`).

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

- Нет сохранения между запусками, редактирования и удаления отдельных операций.
- Нет графиков и аналитики 50/30/20 — это есть в веб-версии FinTrack.
- Нет подписи release-APK: собирается debug-вариант.

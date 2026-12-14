# My Personal Finances (شؤوني المالية) — Complete Application Documentation

> **Offline-First Multi-Currency Personal Finance Manager for Android**  
> Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **Jetpack DataStore**, and **Dagger Hilt**.

---

## Table of Contents
1. [Product Overview & Identity](#1-product-overview--identity)
2. [Tech Stack, Build Configuration & Dependencies](#2-tech-stack-build-configuration--dependencies)
3. [Project Structure & Modular Package Layout](#3-project-structure--modular-package-layout)
4. [Architecture & Reactive Data Flow](#4-architecture--reactive-data-flow)
5. [Database Schema (Room v7) & Preferences (DataStore)](#5-database-schema-room-v7--preferences-datastore)
6. [Financial Calculations, Currency Exchange & Validation Rules](#6-financial-calculations-currency-exchange--validation-rules)
7. [Localization, RTL/LTR Mirroring & Number Formatting](#7-localization-rtlltr-mirroring--number-formatting)
8. [Design System, Neumorphism, Adaptive Layouts & Visual Assets](#8-design-system-neumorphism-adaptive-layouts--visual-assets)
9. [Feature Modules & Screen Reference](#9-feature-modules--screen-reference)
10. [Navigation Graph & Adaptive Shell](#10-navigation-graph--adaptive-shell)
11. [Device Integrations, FileProvider & Privacy](#11-device-integrations-fileprovider--privacy)
12. [Testing & Verification](#12-testing--verification)

---

## 1. Product Overview & Identity

**My Personal Finances** (Arabic: **شؤوني المالية**) is an offline-first, bilingual (English / Arabic) Android application for managing personal cash flow, multi-currency wallets, currency exchanges, categorized income and expenses, receipt attachments, and debts/loans with installment histories.

### Core Identity & Privacy Principles
- **Localized App Names:**
  - English (`app/src/main/res/values/strings.xml`): `My Personal Finances`
  - Arabic (`app/src/main/res/values-ar/strings.xml`): `شؤوني المالية`
- **100% Offline-First:** All financial data lives locally in SQLite (`shouny_finance.db`) and Jetpack DataStore (`user_preferences`). No network requests, cloud sync, or third-party analytics run in the active application.
- **Zero Dangerous Permissions:** Does not declare `CAMERA`, `READ_CONTACTS`, or external storage permissions (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES`). Receipt photos, wallet icons, and contact names use zero-permission Android system pickers and temporary `FileProvider` URI grants.
- **Zero Financial Assumptions:** Does not pre-select a default currency or assume bank/digital wallet names. Primary and secondary currencies are chosen explicitly by the user during the 4-step Onboarding flow or in Settings.

---

## 2. Tech Stack, Build Configuration & Dependencies

### Build Configuration (`app/build.gradle.kts` & `settings.gradle.kts`)
| Property | Value |
| :--- | :--- |
| **Root Project Name** | `ShounyFinance` |
| **Namespace** | `com.example` |
| **Application ID** | `com.aistudio.finance.shounym` |
| **Compile SDK** | `36` (`minorApiLevel = 1`) |
| **Target SDK** | `36` |
| **Min SDK** | `24` (Android 7.0) |
| **Version** | `versionCode = 4`, `versionName = "4.0"` |
| **Java Target** | `JavaVersion.VERSION_11` |
| **Compose & BuildConfig** | Enabled (`compose = true`, `buildConfig = true`) |
| **Unit Tests** | `isIncludeAndroidResources = true` (Robolectric support) |
| **Release Build** | R8 shrinking/obfuscation and resource shrinking enabled (`isMinifyEnabled = true`, `isShrinkResources = true`); app-specific keep rules in `app/proguard-rules.pro` (persisted enums, `@Serializable` navigation routes). Keep each release's `mapping.txt` to de-obfuscate crash reports. |

### Active Dependencies (`gradle/libs.versions.toml`)
| Category | Library / Plugin | Version |
| :--- | :--- | :--- |
| **Toolchain** | AGP `9.1.1`, Kotlin `2.4.21`, KSP | `2.3.14` |
| **UI & Compose** | Compose BOM (`material3`, `ui`, `ui-graphics`, `ui-tooling-preview`) | `2024.09.00` |
| **Icons** | `androidx-compose-material-icons-core` & `-extended` | BOM-managed |
| **Activity & Lifecycle** | `activity-compose` (`1.10.1`), `lifecycle-*` | `2.8.7` |
| **Navigation** | `navigation-compose` (type-safe routes) | `2.8.9` |
| **Dependency Injection** | Dagger Hilt (`hilt-android`, `hilt-compiler`) + `hilt-navigation-compose` | `2.59.2` / `1.2.0` |
| **Persistence** | Room (`room-runtime`, `room-ktx`, KSP `room-compiler`) | `2.7.0` |
| **Preferences** | Jetpack `datastore-preferences` | `1.1.7` |
| **Serialization** | `kotlinx-serialization-json` | `1.8.0` |
| **Concurrency** | `kotlinx-coroutines-android`, `kotlinx-coroutines-core` | `1.10.2` |
| **Media Loading** | `coil-compose` | `2.7.0` |
| **Testing** | JUnit `4.13.2`, Coroutines Test `1.10.2`, Robolectric `4.16.1`, Compose UI Test | — |

*(Optional Firebase, CameraX, Retrofit, OkHttp, Moshi, Accompanist, and Location dependencies remain commented out in `app/build.gradle.kts` to minimize APK size.)*

---

## 3. Project Structure & Modular Package Layout

```text
app/src/main/
├── AndroidManifest.xml                  # FinanceApplication, MainActivity (adjustResize, supportsRtl), FileProvider
├── res/
│   ├── font/
│   │   └── lexend_light_naskh.ttf       # Merged Lexend Light + Noto Naskh Arabic (single font, incl. rial sign U+FDFC)
│   ├── drawable/
│   │   ├── ic_launcher_background.xml   # Custom adaptive icon background
│   │   ├── ic_launcher_foreground.xml   # Custom adaptive icon vector foreground
│   │   ├── ic_saudi_riyal.xml           # Official SAMA Saudi Riyal mark (mapped from U+20C1)
│   │   ├── img_empty_ledger_*.jpg       # Empty ledger artwork
│   │   ├── img_onboarding_welcome_*.jpg # Onboarding step 1 illustration
│   │   └── img_onboarding_wallets_*.jpg # Onboarding step 4 illustration
│   ├── mipmap-*/                        # Multi-density launcher PNGs + anydpi-v26 adaptive XMLs
│   ├── values/strings.xml               # "My Personal Finances"
│   ├── values-ar/strings.xml            # "شؤوني المالية"
│   └── xml/file_paths.xml               # FileProvider paths (files/receipts/ & cache/receipts/)
└── java/com/example/
    ├── FinanceApplication.kt            # @HiltAndroidApp entry point
    ├── MainActivity.kt                  # Edge-to-edge host, animated RTL/LTR switch, ShounyFinanceTheme
    ├── core/
    │   ├── data/
    │   │   ├── local/
    │   │   │   ├── entity/              # 9 Room entities + FinanceEnums + @Relation models
    │   │   │   ├── dao/                 # CategoryDao, SubcategoryDao, IncomeDao, ExpenseDao, DebtDao, WalletDao
    │   │   │   └── db/                  # FinanceDatabase (v7), FinanceMigrations & FinanceTypeConverters
    │   │   ├── preferences/             # UserPreferences & UserPreferencesRepository (DataStore)
    │   │   └── repository/              # FinanceRepository, OfflineFirstFinanceRepository, WalletBalanceCalculator
    │   ├── di/                          # DatabaseModule (Room, DAOs, DataStore) & RepositoryModule
    │   ├── designsystem/                # Theme, Color, Type, AdaptiveLayout, AdaptiveFormComponents,
    │   │                                # NeumorphicModifiers, NeumorphicComponents, SharedFinanceComponents,
    │   │                                # CategoryIconRegistry, SymbolAwareText, ContactPickerHelper,
    │   │                                # WalletImageColorExtractor
    │   └── i18n/                        # AppStrings (EN/AR), CurrencyCatalog, LocaleNumberFormatter, InputLimits
    ├── feature/
    │   ├── dashboard/                   # DashboardViewModel & DashboardScreen
    │   ├── transactions/                # TransactionsViewModel, TransactionsScreen,
    │   │                                # AddEditIncomeScreen, AddEditExpenseScreen
    │   ├── wallets/                     # WalletsViewModel, WalletsScreen,
    │   │                                # AddEditWalletScreen, WalletTransferScreen
    │   ├── debts/                       # DebtsViewModel, DebtsScreen, AddEditDebtScreen
    │   └── settings/                    # AppShellViewModel, OnboardingScreen, OnboardingSteps,
    │                                    # SettingsScreen, AddEditCategoryScreen, CurrencyPickerSheet
    └── navigation/
        └── FinanceNavigation.kt         # @Serializable routes & FinanceAppShell (Bar/Rail/FABs)
```

---

## 4. Architecture & Reactive Data Flow

The application implements **MVVM + Repository Pattern (Clean Offline-First Architecture)** with unidirectional data flow:

1. **UI Layer (Jetpack Compose):** Screens observe immutable `StateFlow<*UiState>` via `collectAsStateWithLifecycle()`. User interactions dispatch sealed `UiEvent` intents (e.g., `TransactionsUiEvent.SaveExpense`) to `@HiltViewModel` instances. One-shot feedback (snackbars, navigation pops after save) is consumed via `SharedFlow<*UiEffect>`.
2. **ViewModel Layer (`@HiltViewModel`):**
   - `AppShellViewModel`: Global shell state (`UserPreferences`, `categoriesWithSubcategories`, `trashedExpenses`, onboarding completion, category/subcategory CRUD, trash recovery).
   - `DashboardViewModel`: Period-scoped financial summary (`WEEKLY`, `MONTHLY`, `YEARLY`, `ALL_TIME`), period shifting, and active currency inspection.
   - `TransactionsViewModel`: Unified Income + Expense ledger, multi-dimensional filtering (query, type, recurrence, category, currency, date period), daily grouping, wallet balance enforcement, and soft-delete lifecycle.
   - `WalletsViewModel`: Multi-currency wallet balances, platform suggestions derived strictly from user entries, uniqueness enforcement, and wallet movements (`RECEIVE`, `SEND`, `TRANSFER`, `EXCHANGE`).
   - `DebtsViewModel`: `DEBT_OWED` vs `LOAN_RECEIVABLE` tracking, status/currency/search filters, counterparty quick-chips, and installment logging.
3. **Repository Layer (`OfflineFirstFinanceRepository`):** Abstracts all 6 Room DAOs (`FinanceRepository` interface bound in `RepositoryModule`), seeds default bilingual categories idempotently behind a `Mutex`, and computes reactive `DashboardSummary` streams via `combine(...)`.
4. **Persistence Layer (`FinanceDatabase` + `UserPreferencesRepository`):** Room SQLite emits reactive `Flow` updates on every table mutation; DataStore emits reactive `UserPreferences` updates on any appearance, localization, or currency change.

---

## 5. Database Schema (Room v7) & Preferences (DataStore)

### Room Database: `shouny_finance.db` (`FinanceDatabase`, `version = 7`)
`FinanceTypeConverters` serializes `IncomeFrequency`, `DebtType`, `CategoryType`, `WalletType`, and `WalletMovementType` to/from SQLite `TEXT` columns.

**Money storage (v7):** every monetary column is an `INTEGER` count of 1/10,000ths of the currency unit (fixed internal scale; columns and Kotlin properties carry an `_e4` / `E4` suffix, e.g. `amount_e4` / `amountE4`; 12.34 is stored as `123400`). Amounts are parsed once from text with `BigDecimal` (`Money.parse`, HALF_UP) and are never converted to floating point, so sums are exact. The user's "decimal places" setting only affects display. `exchange_rate` is a ratio, not money, and stays `REAL`. Version 7 changed the column types and names; `FinanceMigrations.MIGRATION_6_7` rebuilds the six affected tables and converts every amount with `CAST(ROUND(value * 10000) AS INTEGER)`, keeping all rows. The app no longer wipes the database on a version change: only databases older than version 5 are recreated, and a missing migration for any later version fails loudly instead of deleting records. Every future schema change must add a migration to `FinanceMigrations` (migrations are frozen history; never edit a shipped one). Room exports its schema to `app/schemas/` (`room.schemaLocation` in `app/build.gradle.kts`); commit those JSON files. `FinanceMigrationTest` builds a version 6 database, runs the migrations and lets Room validate the result.

| Table | Entity Class | Key Columns | Indices / Relations / Lifecycle |
| :--- | :--- | :--- | :--- |
| **`incomes`** | `IncomeEntity` | `id`, `title`, `amount_e4`, `currency_iso`, `source_name`, `category_id`, `subcategory_id`, `wallet_id`, `transaction_id`, `is_recurring`, `frequency`, `date_epoch_millis`, `notes`, `created_at` | Indexed on `date_epoch_millis`, `is_recurring`, `category_id`, `subcategory_id`, `wallet_id`. |
| **`expenses`** | `ExpenseEntity` | `id`, `title`, `amount_e4`, `currency_iso`, `category_id`, `subcategory_id`, `wallet_id`, `transaction_id`, `date_epoch_millis`, `receipt_uri`, `notes`, `is_deleted`, `deleted_at`, `created_at` | Indexed on `(is_deleted, date_epoch_millis)`, `category_id`, `subcategory_id`, `wallet_id`. Supports **Soft Delete** (`is_deleted = 1`), **Restore**, and **Hard Delete**. |
| **`categories`** | `CategoryEntity` | `id`, `name_en`, `name_ar`, `icon_key`, `color_hex`, `type` (`EXPENSE` \| `INCOME`), `is_default`, `created_at` | Deleting a category via `deleteCategorySafely` reassigns linked expenses/incomes to a fallback category of the same type and clears `subcategory_id` (requires at least 1 category per type). |
| **`subcategories`** | `SubcategoryEntity` | `id`, `category_id`, `name_en`, `name_ar`, `created_at` | `ForeignKey.CASCADE` on `categories.id`; deleting individually clears `subcategory_id` on linked rows. Joined via `CategoryWithSubcategories`. |
| **`wallets`** | `WalletEntity` | `id`, `name`, `wallet_type` (`CASH` \| `BANK_ACCOUNT` \| `DIGITAL_WALLET`), `platform_name`, `color_hex`, `icon_key`, `icon_uri`, `icon_hash`, `notes`, `created_at` | Indexed on `wallet_type`. Stores SHA-256 `icon_hash` for duplicate-icon detection. `deleteWalletSafely` unlinks ledger items and removes balances & transfers. |
| **`wallet_balances`** | `WalletBalanceEntity` | `id`, `wallet_id`, `currency_iso`, `initial_balance_e4` | Unique composite index on `(wallet_id, currency_iso)`. Stores starting balances for primary and secondary currencies per wallet. |
| **`wallet_transfers`** | `WalletTransferEntity` | `id`, `wallet_id`, `destination_wallet_id`, `movement_type` (`RECEIVE` \| `SEND` \| `TRANSFER` \| `EXCHANGE`), `amount_e4`, `currency_iso`, `target_currency_iso`, `target_amount_e4`, `exchange_rate`, `platform_name`, `counterparty_name`, `transaction_id`, `date_epoch_millis`, `notes`, `created_at` | Indexed on `wallet_id`, `destination_wallet_id`, `date_epoch_millis`. `MIGRATION_5_6` added `target_currency_iso`, `target_amount`, and `exchange_rate`; version 7 renamed `target_amount` to `target_amount_e4` (integer minor units, converted by `MIGRATION_6_7`). |
| **`debts`** | `DebtEntity` | `id`, `counterparty_name`, `type` (`DEBT_OWED` \| `LOAN_RECEIVABLE`), `principal_amount_e4`, `remaining_amount_e4`, `currency_iso`, `due_date_epoch_millis`, `notes`, `is_settled`, `created_at` | Indexed on `(type, is_settled)` and `due_date_epoch_millis`. |
| **`debt_installments`** | `DebtInstallmentEntity` | `id`, `debt_id`, `payment_amount_e4`, `paid_at_epoch_millis`, `note` | `ForeignKey.CASCADE` on `debts.id`. Logged atomically with `remaining_amount_e4` / `is_settled` updates inside `DebtDao.recordInstallmentTransaction`. |

### Default Seeded Categories (`OfflineFirstFinanceRepository`)
Seeded automatically once when `categories` is empty:
- **8 Expense Categories:** Food & Dining (Groceries, Restaurants, Coffee), Housing (Rent, Maintenance), Transport (Fuel, Ride-Hailing), Utilities (Electricity, Internet & Phone), Health (Pharmacy, Clinic), Shopping (Clothing, Electronics), Leisure (Travel, Subscriptions), Other Expenses (Miscellaneous).
- **5 Income Categories:** Salary (Base Salary, Bonus), Freelance (Consulting, Projects), Business (Sales, Services), Investments (Dividends, Real Estate), Gifts & Grants (Gift, Refund).

### User Preferences (`user_preferences` DataStore)
| Key / Field | Type | Default | Notes |
| :--- | :--- | :--- | :--- |
| `language` | `AppLanguage` | `ARABIC` | `ENGLISH` (`en`, LTR) or `ARABIC` (`ar`, RTL) |
| `digitStyle` | `DigitStyle` | `LATIN` | `LATIN` (`0-9`) or `LOCALE_ARABIC` (`٠-٩`), independent of UI language |
| `decimalPlaces` | `Int` | `0` | Clamped strictly to `{0, 1, 2}` |
| `groupingEnabled` | `Boolean` | `true` | Toggles `,` thousands grouping |
| `currencySymbolPosition` | `HorizontalPlacement` | `LEFT` | Symbol to the `LEFT` or `RIGHT` of amount |
| `signPosition` | `HorizontalPlacement` | `LEFT` | `+`/`-` sign to the `LEFT` or `RIGHT` of amount |
| `themePreference` | `ThemePreference` | `SYSTEM` | `SYSTEM`, `LIGHT`, or `DARK` |
| `primaryCurrencyIso` | `String` | `""` | Unconfigured until chosen in Onboarding/Settings |
| `secondaryCurrencyIsos` | `List<String>` | `emptyList()` | Multi-currency support (deduplicated, excludes primary) |
| `firstDayOfWeek` | `FirstDayOfWeek` | `SATURDAY` | `SATURDAY`, `SUNDAY`, or `MONDAY` |
| `isOnboardingCompleted` | `Boolean` | `false` | Gates `OnboardingScreen` vs main `FinanceAppShell` |

---

## 6. Financial Calculations, Currency Exchange & Validation Rules

### Multi-Currency Wallet Math (`WalletBalanceCalculator`)
For each wallet $w$ and currency ISO $c$:
$$\text{TotalIn}(w, c) = \sum \text{Incomes}(w, c) + \sum \text{Receive}(w, c) + \sum \text{TransferIn}(\text{dest}=w, c) + \sum \text{ExchangeIn}(\text{destOrSource}=w, \text{target}=c)$$
$$\text{TotalOut}(w, c) = \sum \text{ActiveExpenses}(w, c) + \sum \text{Send}(w, c) + \sum \text{TransferOut}(\text{src}=w, c) + \sum \text{ExchangeOut}(\text{src}=w, \text{srcCurr}=c)$$
$$\text{Balance}(w, c) = \text{InitialBalance}(w, c) + \text{TotalIn}(w, c) - \text{TotalOut}(w, c)$$

- **Currency Exchange (`WalletMovementType.EXCHANGE`):** Supports both **same-wallet** (`destinationWalletId == null`) and **cross-wallet** (`destinationWalletId != walletId`) conversions. Deducts `amount` in `currencyIso` from source wallet `walletId` and credits `targetAmountE4` (`Money.convert(amountE4, exchangeRate)`, rounded HALF_UP) in `targetCurrencyIso` to `destinationWalletId ?: walletId`.
- **Available Cash per Currency:** Sum of all wallets' `initialBalanceE4 + incomes + RECEIVE + EXCHANGE(in) - activeExpenses - SEND - EXCHANGE(out)`. Same-currency `TRANSFER` movements net to `0` globally.

### Dashboard Aggregates (`OfflineFirstFinanceRepository`)
Per active currency $c$:
- **Net Worth:** $\text{AvailableCash}(c) + \text{ActiveLoansReceivable}(c) - \text{ActiveDebtsOwed}(c)$
- **Period Cash Flow:** $\text{PeriodIncome}(c) - \text{PeriodExpenses}(c)$ within `[startMillis, endMillis]`
- **Debt-to-Income (DTI) Ratio:** $\text{DebtsOwed}(c) / \max(\text{AllInflows}(c), \text{PeriodIncome}(c))$
- **Top Expense Categories:** Top 4 expense categories in the active period and currency sorted by spend amount.

### Input Limits & Business Validation
- **Amount ceiling:** a single entry may not exceed 100 billion currency units (`Money.MAX_ENTRY_E4`), which keeps sums far from `Long` overflow. `InputLimits.sanitizeClampedAmountInput` clamps typed text to this ceiling or to a caller-provided `maxAmountE4` (e.g. wallet balance).
- **Text Bounds (`InputLimits`):** Titles, Wallet/Category/Counterparty names, Platform names, and Transaction Reference IDs are capped at **99 characters** (`MAX_TITLE_OR_NAME_LENGTH`); Notes are capped at **999 characters** (`MAX_NOTES_LENGTH`); Amount inputs are capped at **15 characters** (`MAX_AMOUNT_CHARS`).
- **Required Field Indicators:** Required form sections display an asterisk (`*`) paired with a `RequiredFieldsLegend` caption (`* Required field`).
- **Mandatory Wallet Association:** Every Income and Expense must belong to a Wallet. If no wallet exists, entry forms prompt the user with a inline CTA to create one (`AddEditWalletRoute`).
- **Expense Balance Enforcement:** Users cannot record an expense if the selected wallet's balance in the chosen currency is `<= 0.0`, and expense input is clamped/validated not to exceed available balance (including crediting back the prior amount when editing an existing expense).
- **Transfer & Exchange Guards:** `TRANSFER` requires a different destination wallet; `EXCHANGE` requires `targetCurrencyIso != currencyIso` and positive `exchangeRate` & `targetAmount`; `SEND`, `TRANSFER`, and `EXCHANGE` block overdrafts against the source wallet's currency balance; `SEND` requires either a platform or counterparty name.
- **Strict Uniqueness Rules:**
  - **Categories (`AppShellViewModel.saveCategory`):** No two categories may share the same English or Arabic name, `iconKey`, or `colorHex`.
  - **Wallets (`WalletsViewModel.saveWallet`):** No two wallets may share the same name, `colorHex`, or image icon (`iconUri` / SHA-256 `iconHash`). In-use colors/icons render dimmed with a block badge and are non-clickable.
- **Debt Edit Integrity (`DebtsViewModel.saveDebt`):** Updating a debt's `principalAmount` preserves previously paid amounts (`remaining = max(0, newPrincipal - alreadyPaid)`) and updates `isSettled`.

---

## 7. Localization, RTL/LTR Mirroring & Number Formatting

- **Runtime Bilingual Switching (`MainActivity` & `AppStrings`):** `LocalAppStrings` provides complete `EnglishStrings` and `ArabicStrings` translations (including nested `ExchangeStrings` for exchange terminology). Language switches animate smoothly (`contentAlpha` 1 -> 0.08 -> 1 + spring `contentScale` 0.975 -> 1) and dynamically flip `LocalLayoutDirection` (`LayoutDirection.Rtl` for Arabic, `LayoutDirection.Ltr` for English).
- **Number Formatting Independence (`LocaleNumberFormatter`):**
  - Digit style (`LATIN` vs `LOCALE_ARABIC`), decimal places (`0`, `1`, `2`), thousands grouping (`,`), currency symbol side (`LEFT`/`RIGHT`), and `+`/`-` sign side (`LEFT`/`RIGHT`) remain **invariant across language switches**.
  - Formatted currency strings are wrapped in Unicode Bidi isolate markers (`\u2066...\u2069`) so RTL sentences never reorder symbols or negative signs.
  - Amount text fields apply `AmountVisualTransformation` so live `,` thousands grouping and digit styles render smoothly while typing, while `sanitizeExchangeRateInput(maxDecimals = 6)` allows up to 6 fractional digits for FX rates even when currency `decimalPlaces` is `0`.
- **World Currency Catalog (`CurrencyCatalog`) & Official Saudi Riyal Mark:**
  - Alphabetically sorted catalog of 150+ ISO 4217 currencies with flag emojis, symbols, and English/Arabic names.
  - Saudi Riyal (`SAR`) maps to Unicode `U+20C1` (`SAUDI_RIYAL_UNICODE`); `SymbolAwareText` automatically substitutes `U+20C1` with an inline, font-scaled, color-tinted `R.drawable.ic_saudi_riyal` vector glyph.

---

## 8. Design System, Neumorphism, Adaptive Layouts & Visual Assets

### Cool Slate Neumorphic Theme (`Color.kt` & `Theme.kt`)
All 16 `NeumorphicColors` tokens animate over `420ms` (`FastOutSlowInEasing`) when switching between Light and Dark modes:
- **Light Mode:** Background `#E6ECF2`, Surface `#EBF0F5`, Elevated `#F0F4F8`, Recessed `#DDE5EE`, Light Shadow `#D9FFFFFF`, Dark Shadow `#C2CCD7`, Emerald `#10B981` (inflow), Coral `#F43F5E` (outflow), Blue/SlateAccent `#3B82F6` (navigation, FABs, primary UI actions).
- **Dark Mode:** Background `#1E242D`, Surface `#232A34`, Elevated `#28303C`, Recessed `#191F27`, Light Shadow `#2E3846`, Dark Shadow `#11151B`, Emerald `#34D399`, Coral `#FB7185`, Blue `#60A5FA`.

### Tactile Neumorphic Primitives (`NeumorphicModifiers.kt`, `NeumorphicComponents.kt`)
- **`Modifier.softDropShadow`:** Dual native `Canvas` `BlurMaskFilter` drop shadows (top-left light highlight + bottom-right cast shadow), automatically mirrored along the X-axis in RTL layouts.
- **`Modifier.softInnerShadow`:** Clipped `EVEN_ODD` inverted cutout paths creating recessed cavities for text fields, amount inputs, and progress tracks.
- **Typography (`Type.kt`):** Single bundled `lexend_light_naskh.ttf` (Lexend Light merged with Noto Naskh Arabic Regular) used for both Latin and Arabic text; no runtime fallback chain.
- **Adaptive Breakpoints (`AdaptiveLayout.kt` & `AdaptiveFormComponents.kt`):**
  - `COMPACT` (`< 600.dp`): Bottom `NavigationBar`, single-column scrollable forms (`maxWidth = 620.dp`).
  - `MEDIUM` (`600.dp..839.dp`): Side `NavigationRail`, centered content (`maxWidth = 760.dp`).
  - `EXPANDED` (`>= 840.dp`): Side `NavigationRail`, two-column `DashboardScreen`, two-pane **List-Detail** layouts on `TransactionsScreen`, `WalletsScreen`, and `DebtsScreen`, and `AdaptiveFormBody` side-by-side (`1060.dp`) dual scrollable panes on all Add/Edit screens and `SettingsScreen`.

### Wallet Color Extraction (`WalletImageColorExtractor.kt`)
When a user chooses an image for a wallet icon, pure-Kotlin 4-bit quantized RGB pixel clustering downsamples the bitmap (72px max), de-weights near-white/near-black backgrounds, boosts saturated tones, enforces contrast-safe luminance (`ensureContrastSafeAccent`), enforces minimum RGB distance (`>= 56.0`), and auto-picks an unused color (`pickBestUniqueColor`) so no two wallets collide.

### Custom Launcher Icon
Adaptive launcher icon defined via `res/mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml` using `ic_launcher_background.xml` and `ic_launcher_foreground.xml` alongside full `mdpi`–`xxxhdpi` PNG assets.

---

## 9. Feature Modules & Screen Reference

### 1. Onboarding (`OnboardingScreen.kt` & `OnboardingSteps.kt`)
4-step animated wizard gated prior to main navigation until `isOnboardingCompleted && isCurrencyConfigured`:
1. **Welcome, Language & Theme:** Live language (AR/EN) & theme (System/Light/Dark) switching.
2. **Currencies:** Mandatory **Primary Currency** + optional **Secondary Currencies** searchable from `CurrencyCatalog`.
3. **Number Formatting & Calendar:** Digit style, decimal places (`0`/`1`/`2`), grouping toggle, symbol placement (`L`/`R`), sign placement (`L`/`R`), and First Day of Week (`Sat`/`Sun`/`Mon`) with live preview card.
4. **First Wallet (or Skip):** Create an initial Cash/Bank/Digital wallet with custom image icon & auto-extracted accent color, and per-currency starting balances.

### 2. Overview / Dashboard (`DashboardScreen.kt`)
- App bar with **Settings** action button (`onOpenSettings`).
- **Time Period Navigator:** Switch between `WEEKLY`, `MONTHLY`, `YEARLY`, and `ALL_TIME` and step backward/forward (`ShiftPeriod`).
- **Currency Switcher:** Inspect metrics in primary or any secondary currency.
- **Cards:** Net Worth hero card (with Cash vs Receivable vs Owed breakdown), Period Income & Expense summary cards, Debt-to-Income Ratio progress card, **Wallets Summary Card** (with shortcut to Wallets tab), Secondary Currencies Net Worth pills, and Top 4 Expense Categories share bars.

### 3. Ledger (`TransactionsScreen.kt`, `AddEditIncomeScreen.kt`, `AddEditExpenseScreen.kt`)
- **Pinned Search App Bar** (loses focus on tap outside or navigation change) + Settings button.
- **Filters:** Type (`All`, `Income`, `Expense`), Income recurrence (`All`, `Recurring`, `One-Time`), Period (`Weekly`, `Monthly`, `Yearly`, `All Time`), Category pills, and Currency pills.
- **Same-Day Grouped Cards:** Groups incomes and expenses by calendar day (`startOfDayMillis`) with per-currency daily net totals.
- **Long-Press Context Menu:** Long-pressing any row opens `DropdownMenu` with **Edit**, divider, and **Delete** (expenses soft-delete into Trash with Undo snackbar; incomes delete directly). Clicking an item on compact screens opens detail/edit; on expanded screens updates the List-Detail inspector pane (showing receipt previews, wallet badge, transaction ID, and notes).
- **Add/Edit Income & Expense Forms:** Amount + Currency row at top; Title paired beside Wallet dropdown selector; Notes positioned directly beneath Title + Wallet; Date & Time pickers (preserving date when editing time and vice versa); Category + Subcategory pills; conditional `Transaction Reference ID` input whenever the selected wallet is `BANK_ACCOUNT` or `DIGITAL_WALLET`; Receipt attachment via Gallery Photo Picker (`PickVisualMedia`) or Camera capture (`TakePicture`) for expenses.

### 4. Wallets (`WalletsScreen.kt`, `AddEditWalletScreen.kt`, `WalletTransferScreen.kt`)
- Manage **Cash**, **Bank Account**, and **Digital Wallet** accounts, each holding balances across all configured primary & secondary currencies.
- **Add/Edit Wallet:** Wallet Type segmented selector, Wallet Name beside Platform/Bank field (populated solely from user's own previous platform entries — no assumed bank names), Notes under Name, multi-currency initial balance inputs, mandatory user-chosen image icon (`PickVisualMedia`, persisted internally under `files/wallet_icons/` with SHA-256 hash), and extracted/preset unique accent color swatches.
- **Wallet Movements (`WalletTransferScreen`):** Unified form supporting **Receive (`+`)**, **Send (`-`)**, **Transfer** (wallet-to-wallet), and **Currency Exchange** (live bidirectional rate & target amount sync, swap source/target currencies, optional destination wallet for cross-wallet conversion, bank/digital transaction ID, contact picker counterparty, date/time, and notes).

### 5. Debts & Loans (`DebtsScreen.kt`, `AddEditDebtScreen.kt`)
- Toggle between **Debts I Owe** (`DEBT_OWED`) and **Loans Owed to Me** (`LOAN_RECEIVABLE`), filter by status (`All`, `Active`, `Settled`) and currency, and search by counterparty/notes.
- Progress cards show remaining vs principal amount, due date, and installment history; tapping **Record Installment** opens an atomic installment modal sheet.
- **Add/Edit Debt Screen:** Amount + Currency at top, Counterparty Name with Android **Contact Picker** button and recent counterparty quick-chips, Due Date picker, and Notes.

### 6. Settings & Categories (`SettingsScreen.kt`, `AddEditCategoryScreen.kt`, `CurrencyPickerSheet.kt`)
- Inline control rows for Language, Digit Style, Decimals (`0`/`1`/`2`), Grouping, Currency Symbol Side, Sign Side, Theme, First Day of Week, Primary Currency & Secondary Currencies (`CurrencyPickerSheet`).
- **Categories Manager:** Split into Expense & Income categories with subcategory chips; tapping Add/Edit opens `AddEditCategoryScreen` to manage bilingual names, unique icon & color swatches, and add/remove subcategories.
- **Trash Recovery Sheet (`TrashRecoverySheet`):** View soft-deleted expenses, restore individual items, hard-delete items, or purge all trash.

---

## 10. Navigation Graph & Adaptive Shell

Managed in `FinanceNavigation.kt` using `@Serializable` type-safe Navigation Compose keys:

| Route Key | Arguments | Destination |
| :--- | :--- | :--- |
| `DashboardRoute` | — | Overview tab (`DashboardScreen`) |
| `TransactionsRoute` | — | Ledger tab (`TransactionsScreen`) |
| `WalletsRoute` | — | Wallets tab (`WalletsScreen`) |
| `DebtsRoute` | — | Debts tab (`DebtsScreen`) |
| `SettingsRoute` | — | Settings hub (`SettingsScreen`) |
| `AddEditIncomeRoute` | `incomeId: Long? = null` | `AddEditIncomeScreen` |
| `AddEditExpenseRoute` | `expenseId: Long? = null` | `AddEditExpenseScreen` |
| `AddEditDebtRoute` | `debtId: Long? = null`, `initialType: String` | `AddEditDebtScreen` |
| `AddEditCategoryRoute` | `categoryId: Long? = null`, `initialType: String` | `AddEditCategoryScreen` |
| `AddEditWalletRoute` | `walletId: Long? = null`, `initialType: String`, `initialPlatform: String` | `AddEditWalletScreen` |
| `WalletTransferRoute` | `walletId: Long? = null`, `initialMovementType: String` | `WalletTransferScreen` |

### Adaptive Navigation Chrome & Context-Aware Blue FABs
- **Navigation Bar / Rail:** `COMPACT` displays a bottom `NavigationBar`; `MEDIUM`/`EXPANDED` displays a side `NavigationRail`, styled with Blue (`slateAccent`) active indicators.
- **Floating Action Buttons (Blue `#3B82F6` / `#60A5FA`):**
  - *Overview & Ledger:* `ExpandableFinanceFab` -> `Add Income` (Emerald) / `Add Expense` (Coral).
  - *Wallets:* `ExpandableWalletsFab` -> `Add Wallet` / `Receive` / `Send` / `Transfer` / `Exchange`.
  - *Debts:* Single circular `add_debt_fab` -> `AddEditDebtRoute`.
- Navigating between destinations automatically collapses expanded FABs, clears text focus, and hides the soft keyboard.

---

## 11. Device Integrations, FileProvider & Privacy

| Feature | Android API Used | Storage / Grant Mechanism | Permission Required |
| :--- | :--- | :--- | :--- |
| **Receipt Gallery Photo** | `ActivityResultContracts.PickVisualMedia` | Persists URI permission / copies into app-private `filesDir/receipts/` | None |
| **Receipt Camera Capture** | `ActivityResultContracts.TakePicture` | Temp `.jpg` URI created via `FileProvider` (`${applicationId}.fileprovider`, `@xml/file_paths`) | None (`TakePicture` delegates to system Camera app) |
| **Wallet Custom Icon** | `ActivityResultContracts.PickVisualMedia` | Copied as `filesDir/wallet_icons/wallet_icon_<sha256>.img` with SHA-256 deduplication | None |
| **Counterparty Selection** | `ActivityResultContracts.PickContact` | `ContactPickerHelper.resolveContactDisplayName` queries `DISPLAY_NAME_PRIMARY` via one-time URI grant | None |

---

## 12. Testing & Verification

Unit tests live in `app/src/test/java/com/example/` and run on the JVM using JUnit 4, `kotlinx-coroutines-test`, and in-memory fake DAOs:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest --tests "com.example.ExampleUnitTest"
```

- `ExampleUnitTest` – formatting, input limits, balances, dashboard math (suites below).
- `MoneyTest` – the `Money` integer minor-unit helpers (parsing, HALF_UP/DOWN rendering, conversion, exact edit-form round trip).
- `FinanceMigrationTest` – opens a hand-built version 6 database through Room with the real migrations (money conversion, row preservation, foreign key cascade, schema validation).
- `ExampleRobolectricTest` – resource lookups under Robolectric; the Arabic app name needs `@Config(qualifiers = "ar")` because the default locale is English.

### Verified Test Suites
- **Number & Bidi Formatting:** Latin vs Arabic-Indic digits, `0`/`1`/`2` decimals, symbol/sign left/right invariance across language switches, `\u2066...\u2069` isolation, and `U+20C1` Saudi Riyal mapping.
- **Date, Time & Periods:** `mergeDateWithExistingTime`, `updateTimeKeepingDate`, `startOfDayMillis`, and `periodBoundsMillis` across `Saturday`/`Sunday`/`Monday` week starts.
- **Input Limits & FX:** `MAX_TITLE_OR_NAME_LENGTH` (99), `MAX_NOTES_LENGTH` (999), balance clamping (`sanitizeClampedAmountInput`), and FX rate sanitization (up to 12 decimals; very small rates keep 6 significant digits).
- **Category & Wallet Integrity:** Unique default Expense/Income category seeding with subcategories, `WalletImageColorExtractor` dominant-color clustering & collision avoidance.
- **Financial Math:** Multi-currency wallet balance arithmetic, `DashboardSummary` Net Worth & DTI computation, and same-wallet / cross-wallet currency exchange reconciliation.

# شؤوني المالية — Architectural Blueprint & End-to-End Data Flow

## 1. Project Folder Structure (Official Android Modular Package Layout)

```text
app/src/main/
├── AndroidManifest.xml                  # Registers FinanceApplication (@HiltAndroidApp) & MainActivity
├── res/
│   ├── font/                            # Bundled Lexend (primary) + Noto Naskh Arabic (fallback) TTFs
│   ├── drawable/                        # Adaptive launcher foreground/background & empty state artwork
│   ├── mipmap-*/                        # Multi-density square & round custom PNG launcher icons
│   ├── values/strings.xml               # Default launcher app_name ("شؤوني المالية")
│   └── values-ar/strings.xml            # Arabic system localization resource
└── java/com/example/
    ├── FinanceApplication.kt            # @HiltAndroidApp root DI entry point
    ├── MainActivity.kt                  # @AndroidEntryPoint, edge-to-edge, RTL/LTR & Locale host
    ├── core/
    │   ├── data/
    │   │   ├── local/
    │   │   │   ├── entity/              # FinanceEnums, CategoryEntity, IncomeEntity, ExpenseEntity, DebtEntity, DebtInstallmentEntity
    │   │   │   ├── dao/                 # CategoryDao, IncomeDao, ExpenseDao, DebtDao (Flow queries + @Transaction)
    │   │   │   └── db/                  # FinanceDatabase & FinanceTypeConverters
    │   │   ├── preferences/             # UserPreferencesRepository (Jetpack DataStore)
    │   │   └── repository/              # FinanceRepository & OfflineFirstFinanceRepository
    │   ├── di/                          # DatabaseModule & RepositoryModule (Dagger Hilt)
    │   ├── designsystem/                # Color, Type, Theme, AdaptiveLayout, CategoryIconRegistry, SymbolAwareText, NeumorphicComponents
    │   └── i18n/                        # AppStrings (EN/AR), CurrencyCatalog (ISO/symbol/flag, U+20C1 SAR) & LocaleNumberFormatter
    ├── feature/
    │   ├── dashboard/                   # DashboardViewModel & DashboardScreen
    │   ├── transactions/                # TransactionsViewModel, TransactionsScreen (Income + Expenses), Sheets & TrashRecoverySheet
    │   ├── debts/                       # DebtsViewModel, DebtsScreen, AddDebtSheet & RecordInstallmentSheet
    │   └── settings/                    # AppShellViewModel, CurrencySetupScreen, SettingsScreen, CurrencyPickerSheet & CategoryEditorSheet
    └── navigation/                      # @Serializable routes & adaptive FinanceAppShell (NavHost + Bar/Rail)
```

---

## 2. End-to-End Architectural Data Flow Diagram (Adding or Deleting an Expense)

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│ 1. JETPACK COMPOSE UI (ExpensesScreen / DashboardScreen)                     │
│    User taps "Save Expense" (with Photo Picker receipt URI) or "Soft Delete" │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ Dispatches immutable UiEvent
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ 2. HILT VIEWMODEL (ExpensesViewModel / DashboardViewModel)                   │
│    - Validates title & positive amount                                       │
│    - Launches viewModelScope coroutine                                       │
│    - Calls FinanceRepository.saveExpense(...) or softDeleteExpense(id)       │
│    - Emits one-shot SharedFlow<UiEffect> (e.g., Undo Snackbar prompt)        │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ Suspends on Repository boundary
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ 3. REPOSITORY LAYER (OfflineFirstFinanceRepository)                          │
│    - Delegates SQLite write to ExpenseDao                                    │
│    - Combines active incomes, active expenses, trashed expenses & debts      │
│      into live DashboardSummary metrics (Net Worth, Cash Flow, DTI Ratio)    │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ Executes Room @Insert / @Query
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ 4. ROOM DAO & SQLITE (ExpenseDao -> FinanceDatabase `expenses` table)        │
│    - Soft Delete sets is_deleted = 1, deleted_at = timestamp                 │
│    - Restore clears is_deleted = 0; Hard Delete runs SQL DELETE              │
│    - Room InvalidationTracker notifies all active Flow<T> observers          │
└──────────────────────────────────────┬───────────────────────────────────────┘
                                       │ Reactive Flow<List<ExpenseEntity>>
                                       ▼
┌──────────────────────────────────────────────────────────────────────────────┐
│ 5. REACTIVE FLOW -> STATEFLOW -> COMPOSE RECOMPOSITION                       │
│    - ViewModel combine() recomputes filteredTotal, category shares & summary │
│    - Emits new StateFlow<ExpensesUiState> & StateFlow<DashboardUiState>      │
│    - Screens collect via collectAsStateWithLifecycle(), formatting numbers   │
│      via LocaleNumberFormatter and mirroring RTL/LTR via LocalLayoutDirection│
└──────────────────────────────────────────────────────────────────────────────┘
```

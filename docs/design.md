# Design Document: Pencatat Keuangan (Android Income & Expense Tracker)

Status: Draft
Assumptions (not yet confirmed by the user, defaults from the proposal): Kotlin + Jetpack Compose, Rupiah only, Indonesian UI, no charts/export/budgets.

## 1. Overview

An offline Android app to record income (e.g. salary) and expenses (e.g. groceries, bills) and view totals per day, week, and month. A history screen lists transactions grouped by month with monthly totals.

### 1.1 Goals
- Add, edit, delete transactions with flexible categories.
- Show income, expense, and balance for daily, weekly, and monthly periods.
- Show monthly history of all past months.
- Work fully offline; data stays on the device.

### 1.2 Non-goals (v1)
- Accounts/login, cloud sync, multi-device.
- Multi-currency (Rupiah only).
- Charts, CSV export, per-category budgets, recurring transactions.

## 2. Requirements

| ID | Requirement |
|----|-------------|
| R1 | User can add a transaction with type (income/expense), amount, category, date, and optional note. |
| R2 | User can edit and delete a transaction. |
| R3 | App ships with default categories for both types. User can add, rename, and delete custom categories. |
| R4 | Home screen shows income, expense, and balance for a selectable period: Day, Week, Month. |
| R5 | User can move to the previous/next period (e.g. yesterday, last week, last month). |
| R6 | History screen lists months (newest first) with income, expense, and balance per month. Selecting a month shows its transactions grouped by date. |
| R7 | All data persists locally across app restarts. |
| R8 | UI text is Indonesian; amounts formatted as `Rp 1.500.000`. |
| R9 | Every summary also shows **Saldo akhir**: the balance accumulated from all transactions since the beginning up to the end of the selected period or month. History shows it per month. |

## 3. Technology

| Concern | Choice |
|---------|--------|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Navigation | Navigation Compose |
| Persistence | Room (SQLite) |
| Architecture | MVVM, unidirectional data flow (StateFlow) |
| DI | Manual (simple factory/`Application` holder). Hilt is unnecessary at this size. |
| Async | Kotlin Coroutines + Flow |
| Date/time | `java.time` (minSdk 26 avoids desugaring) |
| Build | Gradle (Kotlin DSL), version catalog |
| minSdk / targetSdk | 26 / latest stable at implementation time |

## 4. Architecture

```
UI (Compose screens)
   │  observes StateFlow<UiState>, sends events
ViewModel (per screen)
   │  calls
Repository (TransactionRepository, CategoryRepository)
   │
Room DAOs  ──  SQLite database
```

Package layout (`com.example.keuangan`):

```
data/
  db/        AppDatabase, TransactionDao, CategoryDao, Converters
  model/     TransactionEntity, CategoryEntity, TransactionType
  repo/      TransactionRepository, CategoryRepository
domain/
  Period.kt          (Day/Week/Month + range calculation)
  Summary.kt         (income, expense, balance)
ui/
  home/      HomeScreen, HomeViewModel
  transaction/ AddEditTransactionScreen, AddEditViewModel
  history/   HistoryScreen, MonthDetailScreen, ViewModels
  categories/ CategoriesScreen, CategoriesViewModel
  components/ AmountField, PeriodSelector, TransactionRow
  theme/
  navigation/ NavGraph
util/        CurrencyFormatter, DateFormatter
```

A separate use-case layer is skipped. Repositories hold the logic, which is small.

## 5. Data Model

### 5.1 Tables

**category**
| Column | Type | Notes |
|--------|------|-------|
| id | INTEGER PK autoGenerate | |
| name | TEXT NOT NULL | unique per type |
| type | TEXT NOT NULL | `INCOME` or `EXPENSE` |
| isDefault | INTEGER NOT NULL | 1 for seeded categories |

Unique index on (`name`, `type`).

**transaction** (table name `transactions`)
| Column | Type | Notes |
|--------|------|-------|
| id | INTEGER PK autoGenerate | |
| type | TEXT NOT NULL | `INCOME` or `EXPENSE` |
| amountRupiah | INTEGER NOT NULL | whole rupiah as `Long`, must be > 0 |
| categoryId | INTEGER NOT NULL | FK → category.id, `ON DELETE RESTRICT` |
| date | TEXT NOT NULL | ISO `yyyy-MM-dd` (local date) |
| note | TEXT | nullable |
| createdAt | INTEGER NOT NULL | epoch millis |

Indexes: `date`, `categoryId`.

Design decisions:
- Amounts are stored as `Long` whole rupiah. This avoids floating-point errors, and rupiah has no practical minor unit.
- Dates are stored as ISO text so range queries use plain string comparison (`date BETWEEN :start AND :end`) and `substr(date,1,7)` gives the month.
- Deleting a category that has transactions is blocked (RESTRICT). The UI offers to reassign the transactions to another category first. This keeps history intact.

### 5.2 Seed categories
- Income: Gaji, Bonus, Usaha, Lainnya.
- Expense: Makanan & Minuman, Kebutuhan Pokok, Transportasi, Tagihan, Kesehatan, Pendidikan, Hiburan, Lainnya.

Seeded on first database creation via a Room callback.

## 6. Period Logic

`Period` is `DAY | WEEK | MONTH`. Given an anchor `LocalDate`, it returns an inclusive `[start, end]`:

- DAY: `anchor` to `anchor`.
- WEEK: Monday to Sunday containing `anchor` (ISO week, matches Indonesian convention).
- MONTH: first to last day of the anchor's month.

Navigation shifts the anchor by ±1 day, ±1 week, or ±1 month. Navigating into the future is allowed but shows zeros.

## 7. Data Access

### TransactionDao (key queries)
```
observeInRange(start, end): Flow<List<TransactionWithCategory>>   // ORDER BY date DESC, createdAt DESC
observeSummary(start, end): Flow<SummaryRow>
   // SELECT COALESCE(SUM(CASE WHEN type='INCOME' THEN amountRupiah END),0) AS income,
   //        COALESCE(SUM(CASE WHEN type='EXPENSE' THEN amountRupiah END),0) AS expense
   //   FROM transactions WHERE date BETWEEN :start AND :end
observeMonthlySummaries(): Flow<List<MonthSummaryRow>>
   // SELECT substr(date,1,7) AS month, income, expense ... GROUP BY month ORDER BY month DESC
getById(id), insert, update, delete
countByCategory(categoryId)
reassignCategory(fromId, toId)
```

### CategoryDao
```
observeByType(type): Flow<List<Category>>
insert, update, delete
```

Balance = income − expense, computed in the domain layer (`Summary`). Saldo akhir (closing balance) = income − expense over all transactions with `date <= periodEnd` (`observeBalanceUntil`). In the monthly history it is the running total of month balances, oldest to newest.

## 8. Screens and Navigation

Bottom navigation with three destinations, plus a floating add button on Home.

```
Home ──(FAB)──▶ Add/Edit Transaction
Home ──(tap row)──▶ Add/Edit Transaction (edit mode)
Riwayat ──(tap month)──▶ Month Detail ──(tap row)──▶ Add/Edit
Kategori
```

### 8.1 Home (Beranda)
- Segmented control: Hari / Minggu / Bulan.
- Period header with previous/next arrows (e.g. "Kamis, 10 Des 2026", "7–13 Des 2026", "Desember 2026").
- Summary card: Pemasukan (green), Pengeluaran (red), Saldo.
- List of transactions within the period, grouped by date. Tap a row to edit; delete is done from the edit screen (with confirmation).
- FAB to add a transaction.
- Empty state: "Belum ada transaksi".

### 8.2 Add/Edit Transaction
- Toggle: Pemasukan / Pengeluaran. Changing it reloads the category choices.
- Amount field: numeric keyboard, live thousand-separator formatting.
- Category dropdown (filtered by type) with an "Tambah kategori" shortcut.
- Date picker (default today).
- Note (optional).
- Save is disabled until amount > 0 and a category is selected.

### 8.3 Riwayat (History)
- List of months, newest first. Each row: month name, income, expense, balance.
- Tap opens Month Detail: month totals at the top, transactions grouped by date.

### 8.4 Kategori
- Two tabs: Pemasukan / Pengeluaran.
- Add, rename, delete. Deleting a category in use prompts for a replacement category, then reassigns and deletes. Default categories can be renamed but not deleted.

## 9. State Management

Each screen has a `ViewModel` exposing one `StateFlow<UiState>` and handling events through functions.

- `HomeViewModel`: holds `period` and `anchorDate`. `flatMapLatest` over those two values feeds `observeInRange` and `observeSummary`, combined into `HomeUiState(period, rangeLabel, summary, groupedTransactions)`.
- `AddEditViewModel`: holds the form state and validation; loads the transaction when an id is passed; `save()` inserts or updates.
- `HistoryViewModel`: maps `observeMonthlySummaries()` to a list of month rows.
- `MonthDetailViewModel`: takes `yyyy-MM`, observes the month range.
- `CategoriesViewModel`: observes categories by type; add, rename, delete with the in-use check.

## 10. Formatting and Localization

- Currency: `NumberFormat` with locale `id-ID`, output prefixed `Rp ` and no decimals.
- Dates and month names: `DateTimeFormatter` with locale `id-ID`.
- All strings in `strings.xml` (Indonesian), so another language can be added later.

## 11. Validation and Error Handling

- Amount must be a positive whole number, with a maximum of 999,999,999,999 to avoid overflow in sums.
- Category names are trimmed, must be non-empty, and must be unique within their type.
- Database operations run on `Dispatchers.IO` through Room's suspend/Flow APIs. Failures surface as a snackbar message and leave the form open.
- Deleting a transaction requires confirmation in a dialog (no undo in v1).

## 12. Testing Strategy

Not part of the initial build unless requested. When added:
- Unit tests: `Period` range calculation (month ends, leap years, week boundaries), currency formatter, summary math.
- Room DAO tests (instrumented or Robolectric): range queries, monthly grouping, category RESTRICT behavior.
- ViewModel tests with fake repositories.

## 13. Build and Delivery

- Single `app` module, Gradle Kotlin DSL, version catalog (`libs.versions.toml`).
- Open in Android Studio to build and run. Output: debug APK for sideloading; a release signing config is out of scope.
- The sandbox may lack the Android SDK, so builds and UI checks may need to run on the user's machine.

## 14. Risks and Open Questions

| Item | Note |
|------|------|
| Stack not confirmed | Kotlin + Compose is assumed. Flutter would change sections 3, 4, and 13. |
| Week start | Monday assumed. Can be a setting later. |
| Data loss on uninstall | Local-only storage means data is lost on uninstall or device change. A backup/export feature is a likely follow-up. |
| Category deletion with history | RESTRICT plus reassignment is chosen over soft delete for simplicity. |

## 15. Implementation Plan

1. Project scaffold (Gradle, theme, navigation).
2. Data layer: entities, DAOs, database with seed, repositories.
3. Domain: `Period`, `Summary`, formatters.
4. Add/Edit Transaction screen.
5. Home screen with period selector and summary.
6. Riwayat and Month Detail.
7. Kategori management.
8. Polish: empty states, delete/undo, string resources.

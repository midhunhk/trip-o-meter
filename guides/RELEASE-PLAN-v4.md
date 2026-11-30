# Trip O Meter 4.0 — Analysis and Modernization Plan

Status: **Phases 0–4 done on `feather-mountain`** · Written 2026-11-26 · Baseline: `master` at `e5f7b3d` (3.1.3)

This page records what the 9-year-old codebase looks like today, what is wrong with it, and what
should change for 4.0 (codename **Feather Mountain**). 4.0 is allowed to break everything that is
not user data: architecture, language, UI toolkit, minimum Android version. User data (trips,
expenses and shares already on people's phones) must survive the upgrade.

Items are graded **A** (must have for 4.0), **B** (should have) and **C** (nice to have). The plan
at the end is ordered so that each phase leaves the branch buildable and releasable. Nothing in the
app code was changed while producing this page.

---

## 1. Summary

Trip O Meter was written in late 2016 and early 2017. Since then it has only had maintenance
releases (3.0 in Aug 2023, 3.1.0 in Jun 2024, 3.1.3 in Jul 2025) that raised the target SDK and
dependency versions. The code itself is unchanged in shape:

- **Java, 2016-era Android.** About 30 Java classes, Fragments that do database and contacts work
  on the main thread, singletons that hold a `Context`, `setTargetFragment` /
  `startActivityForResult` for results, and a `PreferenceActivity` copied from the Android Studio
  template.
- **Raw SQLite through a library class that is being deleted.** `TripExpensesDatabase` extends
  `DataBaseHelper` from lib-aeapps, which is removed in lib-aeapps 6.0. Members are stored as
  comma-separated contact IDs and money as `float`.
- **The whole expenses feature depends on `READ_CONTACTS`.** Without that permission the user sees
  an empty screen. Every trip member has to be a phone contact.
- **Two of the three tabs are not finished.** "Price" (fuel prices in India) has shown a
  placeholder since 2017.
- **The build cannot run from a clean clone.** `gradlew` and `gradlew.bat` are in `.gitignore`, CI
  is a Travis config for a service that no longer exists, and the app depends on a lib-aeapps
  *pre-release* (`v5.0.0-beta.03`).
- **Two real data bugs** in expense handling (see 3.1).

The lib-aeapps 6.0 plan (decision D12 in `lib-aeapps/guides/RELEASE-PLAN-v6.md`) already says Trip
O Meter stays on lib-aeapps 5.x *until it is converted to Kotlin and moves to Room*. Trip O Meter
4.0 is that conversion.

**4.0 in one sentence:** a Kotlin app with Room, ViewModels and coroutines, Material 3 UI with
dark theme and edge-to-edge, trip members who don't have to be contacts, correct money math, and a
build and CI that work from a clean clone — on lib-aeapps 6.0.

---

## 2. Where things stand

### 2.1 Branches

| Branch | State |
|---|---|
| `el-dorado` | All five commits (`cf723cb` … `b0d4a4f`) were squash-merged into `master` as PR #30 (`e5f7b3d`). Its tree is identical to `master`. **Nothing to carry over.** The local `master` was stale at 3.1.0 and has been fast-forwarded to `origin/master`. |
| `feather-mountain` | At `e5f7b3d`, same as `master`. 4.0 work starts here. |
| Tags | `v3.1.0` (`5ae0c0c`, Jun 2024) and `v3.1.3` (`e5f7b3d`, Jul 2025) exist, but `VersionHistory.md` had no 3.1 entry. Added in this change. |

So 3.1 was **not** skipped: it shipped as 3.1.0 and 3.1.3. The El Dorado branch can be deleted
once you're happy with that.

### 2.2 Build and tooling

| Area | Today | Notes |
|---|---|---|
| Build scripts | Groovy, `buildscript {}` + `allprojects {}` | Old-style; lib-aeapps now uses Kotlin DSL, a version catalog and convention plugins |
| AGP / Gradle | 8.11.1 / 8.13 | lib-aeapps is on AGP 9.5.2 |
| SDK | min 21, target/compile 36 | lib-aeapps 6.0 requires **min 26** |
| Language | Java 100% | `compileOptions {}` is empty |
| lib-aeapps | `aeapps:v5.0.0-beta.03` (umbrella artifact, pre-release) | 5.1.0 is released; 6.0 is in progress |
| Wrapper | `gradle/wrapper/gradle-wrapper.properties` tracked, but `gradlew`, `gradlew.bat` and `gradle/` are in `.gitignore` | A clean clone can't run `./gradlew`; the wrapper jar isn't committed |
| CI | `.travis.yml` (Ubuntu Precise, Oracle JDK 8, API 21 emulator) | Travis-ci.org is gone; this never runs |
| Jetifier | `android.enableJetifier=true` | Probably not needed by any dependency any more (**verify** with `checkJetifier`) |
| Lint | `abortOnError false` | No baseline, so warnings pile up silently |
| Release | empty `signingConfigs.config`, `proguard-android.txt` | AGP 9 drops support for `proguard-android.txt`; switch to `proguard-android-optimize.txt` (**verify**) |
| Manifest | `android:versionCode="8"` and `versionName` in the manifest | Ignored by Gradle and misleading; remove |

### 2.3 Dependencies that can go

| Dependency | Why it can go |
|---|---|
| `androidx.legacy:legacy-support-v4` | Umbrella for the old support library; nothing needs it |
| `androidx.cardview:cardview` | `MaterialCardView` replaces it |
| `androidx.vectordrawable` | Comes with AppCompat; `vectorDrawables.useSupportLibrary` isn't needed at min 26 |
| `hamcrest-integration:1.3` with `hamcrest-*:3.0` | Mixed versions; `hamcrest` 3 is a single artifact |
| `espresso-core:3.1.0` with an `exclude` for `com.android.support` | Six years old; the exclude is for the pre-AndroidX support library |

### 2.4 What the app uses from lib-aeapps

| Used | Where | Status in lib-aeapps 6.0 |
|---|---|---|
| `DataBaseHelper` | `TripExpensesDatabase` | **Removed** (#57) — replace with Room |
| `ContactsApiGateway`, `AbstractContactsApiGateway`, `ContactInfo`, `ContactInfoOptions`, `ContactInfoFilterOptions` | `ExpenseContactApiGatewayImpl`, `ExpenseManager`, dialogs | Kept, reworked for Kotlin and coroutines |
| `EmptyRecyclerView`, `RoundedImageView` | Lists and member avatars | Kept (moved to `ui`) |
| `DialogUtils` | One call | Check it still exists |
| `core.R.drawable.profile_icon_5` | Default member picture | Check it still exists |

`ExpenseContactApiGatewayImpl` extends `AbstractContactsApiGateway` but only forwards every call
to a `ContactsApiGatewayImpl`. It can be replaced by using the gateway directly.

### 2.5 Code layout

```
activities/   MainActivity, AboutActivity, SettingsActivity, AppCompatPreferenceActivity
database/     DatabaseConstants, TripExpensesDatabase        (raw SQL on DataBaseHelper)
fragments/    FuelCalcFragment, FuelPricesFragment (placeholder),
              TripsListFragment, TripDetailsFragment, TripExpenseFragment,
              TripMemberShareFragment, Add/EditTrip and AddExpense dialogs, PickProfileDialogFragment
listeners/    five callback interfaces between fragments and the activity
managers/     ExpenseManager (singleton), FuelCalcManager, ExpenseContactApiGatewayImpl (singleton)
models/       Trip, TripExpense, TripMemberShare, FuelCalcResult  (mutable beans, String ids, float money)
views/        five RecyclerView / ViewPager adapters
```

Tests: two JVM unit test classes (`FuelCalcManagerTest`, `ExpenseContactApiGatewayImplTest`,
added in 3.1.3) and one Espresso test. `ExpenseManager` — where the money math lives — has no
tests, because it is a singleton that builds its own database and contacts gateway.

---

## 3. Findings

### 3.1 Bugs

| # | Grade | Bug | Where | Effect |
|---|---|---|---|---|
| B1 | **A** | `removeTripExpensesByTripId` deletes from `trip_expense` where **`_id`** = trip id, not where `expense_trip_id` = trip id | `TripExpensesDatabase.removeTripExpensesByTripId` | Deleting a trip leaves its expenses behind **and deletes an unrelated expense** whose row id happens to equal the trip id |
| B2 | **A** | The payer only gets credit if they are also ticked as a member of the expense. If A pays 300 for B and C, B and C each owe 150 but A is credited nothing | `ExpenseManager.calculateExpenseShares` | Balances don't sum to zero; the "share" screen is wrong for a common case |
| B3 | **A** | `Float.parseFloat` on raw `EditText` text | `FuelCalcFragment`, `AddExpenseDialogFragment` | Entering `.` or `-` crashes the app with `NumberFormatException` |
| B4 | **A** | Money is `float` in the models and `NUMERIC` in SQLite, and shares are `total / count` | Models, DB, `calculateExpenseShares` | Rounding errors; 100 split three ways stores 33.333332 × 3 |
| B5 | **B** | Opening trip details saves `FRAGMENT_TRIP_DETAILS` (1001) as the "last feature". On the next launch `setSelectedItemId(1001)` matches no menu item | `MainActivity.updateDisplayedFragment` | Last-used tab isn't restored after viewing a trip. `onCreate` also always commits a `FuelCalcFragment` first and then replaces it |
| B6 | **B** | `TripExpenseFragment.newInstance(args, observer)` and `TripMemberShareFragment.newInstance(args, observer)` keep the observer in a field | Expense fragments | After rotation or process death the system recreates the fragment without the observer; list refresh stops working (or NPEs) |
| B7 | **B** | `ExpenseManager`'s constructor reads **all contacts** synchronously, and all DB queries run on the main thread | `ExpenseManager`, every fragment | Jank / ANR on phones with many contacts |
| B8 | **B** | Trip members are stored as contact IDs only | `trip_member_ids`, `expense_member_ids` | Deleting or re-syncing a contact makes past trips show unknown members |
| B9 | **C** | `trips_master.trip_total_expenses` is written once at creation and never updated; `trip_expenses_settled` has no column type and is never read | Schema | Dead columns |
| B10 | **C** | Settings screen is the Android Studio template ("sync frequency", ringtone, "Add friends to messages"); none of it does anything | `SettingsActivity`, `res/xml/pref_*.xml` | Confusing to users |

B1 and B2 should get failing tests first and be fixed before the Room migration, so the migration
can be checked against correct data (see Phase 1).

### 3.2 Platform and Play requirements

| # | Grade | Item |
|---|---|---|
| P1 | **A** | **Edge-to-edge** is enforced for apps targeting 35+. The app already targets 36, so the toolbar, bottom navigation and FAB need inset handling (**verify** on an Android 15/16 device; it may already look broken). |
| P2 | **A** | **Predictive back**: `MainActivity.onBackPressed` is deprecated and, for apps targeting 36, not called on Android 16 (**verify**). The fragment back stack is handled by AndroidX anyway; remove the override and use `OnBackPressedDispatcher` if anything custom is still needed. |
| P3 | **A** | **Contacts permission**: `ACTION_PICK` on `Contacts.CONTENT_URI` already grants temporary read access to the picked contact without `READ_CONTACTS` (**verify** what fields are readable). With members stored by name (D4), `READ_CONTACTS` could be dropped entirely — a privacy and Play Data safety win. |
| P4 | **B** | **Splash**: the splash is a `windowBackground` theme. On Android 12+ the system splash shows first, so users get two splash screens. Use `androidx.core:core-splashscreen`. |
| P5 | **B** | **Backup**: `allowBackup="true"` with no `dataExtractionRules` / `fullBackupContent`. Decide what is backed up (trips: yes) and declare it. |
| P6 | **B** | `android.preference.PreferenceManager` is deprecated → AndroidX Preference / DataStore (or the lib-aeapps 6.0 `preferences` module). |
| P7 | **C** | Per-app language and locale-aware number formatting (decimal comma) — ties into B3. |

### 3.3 Product gaps

| # | Grade | Gap |
|---|---|---|
| F1 | **A** | Decide the **Fuel Prices** tab (D2): it has been a placeholder since 2017 and depends on an external web API. |
| F2 | **B** | **Edit and delete an expense.** The DB has `removeTripExpenseByExpenseId` / `removeTripExpenseSharesByExpenseId`, but there is no UI. A wrong entry today can only be fixed by deleting the trip. |
| F3 | **B** | **Settle up**: show "B pays A 150" (minimal transfers) instead of only net shares, and let a trip be marked settled (the `settled` column exists for this). |
| F4 | **B** | **Units and currency**: km / miles, km/L / L/100 km / mpg, and a currency symbol. Today the calculator assumes distance/mileage and shows no currency. Real settings to replace B10. |
| F5 | **C** | **Share a trip summary** as text (expenses and who owes whom) through the share sheet. |
| F6 | **C** | Round-trip toggle and passenger split in the fuel calculator ("cost per person"). |
| F7 | **C** | Refresh the GitHub Pages site in `docs/` (Bootstrap 3-era) and the Play listing screenshots after the UI rework. |

### 3.4 Repository hygiene

| # | Grade | Item |
|---|---|---|
| R1 | **A** | Commit the Gradle wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`) and fix `.gitignore` (it ignores `gradle/` and the wrapper scripts, and ignores `.idea/` twice). |
| R2 | **A** | Replace `.travis.yml` with GitHub Actions: unit tests, lint, assembleRelease on every PR. Pin actions to SHAs and add Dependabot, as lib-aeapps does. |
| R3 | **B** | README: says "supports API 16 and up", lists finished features as "Under Development", names El Dorado as the current branch. Updated for the branch name in this change; the rest follows the work. |
| R4 | **C** | Remove the commented-out code (`settings.gradle` local library include, `applicationVariants` block, commented dependencies) and the 20-line license header in every file (one `LICENSE` file is enough; keep an SPDX line if wanted). |

---

## 4. Target architecture

```
ui/            Activity + screens (Compose, or Fragments with ViewBinding — see D1)
               └─ ViewModel per screen, StateFlow<UiState>
domain/        SplitCalculator, SettlementCalculator, FuelCalculator    (pure Kotlin, fully unit tested)
data/          TripRepository  ── Room (TripDao, ExpenseDao, MemberDao)
               SettingsRepository ── DataStore / lib-aeapps preferences
               ContactsSource  ── lib-aeapps contacts-api (picker only)
```

Schema v2 (Room):

| Table | Columns |
|---|---|
| `trip` | `id`, `name`, `start_date`, `currency`, `settled` |
| `member` | `id`, `trip_id` → `trip` (cascade), `name`, `contact_lookup_key` (nullable), `photo_uri` (nullable) |
| `expense` | `id`, `trip_id` → `trip` (cascade), `amount_minor` (Long), `paid_by` → `member`, `category`, `note`, `created_at` |
| `expense_split` | `expense_id` → `expense` (cascade), `member_id` → `member`, `amount_minor` (Long) |

Foreign keys with `ON DELETE CASCADE` make B1 impossible. Storing the payer and splits explicitly
fixes B2. Integer minor units fix B4, with the remainder of an uneven split given to the first
member(s) so the parts always add up to the total. Members carry their own name, so contacts become
optional (B8, P3).

**Data migration.** The existing database is `db_trip_expenses` version 1, created by
`DataBaseHelper`. Room can open it as version 1 and run a `Migration(1, 2)` that:

1. creates the new tables,
2. creates one `member` row per distinct contact id in each trip, filling `name` from Contacts if
   the permission is still granted (otherwise "Member 1", "Member 2", … editable later),
3. copies expenses, converting `float` amounts to minor units with `round(amount * 100)`,
4. **recomputes** splits from the expense rows instead of copying `expense_share` (this repairs data
   affected by B2),
5. drops rows orphaned by B1 (expenses whose trip no longer exists),
6. drops the old tables.

This needs an instrumented migration test with a v1 database fixture built from the current
schema, before any release.

---

## 5. Decisions

| # | Question | Recommendation |
|---|---|---|
| **D1** | Compose or keep Views? | **Compose.** The app has ~10 screens and dialogs and no custom views that are hard to port; a rewrite to Kotlin touches every screen anyway. Keeping Views means ViewBinding + Material 3 + rewriting the ViewPager/RecyclerView adapters, which is nearly as much work for an older result. |
| **D2** | Fuel Prices tab: build, or drop? | **Drop it for 4.0.** It depends on a third-party API for one country, has been a placeholder for 9 years, and the README credits a separate project for it. Two tabs (Fuel, Trips) is a cleaner app. Revisit as a 4.x feature if the API is alive. |
| **D3** | minSdk | **26**, to match lib-aeapps 6.0 (required to use it). Covers effectively all active devices (**verify** current Play distribution). |
| **D4** | Must members be contacts? | **No.** Members are rows with a name; "pick from contacts" is a convenience that fills the name and photo. Lets the app drop `READ_CONTACTS` (P3). |
| **D5** | How to store money | **Long minor units** per trip currency; format with `NumberFormat` for display. |
| **D6** | Stay on lib-aeapps? | **Yes, on 6.0**, for contacts-api, `ui` views and preferences. Trip O Meter is the last Java app holding 5.x alive (lib D14); moving it lets 5.x be retired. If the contacts picker becomes the only use, re-evaluate. |
| **D7** | Release order | **Decided 2026-11-26: no 3.1.4.** The B1–B3 fixes ship with 4.0; 3.x gets no more releases. |

---

## 6. Plan

Each phase ends with a green build and can be released on its own.

### Phase 0 — Repository and build health (A) — done
- [x] R1 commit the Gradle wrapper (8.13); fix `.gitignore`; `.gitattributes` keeps `gradlew` LF
- [x] R2 GitHub Actions CI (unit tests, lint, assembleRelease) + Dependabot; delete `.travis.yml`
- [x] Remove manifest `versionCode`/`versionName`; remove commented-out build code (R4, partial)
- [x] README and VersionHistory point at Feather Mountain / 4.0

Baseline after Phase 0 (local build, JDK 17): 15 unit tests pass; lint reports about 120 warnings
and no errors (most: `RtlHardcoded` 38, `IconLocation` 18, `UnusedResources` 16; also
`GestureBackNavigation`, which confirms P2); unsigned release APK builds. Dependabot starts once
`.github/dependabot.yml` is on `master`.

### Phase 1 — Lock behaviour with tests, fix data bugs (A) — done
- [x] Make `ExpenseManager` testable: package-private constructor takes the database and contacts gateway
- [x] Failing tests for B1 (trip delete) and B2 (payer not a member), then fix
- [x] B3 safe number parsing in both input screens (`NumberInputs.parseDecimal`)
- [x] Characterization tests for split calculation (`ExpenseManagerTest`) and the database
      (`TripExpensesDatabaseTest`, real SQLite through Robolectric); fuel calculation is covered
      by the existing `FuelCalcManagerTest`
- [x] ~~cut 3.1.4 from these fixes~~ — not doing it (D7): the fixes ship in 4.0

Notes from Phase 1:
- Jetifier was turned off here instead of in Phase 2: it cannot read a Java 25 jar that
  Robolectric depends on, and `checkJetifier` reports no legacy support libraries.
- Robolectric is pinned to SDK 35 (`app/src/test/resources/robolectric.properties`) because SDK 36
  needs Java 21. Remove the pin when Phase 2 moves the build to a Java 21 toolchain.
- The B2 fix applies to new expenses. Shares already stored stay as they are; the Phase 4
  migration recomputes them from the expense rows.
- 27 unit tests (was 15).

### Phase 2 — Modern build (A) — done
- [x] Kotlin DSL, `gradle/libs.versions.toml`, `plugins {}` block; drop `buildscript`/`allprojects`
- [x] AGP 9.5.3, Gradle 9.9.2 (wrapper pins the distribution SHA-256), Java 21 toolchain with
      bytecode 17; Robolectric SDK pin removed; CI on JDK 21
- [x] minSdk 26 (D3), compileSdk 37 (targetSdk stays 36); dropped legacy-support,
      vectordrawable, mixed hamcrest (Jetifier went in Phase 1)
- [x] lib-aeapps 5.1.0 per-module artifacts (`core`, `contacts-api`, `database-helpers`,
      `utilities`) instead of the `aeapps` beta umbrella
- [x] Lint baseline (`app/lint-baseline.xml`, 120 issues) + warnings as errors;
      `proguard-android-optimize.txt`
- [ ] ktlint — moved to Phase 3: there is no Kotlin source to check yet. AGP 9 has Kotlin built
      in, so Phase 3 only needs the Kotlin version pinned and `jvmTarget` set to 17.

Notes from Phase 2:
- Building from the command line needs JDK 21 (`JAVA_HOME`); Gradle does not download one.
  Android Studio's bundled JDK is 21.
- `androidx.cardview` stays: 16 layouts use `CardView` directly. It goes when Phase 5 moves them
  to `MaterialCardView`.
- Release APK 3.15 MB → 2.87 MB. The R8-optimized release build, signed with the debug key,
  was installed over existing 3.1.3 data on an API 33 emulator; trips, expenses, shares, the
  fuel calculator and About all worked. The Settings menu item is disabled in
  `menu_main.xml` (it already was in 3.1.3), which fits B10.
- Lint now reports `GestureBackNavigation` on `MainActivity.onBackPressed` (P2, baselined).

### Phase 3 — Kotlin and architecture (A) — done
- [x] `domain/` calculators in Kotlin with unit tests: `Money` (Long minor units),
      `FuelCalculator`, `SplitCalculator` (remainder to the first members, payer credited),
      `SettlementCalculator` (largest debt to largest credit, at most n − 1 transfers)
- [x] Models are Kotlin data classes with `Long` ids and `Long` money; the version 1 database is
      unchanged and amounts are converted where they are read and written
- [x] `TripRepository` + ViewModels + coroutines; database opened lazily and every query run on
      `Dispatchers.IO`; contacts read once, on first use (B7)
- [x] Tabs and dialogs share their parent screen's ViewModel; Activity Result API for the contact
      picker and the permission (B6)
- [x] ktlint 1.8.0 (`android_studio` style) in the build and in CI (moved here from Phase 2)

Notes from Phase 3:
- Balances are worked out from the expense rows on every load, so expenses saved by 3.x show
  correct balances already (B2). `expense_share` is no longer written or read; Phase 4 drops it.
- `ExpenseContactApiGatewayImpl` is gone (planned for Phase 4): `LibContactsSource` uses the
  lib-aeapps gateway directly.
- Removed the template Settings screen (B10) and the unused profile picker with their resources.
- Also fixed: "View source" on About opened a URL without a scheme; B5 (the last tab is now
  saved by name, since resource ids change between builds); switching tabs now closes an open
  trip; the toolbar title survives recreation.
- R8 found a crash the debug build did not: `RecyclerView` resolves a short
  `app:layoutManager` class name through `RecyclerView.class.getPackage()`, which is null once R8
  moves the class out of its package. The layouts no longer set it (the code does).
- Resource shrinking is on: release APK 2.87 MB → 1.53 MB. Lint baseline 120 → 92 issues.
- 41 unit tests. The instrumented `FuelCalcTest` never started an activity; it does now (it has
  not been run: CI has no emulator).
- Checked on an API 33 emulator with the R8 release build, upgrading over 3.x data, including
  rotation and real process death (`am kill`) with the add expense dialog open.

### Phase 4 — Room, and members without contacts (A) — done
- [x] Room 2.8.5 (KSP 2.3.14) schema v2 with exported schema JSON (`app/schemas/`)
- [x] `Migration1To2` + migration tests from a v1 fixture (Robolectric; Room validates the
      migrated schema on open)
- [x] Members table; members typed in or picked from contacts (D4, B8); the app no longer asks
      for `READ_CONTACTS` (P3) — see the open question below

lib-aeapps 6.0 is not released yet (2026-11-30: no `v6` tag; `nannyberry` is at
`6.0.0-alpha.01`), so this phase stays on 5.1.0. Room removes the app's use of `DataBaseHelper`
and `database-helpers`, the only part of 5.x that 6.0 removes outright.

Notes from Phase 4:
- Schema v2 differs from section 4 in two ways: no `currency` column yet (it comes with the
  currency setting, F4, as a migration to version 3) and no `created_at` on expenses (expenses
  are ordered by id).
- `expense_split` stores each member's part of an expense; the payer's credit comes from
  `expense.paid_by`. `SplitCalculator` gained `parts()` and `shares()` for this.
- lib-aeapps `contacts-api` is no longer used either: it read every contact to look one up.
  Names (for the migration) and photos are read by id with `ContentResolver`; picked contacts
  through the picker's own grant. The app now uses only `core` and `utilities` from lib-aeapps.
- On an API 33 emulator: a 3.x database with a payer-not-a-member expense and an uneven split
  was upgraded by the R8 release build with balances matching to the cent; with the permission
  revoked, everything still works. Found and fixed there: default member avatars drew at full
  size in the trip header.
- 54 unit tests.
- **Decided 2026-11-30 (P3):** no contact photos; members show their initials. `READ_CONTACTS`
  stays declared for 4.0 (never requested) only so `Migration1To2` can name the members of
  trips saved by 3.x. Remove it in a 4.x release once most users have upgraded; after that, a
  3.x user upgrading straight to that release gets "Member 1", "Member 2"… names.

### Phase 4b — lib-aeapps 6.0 (after 6.0 is released)
- [ ] Move to the 6.0 artifacts. Expected changes are limited to the views from `core`
      (`EmptyRecyclerView`, `RoundedImageView`) and `utilities` (`DialogUtils`).
- [ ] Optional, before 6.0 ships: build against a local 6.0 alpha (`mavenLocal`, not committed)
      and report what breaks to the lib-aeapps 6.0 plan.

### Phase 5 — UI (A/B)
- [ ] Material 3 theme, dynamic color, dark theme
- [ ] Compose screens (D1): Fuel calculator, Trips list, Trip details (Expenses / Balances), Add/Edit trip, Add/Edit expense
- [ ] Edge-to-edge (P1), predictive back (P2), SplashScreen API (P4)
- [ ] Remove Fuel Prices tab (D2)
- [ ] Real settings: units, currency, theme (F4, replaces B10)

### Phase 6 — Features (B/C)
- [ ] F2 edit / delete expense
- [ ] F3 settle up + mark trip settled
- [ ] F5 share summary · F6 cost per person · P5 backup rules · P7 locale formatting

### Phase 7 — Release 4.0.0
- [ ] Upgrade test on a device with real 3.1.3 data (install 3.1.3, add trips, upgrade)
- [ ] Play Data safety form: contacts are read on the device only (names, once, while upgrading from 3.x) and never collected or shared
- [ ] New screenshots, feature graphic, `docs/` site (F7)
- [ ] VersionHistory, tag `v4.0.0`, merge `feather-mountain` → `master`

---

## 7. Out of scope for 4.0

- Cloud sync or multi-device trips
- Live fuel prices (see D2)
- Receipt photos / OCR
- Wear OS, widgets, tablets-specific layouts

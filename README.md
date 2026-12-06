# TaskFlow – Personal Task Manager

🎬 **Demo video (4:45):** https://youtu.be/3vjizPewLgE

TaskFlow is a native Android application written in **Kotlin** that lets you organise personal tasks:
create, edit and delete tasks, group them into categories, give them a priority, mark them as done,
search and filter them, and follow your progress.

> ESTIAM – E5 Mobile Apps Development – Individual make-up project.

---

## 1. Features

| Feature | Where |
|---|---|
| **Task CRUD**: create, view, edit, delete (confirmation dialog, or swipe with *Undo*) | Tasks list + Task form |
| **Categories**: list with task counters and per-category progress, add (validated, unique), delete (tasks are kept, category set to *none*) | Categories screen |
| **Priorities** LOW / MEDIUM / HIGH, shown as coloured badges | Task form, list |
| **Completion tracking**: checkbox on each row, strikethrough when done | Tasks list |
| **Search** in title and description, **filter** by status (All / Pending / Done) and by category | Tasks list |
| **Progress statistics**: completed / total, percentage bar, pending high-priority count | Tasks list header |
| **Priority-based sorting** and other sort orders (newest, oldest, title A–Z) | Settings (DataStore) |
| **Show / hide completed tasks** | Settings (DataStore) |
| **Form validation**: title 3–60 characters, description ≤ 500, unique category names | Task form, Categories |
| **Empty states**: "No tasks yet" (with button) and "No matching tasks" | Tasks list, Categories |
| **Rotation**: form fields, filters and search survive rotation (ViewModel + `SavedStateHandle`); dedicated landscape layout for the list | All screens |
| **JSON initialisation**: 12 sample tasks / 5 categories imported once from `assets/seed_tasks.json` | First launch |

### Screens (4)
1. **Tasks** – catalogue with statistics, search, filters, RecyclerView.
2. **Task form** – create / edit / delete a task.
3. **Categories** – manage categories.
4. **Settings** – persistent preferences (sort order, show completed).

Navigation uses the **Navigation component** (one Activity, fragments, `nav_graph.xml`) with a bottom navigation bar.

---

## 2. Architecture

The app follows the **MVVM** architecture recommended by Google, with a Repository layer and a reactive data flow
based on **Kotlin Flow**.

```mermaid
flowchart TD
    subgraph UI["UI layer (Fragments + XML / ViewBinding)"]
        TL[TaskListFragment]
        TE[TaskEditFragment]
        CA[CategoriesFragment]
        SE[SettingsFragment]
    end

    subgraph VM["ViewModel layer (StateFlow&lt;UiState&gt;)"]
        TLVM[TaskListViewModel]
        TEVM[TaskEditViewModel]
        CAVM[CategoriesViewModel]
        SEVM[SettingsViewModel]
    end

    subgraph DOMAIN["Domain logic (pure Kotlin, unit tested)"]
        F[TaskFilter]
        S[TaskSorter]
        ST[TaskStats]
        V[TaskFormValidator]
    end

    subgraph DATA["Data layer"]
        REPO[TaskRepository]
        PREFS[UserPreferencesRepository]
        SEED[SeedImporter + SeedValidator]
    end

    subgraph STORAGE["Storage"]
        DAO[TaskDao / CategoryDao]
        DB[(Room – taskflow.db<br/>tasks ⟶ categories)]
        DS[(Preferences DataStore)]
        JSON[/assets/seed_tasks.json/]
    end

    TL --> TLVM
    TE --> TEVM
    CA --> CAVM
    SE --> SEVM
    TLVM --> REPO
    TLVM --> PREFS
    TLVM --> F & S & ST
    TEVM --> REPO
    TEVM --> V
    CAVM --> REPO
    SEVM --> PREFS
    REPO --> DAO --> DB
    PREFS --> DS
    SEED --> JSON
    SEED --> DB
    SEED --> PREFS
```

A plain-text version of this diagram is also in [`docs/architecture.md`](docs/architecture.md).

### Data flow (one direction)
1. Room DAOs return `Flow<List<…>>`: every insert/update/delete automatically emits a new list.
2. `TaskRepository` exposes these flows; it is the only class that talks to the DAOs.
3. `TaskListViewModel` **combines** 4 flows – tasks, categories, DataStore preferences and the current filters
   (stored in `SavedStateHandle`) – applies `TaskFilter`, `TaskSorter`, `TaskStats`, and exposes a single
   `StateFlow<TaskListUiState>` (`stateIn(viewModelScope, WhileSubscribed(5000))`).
4. Fragments collect the state with `repeatOnLifecycle(STARTED)` and only render it. User actions call ViewModel
   functions, which launch coroutines to write through the repository.

### Package structure
```
com.estiam.taskflow
├── TaskFlowApp.kt            Application + AppContainer (manual dependency injection)
├── MainActivity.kt           Toolbar, NavHost, bottom navigation, window insets
├── data
│   ├── local                 Room: Task, Category, Priority, TaskWithCategory, CategoryWithCount, DAOs, AppDatabase
│   ├── prefs                 DataStore: UserPreferencesRepository, SortOrder
│   ├── repository            TaskRepository
│   └── seed                  JSON import: SeedParser, SeedValidator, SeedImporter
├── domain                    TaskFilter, TaskSorter, TaskStats, TaskFormValidator (pure Kotlin)
├── ui                        tasks/, edit/, categories/, settings/ (Fragments, ViewModels, Adapters)
└── util                      Flow collection helper, date formatting
```

### Room entities and relationship
- `Category(id, name)` – `name` has a **unique index**.
- `Task(id, title, description, priority, isCompleted, categoryId, createdAt)`.
- **One-to-many**: one category → many tasks. `Task.categoryId` is a **foreign key** to `Category.id` with
  `onDelete = SET_NULL`: deleting a category keeps its tasks as "No category". `categoryId` is indexed.
- `TaskWithCategory` loads each task with its category using `@Embedded` + `@Relation` (`@Transaction` query).
- `CategoryWithCount` uses a `LEFT JOIN … GROUP BY` to count tasks and completed tasks per category.
- `Priority` is an enum stored as TEXT by Room.

### JSON initialisation (`assets/seed_tasks.json`)
- 15 records: **12 valid** + 3 intentionally invalid (empty title, unknown priority `URGENT`, duplicated title)
  to demonstrate validation. Logcat (tag `SeedImporter`) shows `12 inserted, 3 rejected`.
- `SeedParser` reads the JSON into nullable raw objects; `SeedValidator` checks title/description (same rules as
  the form), priority, category and ISO-8601 date, and removes duplicates inside the file.
- **Imported only once**: a `seed_imported` flag is saved in DataStore after success. If the database already
  contains tasks, the import is skipped (user data is never overwritten).
- **No duplicates**: everything is inserted in a single Room transaction (`withTransaction`), categories use
  `INSERT OR IGNORE` on a unique index, and a `Mutex` prevents two imports at the same time.

### Preferences DataStore
`UserPreferencesRepository` stores:
- `sort_order` – newest first / oldest first / **priority (high first)** / title A–Z;
- `show_completed` – show or hide completed tasks in the "All" filter.

The effect is visible immediately on the task list ("Sorted by priority (high first) · completed tasks hidden")
and is kept after closing and restarting the app. Read errors (`IOException`) fall back to default values.

---

## 3. Setup

Requirements: **Android Studio** (Ladybug or newer), **JDK 17+**, Android SDK **36** (compileSdk), a device or
emulator running **Android 8.0 (API 26)** or newer.

```bash
git clone <your-repository-url>
cd TaskFlow
```
1. Open the folder in Android Studio (*File › Open*), wait for the Gradle sync.
2. Select the `app` configuration and a device, then press **Run ▶**.

Command line:
```bash
./gradlew assembleDebug        # build the APK (app/build/outputs/apk/debug/app-debug.apk)
./gradlew installDebug         # install on the connected device / emulator
```

Versions: AGP 8.13.2, Kotlin 2.3.0, KSP, Room 2.7.2, Navigation 2.9.3, Lifecycle 2.9.2, DataStore 1.1.7,
Material Components 1.12.0. minSdk 26, targetSdk 35.

---

## 4. Tests

### Local unit tests (JUnit 4) – `app/src/test`
18 tests, no device needed.

| Class | What is checked |
|---|---|
| `TaskFormValidatorTest` (5) | required / min / max title, description length, unique category names |
| `TaskFilterTest` (4) | search in title and description, status filter, category + status, "hide completed" preference |
| `TaskSorterTest` (4) | newest / oldest, priority with tie-break, case-insensitive title sort, original list untouched |
| `TaskStatsTest` (2) | empty list (no division by zero), counts and rounded percentage |
| `SeedValidatorTest` (3) | valid record conversion, 5 kinds of invalid records, duplicates inside the file |

Run:
```bash
./gradlew testDebugUnitTest
```
or in Android Studio: right-click `app/src/test/java` › **Run 'Tests in …'**.
Report: `app/build/reports/tests/testDebugUnitTest/index.html`.

### Instrumented tests (Espresso + Room) – `app/src/androidTest`
Start an emulator (or plug in a device) first.

| Class | What is checked |
|---|---|
| `TaskFlowUiTest.createTask_appearsInTaskList` (**Espresso**) | opens the form, types a title and description, selects HIGH, saves, searches the title and checks the row is displayed |
| `TaskFlowUiTest.saveWithEmptyTitle_showsValidationError` (**Espresso**) | saving with an empty title shows "Title is required" and stays on the form |
| `TaskDaoTest` (3) | in-memory Room database: insert + `@Relation`, `SET_NULL` when a category is deleted, update and delete |

Run:
```bash
./gradlew connectedDebugAndroidTest
```
or right-click `app/src/androidTest/java` › **Run 'Tests in …'**.
Report: `app/build/reports/androidTests/connected/debug/index.html`.

> Tip: disable animations on the test device (*Developer options › Window/Transition/Animator scale = off*)
> for more reliable Espresso runs. The Espresso tests use the real app database and a unique task title,
> so they can run on a device that already contains data.

---

## 5. Debugging – bugs encountered

Logcat tags used during development: `SeedImporter`, `TaskRepository`, `UserPrefsRepo`
(filter in Logcat with `tag:SeedImporter | tag:TaskRepository`).

### Bug 1 – Espresso test failing with `AmbiguousViewMatcherException`
- **Symptom**: `createTask_appearsInTaskList` failed: *"withText('Espresso task …') matches 2 views in the hierarchy"*.
- **Cause**: to make the new task visible, the test types its title in the search field. The search
  `TextInputEditText` then contains exactly the same text as the title `TextView` of the row, so `withText(title)`
  matched both views.
- **Fix**: target the row only with `allOf(withId(R.id.text_title), withText(title))`, plus an extra
  `hasDescendant` check on the RecyclerView.

### Bug 2 – Empty block above the keyboard (edge-to-edge, Android 15)
- **Symptom**: on Android 15 the status bar was white with white icons, and when the keyboard opened on the
  Categories screen a large empty area appeared between the content and the keyboard.
- **Cause**: with `targetSdk 35` the app is drawn edge-to-edge, so the app must handle window insets itself.
  In addition, `BottomNavigationView` automatically adds the bottom system inset – which includes the **keyboard
  height** – to its own padding.
- **Fix**: `enableEdgeToEdge()` + `ViewCompat.setOnApplyWindowInsetsListener` in `MainActivity`: the toolbar is
  padded under the status bar, the content is padded above the keyboard, and the bottom navigation is hidden
  while the keyboard is visible. Found by inspecting the layout on the emulator and checking the insets values
  in the debugger.

### Bug 3 – Wrong title on the "New task" screen
- **Symptom**: the toolbar showed "Edit task" when creating a task.
- **Cause**: `requireActivity().title = …` does not update a `Toolbar` whose title was already set by
  `setupActionBarWithNavController` (`ToolbarActionBar.setWindowTitle` ignores it).
- **Fix**: set `supportActionBar?.title` from the fragment.

---

## 6. Possible improvements
- Due dates and reminders (WorkManager notifications).
- Paging 3 for very large lists.
- Hilt for dependency injection instead of the manual `AppContainer`.

---

## 7. AI assistance
This project was developed with the assistance of **Claude** (Anthropic), via Claude Code.

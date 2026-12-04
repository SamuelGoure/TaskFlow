# TaskFlow – Architecture diagram

```
┌──────────────────────────── UI (Fragments, ViewBinding, RecyclerView) ─────────────────────────────┐
│  TaskListFragment      TaskEditFragment      CategoriesFragment      SettingsFragment              │
└───────┬──────────────────────┬──────────────────────┬───────────────────────┬──────────────────────┘
        │ collects StateFlow   │                      │                       │
┌───────▼──────────┐ ┌─────────▼─────────┐ ┌──────────▼─────────┐ ┌───────────▼─────────┐
│ TaskListViewModel│ │ TaskEditViewModel │ │ CategoriesViewModel│ │ SettingsViewModel   │
│ combine(4 Flows) │ │ SavedStateHandle  │ │                    │ │                     │
└──┬─────────┬─────┘ └─────────┬─────────┘ └──────────┬─────────┘ └───────────┬─────────┘
   │         │ uses            │                      │                       │
   │   ┌─────▼──────────────────────────────┐         │                       │
   │   │ Domain: TaskFilter, TaskSorter,    │         │                       │
   │   │ TaskStats, TaskFormValidator       │         │                       │
   │   └────────────────────────────────────┘         │                       │
┌──▼─────────────────────────────────────────────────▼─┐   ┌─────────────────▼─────────────┐
│                   TaskRepository                      │   │   UserPreferencesRepository   │
└──────────────┬────────────────────────────────────────┘   └───────────────┬───────────────┘
        ┌──────▼──────┐                                               ┌─────▼──────────────┐
        │ TaskDao     │  Flow<List<TaskWithCategory>>                 │ Preferences        │
        │ CategoryDao │                                               │ DataStore          │
        └──────┬──────┘                                               └─────▲──────────────┘
        ┌──────▼──────────────────────────────┐                             │ seed_imported flag
        │ Room: categories 1 ──── * tasks     │◄──── SeedImporter ──────────┘
        │ (FK categoryId, ON DELETE SET NULL) │      (assets/seed_tasks.json → SeedValidator)
        └─────────────────────────────────────┘
```

**Rule**: dependencies only go downward. Fragments know ViewModels, ViewModels know repositories,
repositories know DAOs / DataStore. Data comes back up as Kotlin `Flow`.

# patterns.md

This document outlines structural and design patterns applied in the **RotaryNairobis** application codebase, aligned with the principles of **Simple Made Easy**.

---

## 📐 1. The Simple-State Database Integration Pattern
* **Context**: Traditional ORMs complect Java/Kotlin classes with database layouts using annotations (like Room's `@Entity` and `@Dao`). This binds code lifecycle to DB schema changes.
* **Pattern**: 
  1. Define the SQLite database schema declarations (`.sq` files) as the single source of truth.
  2. Let SQLDelight generate clean, boilerplate-free Kotlin interfaces and immutable value classes.
  3. Keep model transformations (mappers) separated from the SQL queries.
* **Benefit**: Ensures clean boundaries where database schema updates automatically compile to updated Kotlin APIs, failing fast at compile-time if any query breaks.

---

## 🗄️ 2. The Table-Valued Function Projection Pattern
* **Context**: Parsing nested data formats (like stringified JSON arrays containing photo file names) in standard mobile database rows.
* **Pattern**: Use SQLite's native `json_each` table-valued function within implicit comma-join lists, and project the values without explicitly aliasing the virtual table:
  ```sql
  SELECT DISTINCT p.id, m.file_name AS file_name
  FROM posts p, json_each(p.photos_json)
  JOIN media m ON m.file_name = json_each.value
  ```
* **Benefit**: Circumvents SQLDelight compiler parsing bottlenecks while retaining type-safe joins over array elements stored as JSON text.

---

## 📦 3. Pre-populated Asset Database Lifecycle Pattern
* **Context**: Distributing applications with large volumes of historical read-only data, where running insertions on first boot causes high startup latency.
* **Pattern**: 
  1. Generate the SQLite database file (`rcns.db`) during development (e.g. from seed files).
  2. Bundle the pre-populated database file inside `app/src/main/assets/databases/rcns.db`.
  3. Implement a startup copy transaction in a Kotlin class `DatabaseHelper.kt` to safely extract and write the database to the device's default SQLite storage path before initiating the driver:
  ```kotlin
  fun copyDatabaseIfNeeded(context: Context) {
      val dbFile = context.getDatabasePath(DATABASE_NAME)
      if (!dbFile.exists()) {
          dbFile.parentFile?.mkdirs()
          context.assets.open("databases/$DATABASE_NAME").use { input ->
              FileOutputStream(dbFile).use { output ->
                  input.copyTo(output)
              }
          }
      }
  }
  ```
* **Benefit**: Guarantees immediate, sub-millisecond database queries on first launch, ensuring smooth UX with zero setup time.

---

## 📄 4. Static JSON Assets Lifecycle Pattern
* **Context**: Displaying non-relational, rarely-changed rich structured data (like interactive avenues of service, historical timelines, and a search-enabled glossary) without complecting the SQLite database schema or queries.
* **Pattern**:
  1. Store the structured domain data in `.json` files inside the `assets/` directory.
  2. Implement an IO helper function in Kotlin to read the asset text:
     ```kotlin
     fun loadJsonFromAsset(context: Context, fileName: String): String {
         return context.assets.open(fileName).bufferedReader().use { it.readText() }
     }
     ```
  3. Load and instantiate the parsed representation using Android's native `org.json.JSONObject` inside a Composable `remember` block to guarantee parser execution happens only once or when context changes:
     ```kotlin
     val rawJson = remember { loadJsonFromAsset(context, "rotary-basics.json") }
     val json = remember(rawJson) { JSONObject(rawJson) }
     ```
  4. Build dynamic UI controls (like accordions and tabs) matching web components by maintaining state signals (`activeAvenueId`, `glossarySearchQuery`) and updating them upon user interaction.
* **Benefit**: Avoids the compile-time and runtime overhead of database schema upgrades and DDL migrations for static informational displays, achieving a clean architectural separation.

---

## 🔁 5. Incremental Sync Pattern via SQLDelight Ledger Appending
* **Context**: Syncing an offline-first mobile app with a livesite D1 (SQLite) backend database holding an immutable facts ledger, while preserving the Epochal Time Model.
* **Pattern**:
  1. Determine the highest transaction ID (`tx_id`) currently stored locally in `posts_facts` and `media_facts`:
     ```kotlin
     val currentPostsTxId = queries.getMaxPostsTxId().executeAsOne()
     val currentMediaTxId = queries.getMaxMediaTxId().executeAsOne()
     ```
  2. Send a query to the sync API (`/api/sync`) passing `posts_tx_id` and `media_tx_id` as URL parameters.
  3. The server queries and returns all facts where `tx_id > client_tx_id`.
  4. Write the received facts into the client-side database. Because the local current state is resolved inside query-time SQL `VIEW`s (collapsing facts by partitioning by ID and sorting by transaction ID), inserting new facts automatically projects the updated status (including retractions) on the next render.
  5. Save updated static configurations (like `rotary-basics.json`) directly to the device's internal storage cache.
  6. Let SQLDelight coroutines Flow stream state changes to the UI reactively, eliminating manual reload signals or complected lifecycle loaders.
* **Benefit**: Preserves the immutability of historical facts. Syncing is a pure append transaction of facts, making sync logic simple, atomic, and extremely fast.

---

## 📅 6. Constraint-Aware Background Sync Pattern (WorkManager)
* **Context**: Keeping the client database synced with a remote backend autonomously without drains on battery or data plans.
* **Pattern**:
  1. Define a class inheriting from `CoroutineWorker` that fetches current tx IDs, calls the sync service (with `includeStatic = false` to save background bandwidth), and inserts facts.
  2. Implement an initializer method to enqueue a periodic sync request with WorkManager:
     ```kotlin
     val constraints = Constraints.Builder()
         .setRequiredNetworkType(NetworkType.CONNECTED)
         .build()
     val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.HOURS)
         .setConstraints(constraints)
         .build()
     ```
  3. Initialize background sync inside the main activity startup.
* **Benefit**: Keeps app state fresh automatically and schedules synchronization tasks to respect OS resource constraints.

---

## 7. Dual-Key Event Deduplication Pattern
* **Context**: Avoiding layout duplication when querying database joins where mapping multiple related child rows (like photos associated with a post) causes the root post rows to repeat in query streams.
* **Pattern**: Track seen identifiers by keeping separate sets for both local IDs and normalized body content (text) during mapper/flow streams:
  ```kotlin
  val seenIds = mutableSetOf<Long>()
  val seenTexts = mutableSetOf<String>()
  // ... loop ...
  val normalized = normalize(row.text)
  if (!seenIds.contains(row.id) && !seenTexts.contains(normalized)) {
      seenIds.add(row.id)
      seenTexts.add(normalized)
      // project Row
  }
  ```
* **Benefit**: Guarantees visual list item uniqueness, neutralizing duplication caused by many-to-one joins without incurring complex distinct subqueries or group-by aggregations in the raw SQLite schema.

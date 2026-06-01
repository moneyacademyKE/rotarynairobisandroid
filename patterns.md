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

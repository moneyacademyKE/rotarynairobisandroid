# learnings.md

This document contains key technical learnings acquired during the development of the **RotaryNairobis** native Android app.

---

## 💡 SQLDelight Compile-Time & Dialect Learnings

### 1. Column Aliases Require Uppercase `AS`
* **Symptom**: SQLDelight compilation failed with error:
  `',', <compound operator real>, FROM, GROUP, HAVING, LIMIT, ORDER, WHERE or WINDOW expected, got 'my_alias'`
* **Cause**: In SQLDelight's SQLite dialect parser, writing column aliases in lowercase (e.g. `col as alias_name`) is not recognized as the alias keyword. Instead, the parser treats the lowercase `as` as the alias identifier itself, and then flags the subsequent `alias_name` as an unexpected token.
* **Resolution**: Always write the alias keyword in uppercase `AS` (e.g. `col AS alias_name`).

### 2. Table-Valued Functions (like `json_each`) and Aliasing
* **Symptom**: `JOIN json_each(...) AS je` or `JOIN json_each(...) je` fails compile-time parsing with unexpected token error at the alias identifier.
* **Cause**: The SQLDelight SQLite parser restricts standard aliasing on table-valued function targets when used inside explicit `JOIN` clauses.
* **Resolution**: Use comma-join syntax in the `FROM` list and refer to the function's columns using the default function name prefix (e.g. `json_each.value`) without defining a custom alias:
  ```sql
  FROM posts p, json_each(p.photos_json)
  JOIN media m ON m.file_name = json_each.value
  ```

### 3. De-Complecting Write Triggers in Read-Only Applications
* **Symptom**: Trigger blocks like `CREATE TRIGGER insert_media_fact INSTEAD OF INSERT ON media BEGIN ... VALUES (NEW.col); END;` fail compilation with `No table found with name NEW`.
* **Cause**: SQLDelight's parser struggles to resolve virtual tables like `NEW` or `OLD` inside trigger blocks without complex dialect hooks.
* **Resolution**: Evaluate if the application is read-only. If the client code performs no insertions or updates, remove the `CREATE TRIGGER` blocks entirely from the schema spec (`.sq` file) to simplify the schema boundary and prevent compile-time failures.

### 4. Explicit SQLite Dialect & JSON Module Activation
* **Symptom**: Standard SQLite queries containing window functions `ROW_NUMBER() OVER (...)` or json helpers failed parsing.
* **Cause**: By default, SQLDelight uses the legacy `sqlite-3-18-dialect` which does not support window functions (introduced in SQLite 3.25) or JSON extensions.
* **Resolution**: Explicitly declare a modern dialect and load the SQLite JSON module inside the `sqldelight` Gradle block:
  ```kotlin
  sqldelight {
      databases {
          create("RcnsDatabase") {
              packageName.set("com.rotarynairobis.app.db")
              dialect("app.cash.sqldelight:sqlite-3-35-dialect:2.0.2")
              module("app.cash.sqldelight:sqlite-json-module:2.0.2")
          }
      }
  }
  ```

---

## ⚙️ Android Gradle Plugin & Asset Database Setup

### 1. Resolving Missing AndroidX Namespace Checks
* **Symptom**: Execution fails for task `:app:checkDebugAarMetadata` with error stating that AndroidX dependencies are present but the `android.useAndroidX` property is not enabled.
* **Resolution**: Create a `gradle.properties` file in the root project directory and add:
  ```properties
  android.useAndroidX=true
  ```

### 2. Missing Resource References in AndroidManifest
* **Symptom**: LinkApplicationAndroidResourcesTask fails stating resources like `mipmap/ic_launcher` or `mipmap/ic_launcher_round` are missing.
* **Resolution**: If no launcher icons are present in the resource directory, use the Android system default app icon directly in the manifest:
  ```xml
  android:icon="@android:drawable/sym_def_app_icon"
  ```
  And remove the `android:roundIcon` reference to compile without resource errors.

### 3. JVM Unit Testing of Android Platform APIs (`org.json`)
* **Symptom**: Local JUnit tests fail with `java.lang.RuntimeException: Stub!` when calling `JSONObject` or `JSONArray` constructor/methods.
* **Cause**: Android dependencies are stubbed out on local unit tests by default to force mock-based testing or device instrumentation tests.
* **Resolution**: Add `testImplementation("org.json:json:20240303")` to `app/build.gradle.kts` to override the stub jar with the real JVM implementation of the JSON parser during tests.

### 4. Horizontally Scrollable Category Pills
* **Symptom**: Expanding the tab layout from 6 to 9 categories causes cards to overflow and truncate off-screen on narrow mobile viewports.
* **Resolution**: Apply `Modifier.horizontalScroll(rememberScrollState())` to the `Row` container to enable horizontal swipe navigation of categories, matching CSS overflow-x scrolling.

### 5. SQLDelight Scalar Select Return Type
* **Symptom**: Calling `.executeAsOne().max_tx_id` on a select query returning a single column fails compilation with `Unresolved reference 'max_tx_id'`.
* **Cause**: SQLDelight projects single-column scalar queries (like `SELECT MAX(tx_id)`) directly to their corresponding JVM primitive/scalar class types (e.g. `Long`), rather than generating a custom row container class wrapper.
* **Resolution**: Read the returned value directly from `.executeAsOne()` as the scalar result (e.g. `val currentPostsTxId = queries.getMaxPostsTxId().executeAsOne()`).

### 6. JSON Null Mapping Warning in Kotlin
* **Symptom**: Passing a raw Kotlin literal `null` to `JSONObject.optString(key, null)` throws a compiler warning/type mismatch error stating that the compiler inferred type `Nothing?` where the Java method signature expects `String`.
* **Resolution**: Safely query the key existence via `this.opt(key)?.toString()` which correctly returns `String?` without compiler warnings.

### 7. SQLDelight Coroutines Flow vs launched effects
* **Symptom**: Manual database reloading using LaunchedEffect with custom state trigger integer complects navigation and sync action.
* **Resolution**: Expose SQLDelight queries directly as Kotlin `Flow`s (using `.asFlow().mapToList(Dispatchers.IO)`) and collect them as state inside Jetpack Compose (`collectAsState()`). This decouples database updates from UI query logic, creating a pure reactive representation of SQLite state.

### 8. Robolectric JDK 26 Bytecode/ASM ClassReader Failure
* **Symptom**: Running Robolectric JVM tests on JDK 26 fails with `java.lang.IllegalArgumentException at ClassReader.java:200` due to ASM parser bytecode mismatch on newer JDK class structures.
* **Resolution**: Move tests depending on Android platform runtime architectures (like `WorkManager` or `Context` database wrapper creation) from `src/test/java` to `src/androidTest/java` as instrumented Android JUnit tests, which run natively on the Android emulator/device and bypass Robolectric JVM classloader issues.

### 9. SQLiteOpenHelper Version 0 onCreate Crash for Pre-populated Databases
* **Symptom**: When copying a pre-populated SQLite database file into the databases directory, accessing it for the first time throws `SQLiteException: view media already exists` during `Schema.create()`.
* **Cause**: In Android's `SQLiteOpenHelper`, if the database's `PRAGMA user_version` is `0`, the OS assumes the database has not been initialized and triggers `onCreate()`, causing SQLDelight to execute all schemas. If views or indices in the `.sq` files do not check existence, the creation fails.
* **Resolution**: Ensure all view declarations use `CREATE VIEW IF NOT EXISTS` in [RcnsDatabase.sq](file:///Users/moe/Desktop/rcns%20app/app/src/main/sqldelight/com/rotarynairobis/app/db/RcnsDatabase.sq).

### 10. Kotlin Ternary Syntax Mismatch
* **Symptom**: Compilation fails with `Syntax error: Unexpected tokens (use ';' to separate expressions on the same line)`.
* **Cause**: Transpiled or hand-written logic using Java/Javascript style ternary operators (`condition ? val1 : val2` or simple `if (cond) val1 : val2`) is invalid in Kotlin.
* **Resolution**: Use pure Kotlin block expressions: `if (condition) val1 else val2`.

### 11. Index-Bounded Event Heuristic Fallback
* **Symptom**: Historical/archived posts featuring generic event trigger words ("join us", "register") pollute the "Upcoming Events" UI feed.
* **Cause**: Heuristic-based keyword fallbacks (for posts lacking explicit date strings) run indiscriminately across all posts in the timeline without bounds.
* **Resolution**: Limit keyword fallback classification to the most recent elements (`index < 6`) in the sorted timeline stream, ensuring older posts are naturally classified under previous events.





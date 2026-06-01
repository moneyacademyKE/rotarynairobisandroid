# Rich Hickey Gap Analysis: RotaryNairobis Preferred Stack

This gap analysis evaluates the architecture for the **RotaryNairobis** application using the principles of **Simple Made Easy**, the **Epochal Time Model**, and **Value of Values**.

---

## 🏛️ The Rich Hickey Paradigm

1. **Simple vs. Easy**: 
   * *Simple* means active de-complecting (entangling). A system is simple if its components do one thing and do not know about or intertwine with each other.
   * *Easy* means "near at hand" or familiar. ORMs like Room or full-stack web frameworks are often "easy" to start with but complect data, types, databases, and UI states.
2. **Epochal Time Model**:
   * Value-centric state: State is a series of immutable values over time. Instead of mutation-in-place, we append immutable facts to a ledger and project the current state using pure functions (in our case, SQLite `VIEW`s and `triggers`).
3. **Spec boundaries**:
   * Data coming into the application is validated at the boundary, ensuring only valid, immutable data values flow through our business logic and UI layer.

---

## 📊 Feature Set Differences (2026 Latest Versions)

| Feature Area | Native Compose + SQLDelight 2.0 | Native Compose + Room 3.0 (KMP) | Flutter + Drift (SQLite) | React Native + Expo SQLite |
| :--- | :--- | :--- | :--- | :--- |
| **Architectural Model** | SQL-First, Code Generation | Annotation-First, ORM-like | Dart-ORM / DSL | JS/TS Bridge / hook-based |
| **Separation of SQL & Code (De-complecting)** | **High**: SQL schema and queries live in separate `.sq` files. Kotlin knows nothing about SQL syntax. | **Low**: SQL queries are embedded in Kotlin files via `@Query` string annotations. | **Medium**: DB schema can be written in Dart DSL or raw SQL, but is highly integrated into Dart. | **Low**: Queries are run inside JS runtime via raw string parameters. |
| **Epochal View & Trigger Support** | **Complete**: Raw SQLite view/trigger compilation is native. Fully verified at compile-time. | **Partial**: Views are supported via `@DatabaseView`, but complex triggers require raw database creation callbacks. | **Medium**: Virtual tables and views are supported, but writing raw SQLite triggers is complected with Dart code. | **Ad-hoc**: Run raw queries. No compile-time validation of views or complex triggers. |
| **FTS5 / JSON1 Extensions** | **Native**: Direct parsing of standard SQLite dialect extensions (`json_each`, `fts5`) in `.sq` files. | **Restricted**: Requires careful KSP mapping. Native Android builds support it, but KMP targets require manual driver setup. | **Supported**: Drift has built-in support for FTS and JSON helper functions. | **Engine Dependent**: Depends on the underlying platform SQLite library; behavior can vary by OS version. |
| **Compile-Time Validation** | **Absolute**: The compiler validates raw SQL queries against your schema. Invalid SQL fails compilation. | **Partial**: KSP checks queries, but doesn't validate raw DDL schema initialization from assets. | **High**: Drift analyzer verifies SQL queries if using its parser, but less strict on raw DDL. | **None**: No compile-time SQL verification. Query errors occur at runtime. |
| **Type Safety & Immutability** | Generates pure Kotlin immutable data classes. | Generates mutable/immutable Entity classes mapped via annotation processors. | Generates Dart classes. | Manual TS interfaces or run-time casting. |

---

## 🔍 Detailed Feature Explanations, Benefits & Trade-offs

### 1. Native Compose + SQLDelight 2.0 (SQL-First)
* **How it works**: You write pure, standard SQLite schemas (`.sq` files). SQLDelight compiles these files into type-safe Kotlin query APIs and immutable data models.
* **Benefits**:
  * **Zero ORM Magic**: Fully de-complects the database layout from Kotlin data classes.
  * **Compile-Time SQL Verification**: If a query references a missing column or violates a view definition, the Kotlin compiler fails immediately.
  * **Fidelity to SQL**: Allows leveraging the full power of SQLite (like window functions `ROW_NUMBER() OVER (...)`, json extensions like `json_each`, and virtual indexes) with zero runtime performance cost.
* **Trade-offs**:
  * **Less Automagic**: You must write all queries manually in SQL. There are no `@Insert` or `@Update` convenience annotations.

### 2. Native Compose + Room 3.0 (KMP) (Annotation-First)
* **How it works**: You annotate Kotlin classes with `@Entity`, `@Dao`, `@Query`, and Room generates the SQLite interactions via KSP.
* **Benefits**:
  * **Familiarity (Easy)**: The standard Android persistence library; extensive documentation.
  * **Automatic Migrations**: Can generate migrations between database versions automatically for simple schema alterations.
* **Trade-offs**:
  * **Complects SQL and Kotlin**: Your SQL queries are written as strings inside `@Query` annotations on Kotlin interfaces.
  * **Weak SQLite View Support**: Expressing complex ledger-based append-only logic using SQL triggers is awkward and must be written inside raw database callback hooks.

### 3. Flutter + Drift (Dart-First DSL)
* **How it works**: Drift uses a Dart DSL or SQL files to construct type-safe SQLite access in Flutter applications.
* **Benefits**:
  * **Highly Reactive**: Provides seamless streams for query monitoring.
  * **Robust Flutter Integration**: The absolute gold standard for Dart developers.
* **Trade-offs**:
  * Adds the Dart/Flutter VM overhead.
  * Complects database structures with Dart code-generation utilities.

### 4. React Native + Expo SQLite (JS Bridge)
* **How it works**: A React Native wrapper around native SQLite APIs using Expo.
* **Benefits**:
  * **Fast Setup (Easy)**: Standard NPM package, hook-based queries (`useSQLiteContext`).
* **Trade-offs**:
  * **No Compile-time Safety**: SQL syntax errors only appear when executing code on the device.
  * **Threading overhead**: Serialization/deserialization across the JavaScript bridge can bottleneck ledger projection queries with large datasets.

---

## 📈 Complexity vs. Utility Matrix

| Architectural Stack | Developer Friction (Easy) | Architectural Simplicity | Runtime Execution Speed | Verification Power (Specs) | Net Weighted Utility |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **SQLDelight + Compose** | Medium (Requires SQL fluency) | **Highest** (Zero ORM coupling) | **Highest** (Native direct driver) | **Highest** (Compile-time SQL check) | **9.5 / 10** |
| **Room 3.0 + Compose** | **Highest** (Jetpack standard) | Medium (Coupled via KSP annotations) | High | Medium | **8.5 / 10** |
| **Drift + Flutter** | High (Requires Flutter/Dart VM setup) | Medium | Medium (JS/Native boundary) | Medium | **7.0 / 10** |
| **Expo SQLite + RN** | **Highest** (NPM install) | Low (Bridge complection) | Low (JS serialization bottleneck) | Low (No compile-time check) | **6.0 / 10** |

---

## 🏆 Recommendation: Actionable Implementation Decision

Based on the **Rich Hickey Gap Analysis**, we choose **Kotlin + Jetpack Compose + SQLDelight 2.0** as our target stack. 

### Why this is the Optimal Hickey Choice:
1. **De-complected Database Layer**: SQLDelight allows us to keep the SQLite database schema (`schema.sql` translated to `.sq`) entirely separate from Kotlin classes. Kotlin reads values, SQL executes queries.
2. **Epochal Ledger Fidelity**: The Rotary app relies on querying a pre-seeded facts ledger (`rcns.db`). The queries make heavy use of window functions (`ROW_NUMBER() OVER (...)`) and SQLite JSON operators (`json_each(photos_json)`). SQLDelight compiles these queries natively when configured with a modern SQLite dialect (`sqlite-3-35-dialect` or higher).
3. **Highest Verification Power**: Compilation fails if the ledger views and queries mismatch, ensuring absolute schema safety before running on a physical Android device.

---

## 🛠️ Actionable Next Steps for Implementation

1. **Enable modern SQLite dialect**: Update `app/build.gradle.kts` to specify `dialect("app.cash.sqldelight:sqlite-3-35-dialect:2.0.2")` to support window functions.
2. **Enable AndroidX support**: Create `/Users/moe/Desktop/rcns app/gradle.properties` and enable `android.useAndroidX=true` to resolve the AndroidX verification crash.
3. **Verify SQLDelight schema compilation**: Run Gradle task to compile SQLDelight interfaces.
4. **Compile and execute verification suite**: Ensure tests verify `EventParser` regex logic and SQLite facts query results.

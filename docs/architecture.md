# Codebase Architecture

This document describes the design principles, database configurations, reactive state flows, and background sync infrastructure implemented in the **RotaryNairobis** Android application.

---

## 🏛️ Database Engine & SQLDelight

The application uses **SQLite** as its persistence engine, with interfaces generated at compile-time by **SQLDelight**. 

### 1. Database Schema
Defined in `RcnsDatabase.sq`, the database is built around an append-only ledger model. Instead of deleting or editing rows in place, the application inserts transaction facts (`tx_id`) representing the state of objects at a specific point in time.

* **`posts_facts`**: Records all post announcements, categories, dates, and JSON image arrays.
* **`media_facts`**: Records media assets (photos, files) with corresponding height/width metadata.

### 2. Collapsing Views
To resolve the current state of a post or media item without complex client-side calculations, we define SQL `VIEW`s that group facts by their primary ID and select the version with the highest `tx_id`:
```sql
CREATE VIEW IF NOT EXISTS posts AS
SELECT * FROM posts_facts
GROUP BY id
HAVING tx_id = MAX(tx_id);
```

---

## 🔄 Synchronization Pipeline

Synchronizing the local database with the remotelivesite database follows an incremental append transaction pattern.

```mermaid
sequenceDiagram
    participant Client as WorkManager / App
    participant DB as SQLite DB
    participant API as /api/sync (Livesite)

    Client->>DB: Query MAX(posts_tx_id) & MAX(media_tx_id)
    DB-->>Client: Returns local max transaction IDs
    Client->>API: HTTP GET /api/sync?posts_tx_id=X&media_tx_id=Y
    API-->>Client: JSON response containing updates where tx_id > client_tx_id
    Client->>DB: Insert new facts in a single transaction
    Client->>Client: Cache static config files (rotary-basics.json)
```

---

## 📅 Background Tasks (WorkManager)

Background execution is scheduled through Android's constraint-aware `WorkManager`:
* **Worker**: `SyncWorker` (defined in `SyncWorker.kt`).
* **Interval**: Scheduled periodically every 1 hour.
* **Constraints**: Requires an active internet connection (`NetworkType.CONNECTED`).
* **Bandwidth Optimization**: Disables static assets sync during background cycles (`includeStatic = false`) to conserve data plans.

---

## 🎨 Declarative Reactive UI Flow

State propagation flows in a strict unidirectional stream. When the database updates (via manual sync or background worker), state changes stream instantly to the UI components.

```
[SQLite Database]
      │
      ▼ (SQLDelight Flow)
[MainActivity Flow Mapping]
      │
      ▼ (seenIds & seenTexts Deduplication Filter)
[Jetpack Compose UI Tree]
      │
      ▼ (Recomposition Trigger)
[Screen Renders]
```
* **No Manual Signalling**: By collecting SQLite query flows natively as state in Compose (`collectAsState()`), we remove the need for custom reloading interfaces or refresh callbacks.
